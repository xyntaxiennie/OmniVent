package com.omnivent.service;

import java.util.EnumSet;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.omnivent.dto.ReservationForm;
import com.omnivent.exception.BusinessRuleException;
import com.omnivent.exception.ResourceNotFoundException;
import com.omnivent.exception.ScheduleUnavailableException;
import com.omnivent.model.AvailabilityStatus;
import com.omnivent.model.Event;
import com.omnivent.model.EventSchedule;
import com.omnivent.model.EventStatus;
import com.omnivent.model.Reservation;
import com.omnivent.model.ReservationStatus;
import com.omnivent.model.Role;
import com.omnivent.model.User;
import com.omnivent.repository.EventScheduleRepository;
import com.omnivent.repository.ReservationRepository;
import com.omnivent.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * The heart of OmniVent: creating, cancelling and deciding reservations.
 *
 * Every method that changes a reservation first locks the schedule row (SELECT ... FOR UPDATE).
 * Two people booking the same slot at the same moment are therefore handled one after the other,
 * and the database's unique key on reservations.active_schedule_id is a second safety net.
 */
@Service
public class ReservationService {

    private static final EnumSet<ReservationStatus> ACTIVE =
            EnumSet.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED);

    private final ReservationRepository reservationRepository;
    private final EventScheduleRepository scheduleRepository;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public ReservationService(ReservationRepository reservationRepository,
                              EventScheduleRepository scheduleRepository,
                              UserRepository userRepository) {
        this.reservationRepository = reservationRepository;
        this.scheduleRepository = scheduleRepository;
        this.userRepository = userRepository;
    }

    // ------------------------------------------------------------------ create

    @Transactional
    public Reservation create(Integer customerId, ReservationForm form) {
        EventSchedule schedule = scheduleRepository.findByIdForUpdate(form.getScheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("That time slot no longer exists."));
        Event event = schedule.getEvent();

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new BusinessRuleException("This event is not open for reservations.");
        }
        if (!schedule.isUpcoming()) {
            throw new BusinessRuleException("That time slot has already started or passed.");
        }
        if (schedule.getAvailabilityStatus() != AvailabilityStatus.AVAILABLE
                || !reservationRepository.findBySchedule(schedule.getId(), ACTIVE).isEmpty()) {
            throw new ScheduleUnavailableException();
        }

        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        if (customer.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException("Only customers can make reservations.");
        }

        Reservation reservation = new Reservation();
        reservation.setCustomer(customer);
        reservation.setEvent(event);
        reservation.setSchedule(schedule);
        reservation.setReservationDate(schedule.getEventDate());
        reservation.setStatus(ReservationStatus.PENDING);
        String remarks = form.getRemarks() == null ? "" : form.getRemarks().trim();
        reservation.setRemarks(remarks.isEmpty() ? null : remarks);

        try {
            reservationRepository.saveAndFlush(reservation);
        } catch (DataIntegrityViolationException ex) {
            throw new ScheduleUnavailableException();   // unique key fired: someone else got there first
        }

        // A pending reservation already holds the slot, so nobody else can request it.
        schedule.setAvailabilityStatus(AvailabilityStatus.BOOKED);
        scheduleRepository.save(schedule);
        return reservation;
    }

    /**
     * Used by the "review your reservation" step. Runs the same checks as create() but does not
     * save anything and does not lock. create() repeats every check under a lock when the customer confirms.
     */
    @Transactional(readOnly = true)
    public EventSchedule previewSlot(Integer eventId, Integer scheduleId) {
        EventSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("That time slot no longer exists."));
        if (!schedule.getEvent().getId().equals(eventId)) {
            throw new BusinessRuleException("That time slot does not belong to this event.");
        }
        if (schedule.getEvent().getStatus() != EventStatus.PUBLISHED) {
            throw new BusinessRuleException("This event is not open for reservations.");
        }
        if (!schedule.isUpcoming()) {
            throw new BusinessRuleException("That time slot has already started or passed.");
        }
        if (schedule.getAvailabilityStatus() != AvailabilityStatus.AVAILABLE
                || !reservationRepository.findBySchedule(schedule.getId(), ACTIVE).isEmpty()) {
            throw new ScheduleUnavailableException();
        }
        return schedule;
    }

    // ------------------------------------------------------------------ customer actions

    @Transactional(readOnly = true)
    public List<Reservation> listForCustomer(Integer customerId) {
        return reservationRepository.findByCustomer(customerId);
    }

    /** A customer can open only their own reservation (otherwise 403). */
    @Transactional(readOnly = true)
    public Reservation getForCustomer(Integer reservationId, Integer customerId) {
        Reservation r = load(reservationId);
        if (!r.getCustomer().getId().equals(customerId)) {
            throw new AccessDeniedException("You can only view your own reservations.");
        }
        return r;
    }

    /** Customers may cancel PENDING or CONFIRMED reservations until the slot starts. */
    @Transactional
    public Reservation cancelByCustomer(Integer reservationId, Integer customerId) {
        Reservation r = load(reservationId);
        if (!r.getCustomer().getId().equals(customerId)) {
            throw new AccessDeniedException("You can only cancel your own reservations.");
        }
        if (!r.getSchedule().isUpcoming()) {
            throw new BusinessRuleException("This reservation can no longer be cancelled because the event time has started or passed.");
        }
        return applyTransition(r, ReservationStatus.CANCELLED);
    }

    // ------------------------------------------------------------------ organizer actions

    /** Search by customer name, email or event name; status may be null for "all". */
    @Transactional(readOnly = true)
    public List<Reservation> searchForOrganizer(Integer organizerId, String keyword, ReservationStatus status) {
        String k = keyword == null ? "" : keyword.trim();
        List<Reservation> all = reservationRepository.searchForOrganizer(organizerId, k);
        if (status == null) { return all; }
        return all.stream().filter(r -> r.getStatus() == status).toList();
    }

    @Transactional(readOnly = true)
    public Reservation getForOrganizer(Integer reservationId, Integer organizerId) {
        Reservation r = load(reservationId);
        assertOrganizerOwns(r, organizerId);
        return r;
    }

    /** Confirm, reject or cancel. Allowed moves are defined in ReservationStatus. */
    @Transactional
    public Reservation changeStatusByOrganizer(Integer reservationId, Integer organizerId, ReservationStatus target) {
        Reservation r = load(reservationId);
        assertOrganizerOwns(r, organizerId);
        return applyTransition(r, target);
    }

    // ------------------------------------------------------------------ internals

    private Reservation load(Integer reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found."));
    }

    private void assertOrganizerOwns(Reservation r, Integer organizerId) {
        if (!r.getEvent().getOrganizer().getId().equals(organizerId)) {
            throw new AccessDeniedException("You can only manage reservations for your own events.");
        }
    }

    /** Lock the schedule, re-read the reservation, check the move, then update both rows together. */
    private Reservation applyTransition(Reservation r, ReservationStatus target) {
        EventSchedule schedule = scheduleRepository.findByIdForUpdate(r.getSchedule().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found."));
        entityManager.refresh(r);   // another request may have changed it while we waited for the lock

        if (!r.getStatus().canTransitionTo(target)) {
            throw new BusinessRuleException("A " + r.getStatus().getLabel().toLowerCase()
                    + " reservation cannot be changed to " + target.getLabel().toLowerCase() + ".");
        }
        r.setStatus(target);
        // Active (pending/confirmed) keeps the slot booked; cancelled/rejected frees it.
        schedule.setAvailabilityStatus(target.isActive() ? AvailabilityStatus.BOOKED : AvailabilityStatus.AVAILABLE);
        scheduleRepository.save(schedule);
        return reservationRepository.save(r);
    }
}
