package com.omnivent.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.omnivent.dto.EventCard;
import com.omnivent.dto.EventForm;
import com.omnivent.exception.ResourceNotFoundException;
import com.omnivent.model.AvailabilityStatus;
import com.omnivent.model.Event;
import com.omnivent.model.EventStatus;
import com.omnivent.model.Role;
import com.omnivent.model.User;
import com.omnivent.repository.EventRepository;
import com.omnivent.repository.EventScheduleRepository;
import com.omnivent.repository.ReservationRepository;
import com.omnivent.repository.UserRepository;

/** Event CRUD for organizers (with ownership checks) and the public event search. */
@Service
public class EventService {

    private final EventRepository eventRepository;
    private final EventScheduleRepository scheduleRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorage;

    public EventService(EventRepository eventRepository, EventScheduleRepository scheduleRepository,
                        ReservationRepository reservationRepository, UserRepository userRepository,
                        FileStorageService fileStorage) {
        this.eventRepository = eventRepository;
        this.scheduleRepository = scheduleRepository;
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.fileStorage = fileStorage;
    }

    // ------------------------------------------------------------------ public side

    /** Published events matching the optional keyword and category. */
    @Transactional(readOnly = true)
    public List<EventCard> searchPublished(String keyword, String category) {
        String k = keyword == null ? "" : keyword.trim();
        String c = category == null ? "" : category.trim();
        return eventRepository.search(EventStatus.PUBLISHED, k, c).stream()
                .map(e -> new EventCard(e, countOpenSlots(e.getId())))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<String> publishedCategories() {
        return eventRepository.findCategories(EventStatus.PUBLISHED);
    }

    /** Customers can only see published events; anything else is a 404. */
    @Transactional(readOnly = true)
    public Event getPublished(Integer eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        if (!event.isPublished()) { throw new ResourceNotFoundException("Event not found."); }
        return event;
    }

    // ------------------------------------------------------------------ organizer side

    @Transactional(readOnly = true)
    public List<EventCard> listForOrganizer(Integer organizerId) {
        return eventRepository.findByOrganizer(organizerId).stream()
                .map(e -> new EventCard(e, countOpenSlots(e.getId())))
                .collect(Collectors.toList());
    }

    /** Loads an event and verifies the organizer owns it (otherwise 403). */
    @Transactional(readOnly = true)
    public Event getOwned(Integer eventId, Integer organizerId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        if (!event.getOrganizer().getId().equals(organizerId)) {
            throw new AccessDeniedException("You can only manage your own events.");
        }
        return event;
    }

    @Transactional
    public Event create(EventForm form, Integer organizerId) {
        User organizer = userRepository.findById(organizerId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        if (organizer.getRole() != Role.ORGANIZER) {
            throw new AccessDeniedException("Only organizers can create events.");
        }
        Event event = new Event();
        event.setOrganizer(organizer);
        apply(event, form);
        event.setImage(fileStorage.store(form.getImageFile()));
        return eventRepository.save(event);
    }

    @Transactional
    public Event update(Integer eventId, EventForm form, Integer organizerId) {
        Event event = getOwned(eventId, organizerId);
        apply(event, form);
        String newImage = fileStorage.store(form.getImageFile());
        if (newImage != null) {
            fileStorage.delete(event.getImage());
            event.setImage(newImage);
        }
        return eventRepository.save(event);
    }

    @Transactional
    public Event setStatus(Integer eventId, Integer organizerId, EventStatus status) {
        Event event = getOwned(eventId, organizerId);
        event.setStatus(status);
        return eventRepository.save(event);
    }

    /**
     * Deletes the event, unless it has reservation history: then it is archived instead so
     * customers keep their records. Returns true when the event was archived rather than deleted.
     * Its schedules are removed by the database (ON DELETE CASCADE).
     */
    @Transactional
    public boolean deleteOrArchive(Integer eventId, Integer organizerId) {
        Event event = getOwned(eventId, organizerId);
        if (reservationRepository.countByEvent(eventId) > 0) {
            event.setStatus(EventStatus.ARCHIVED);
            eventRepository.save(event);
            return true;
        }
        String image = event.getImage();
        eventRepository.delete(event);
        eventRepository.flush();
        fileStorage.delete(image);
        return false;
    }

    // ------------------------------------------------------------------ helpers

    private void apply(Event event, EventForm form) {
        event.setEventName(form.getEventName().trim());
        event.setDescription(form.getDescription().trim());
        event.setCategory(form.getCategory().trim());
        event.setLocation(form.getLocation().trim());
        event.setStatus(form.getStatus());
    }

    private long countOpenSlots(Integer eventId) {
        return scheduleRepository.countOpenSlots(eventId, AvailabilityStatus.AVAILABLE,
                LocalDate.now(), LocalTime.now());
    }
}
