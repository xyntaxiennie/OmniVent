package com.omnivent.service;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.omnivent.dto.ScheduleForm;
import com.omnivent.dto.ScheduleRow;
import com.omnivent.exception.BusinessRuleException;
import com.omnivent.exception.ResourceNotFoundException;
import com.omnivent.model.Event;
import com.omnivent.model.EventSchedule;
import com.omnivent.model.EventStatus;
import com.omnivent.model.Reservation;
import com.omnivent.model.ReservationStatus;
import com.omnivent.repository.EventRepository;
import com.omnivent.repository.EventScheduleRepository;
import com.omnivent.repository.ReservationRepository;

/** Organizer schedule management and the public slot list. */
@Service
public class ScheduleService {

    private static final EnumSet<ReservationStatus> ACTIVE =
            EnumSet.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED);

    private final EventScheduleRepository scheduleRepository;
    private final ReservationRepository reservationRepository;
    private final EventRepository eventRepository;
    private final EventService eventService;

    public ScheduleService(EventScheduleRepository scheduleRepository, ReservationRepository reservationRepository,
                           EventRepository eventRepository, EventService eventService) {
        this.scheduleRepository = scheduleRepository;
        this.reservationRepository = reservationRepository;
        this.eventRepository = eventRepository;
        this.eventService = eventService;
    }

    // ------------------------------------------------------------------ public side

    /** Upcoming slots (open and booked) of a published event, so customers can see availability. */
    @Transactional(readOnly = true)
    public List<EventSchedule> listUpcomingForPublicEvent(Integer eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        if (!event.isPublished()) { throw new ResourceNotFoundException("Event not found."); }
        return scheduleRepository.findByEvent(eventId).stream()
                .filter(EventSchedule::isUpcoming)
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ organizer side

    /** All slots of an owned event, each with the reservation that currently holds it (if any). */
    @Transactional(readOnly = true)
    public List<ScheduleRow> listForOrganizer(Integer eventId, Integer organizerId) {
        eventService.getOwned(eventId, organizerId);
        Map<Integer, Reservation> holders = reservationRepository.findByEvent(eventId, ACTIVE).stream()
                .collect(Collectors.toMap(r -> r.getSchedule().getId(), Function.identity(), (a, b) -> a));
        return scheduleRepository.findByEvent(eventId).stream()
                .map(s -> new ScheduleRow(s, holders.get(s.getId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public EventSchedule add(Integer eventId, ScheduleForm form, Integer organizerId) {
        Event event = eventService.getOwned(eventId, organizerId);
        if (event.getStatus() == EventStatus.ARCHIVED) {
            throw new BusinessRuleException("Archived events cannot get new schedules. Unpublish or publish the event first.");
        }
        validate(form);
        ensureNoOverlap(eventId, form, -1);

        EventSchedule schedule = new EventSchedule();
        schedule.setEvent(event);
        copy(form, schedule);
        try {
            return scheduleRepository.saveAndFlush(schedule);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessRuleException("A slot with that date and start time already exists for this event.");
        }
    }

    @Transactional
    public EventSchedule update(Integer scheduleId, ScheduleForm form, Integer organizerId) {
        EventSchedule schedule = getOwnedSchedule(scheduleId, organizerId);
        if (!reservationRepository.findBySchedule(scheduleId, ACTIVE).isEmpty()) {
            throw new BusinessRuleException("This slot is reserved. Cancel or reject the reservation before changing the slot.");
        }
        validate(form);
        ensureNoOverlap(schedule.getEvent().getId(), form, scheduleId);
        copy(form, schedule);
        try {
            return scheduleRepository.saveAndFlush(schedule);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessRuleException("A slot with that date and start time already exists for this event.");
        }
    }

    /** A slot can be removed only if no reservation (active or historical) points to it. */
    @Transactional
    public Integer delete(Integer scheduleId, Integer organizerId) {
        EventSchedule schedule = getOwnedSchedule(scheduleId, organizerId);
        if (!reservationRepository.findBySchedule(scheduleId, ACTIVE).isEmpty()) {
            throw new BusinessRuleException("This slot is reserved. Cancel or reject the reservation first.");
        }
        if (reservationRepository.countBySchedule(scheduleId) > 0) {
            throw new BusinessRuleException("This slot has reservation history, so it cannot be deleted. It is already open for new bookings if you want to keep it.");
        }
        Integer eventId = schedule.getEvent().getId();
        scheduleRepository.delete(schedule);
        return eventId;
    }

    @Transactional(readOnly = true)
    public EventSchedule getOwnedSchedule(Integer scheduleId, Integer organizerId) {
        EventSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found."));
        if (!schedule.getEvent().getOrganizer().getId().equals(organizerId)) {
            throw new AccessDeniedException("You can only manage schedules of your own events.");
        }
        return schedule;
    }

    // ------------------------------------------------------------------ helpers

    private void validate(ScheduleForm f) {
        if (f.getEventDate() == null || f.getStartTime() == null || f.getEndTime() == null) {
            throw new BusinessRuleException("Date, start time and end time are required.");
        }
        if (!f.getEndTime().isAfter(f.getStartTime())) {
            throw new BusinessRuleException("The end time must be later than the start time.");
        }
        if (!LocalDateTime.of(f.getEventDate(), f.getStartTime()).isAfter(LocalDateTime.now())) {
            throw new BusinessRuleException("The schedule must start in the future.");
        }
    }

    private void ensureNoOverlap(Integer eventId, ScheduleForm f, Integer excludeId) {
        long clashes = scheduleRepository.countOverlapping(eventId, f.getEventDate(),
                f.getStartTime(), f.getEndTime(), excludeId);
        if (clashes > 0) {
            throw new BusinessRuleException("That time overlaps another slot of this event on the same date.");
        }
    }

    private void copy(ScheduleForm f, EventSchedule s) {
        s.setEventDate(f.getEventDate());
        s.setStartTime(f.getStartTime());
        s.setEndTime(f.getEndTime());
    }
}
