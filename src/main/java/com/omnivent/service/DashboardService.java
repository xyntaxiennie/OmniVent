package com.omnivent.service;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.omnivent.dto.DashboardStats;
import com.omnivent.model.EventStatus;
import com.omnivent.model.Reservation;
import com.omnivent.model.ReservationStatus;
import com.omnivent.repository.EventRepository;
import com.omnivent.repository.ReservationRepository;

/** Numbers and recent activity for the two dashboards. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final ReservationRepository reservationRepository;
    private final EventRepository eventRepository;

    public DashboardService(ReservationRepository reservationRepository, EventRepository eventRepository) {
        this.reservationRepository = reservationRepository;
        this.eventRepository = eventRepository;
    }

    public DashboardStats customerStats(Integer customerId) {
        return fill(new DashboardStats(), reservationRepository.countByStatusForCustomer(customerId));
    }

    public DashboardStats organizerStats(Integer organizerId) {
        DashboardStats stats = fill(new DashboardStats(), reservationRepository.countByStatusForOrganizer(organizerId));
        stats.setTotalEvents(eventRepository.countByOrganizer(organizerId));
        stats.setPublishedEvents(eventRepository.countByOrganizerAndStatus(organizerId, EventStatus.PUBLISHED));
        return stats;
    }

    public List<Reservation> recentForCustomer(Integer customerId, int limit) {
        return reservationRepository.findRecentForCustomer(customerId, PageRequest.of(0, limit));
    }

    public List<Reservation> recentForOrganizer(Integer organizerId, int limit) {
        return reservationRepository.findRecentForOrganizer(organizerId, PageRequest.of(0, limit));
    }

    private DashboardStats fill(DashboardStats stats, List<Object[]> rows) {
        long total = 0;
        for (Object[] row : rows) {
            ReservationStatus status = (ReservationStatus) row[0];
            long count = ((Number) row[1]).longValue();
            total += count;
            switch (status) {
                case PENDING:   stats.setPending(count); break;
                case CONFIRMED: stats.setConfirmed(count); break;
                case CANCELLED: stats.setCancelled(count); break;
                case REJECTED:  stats.setRejected(count); break;
            }
        }
        stats.setTotal(total);
        return stats;
    }
}
