package com.omnivent.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.omnivent.model.Reservation;
import com.omnivent.model.ReservationStatus;

public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    @Query("select r from Reservation r where r.customer.id = :customerId order by r.createdAt desc")
    List<Reservation> findByCustomer(@Param("customerId") Integer customerId);

    /** Reservations for events of one organizer. Pass "" as keyword for no keyword filter. */
    @Query("select r from Reservation r where r.event.organizer.id = :organizerId "
         + "and (:keyword = '' or lower(r.customer.fullName) like lower(concat('%', :keyword, '%')) "
         + "     or lower(r.customer.email) like lower(concat('%', :keyword, '%')) "
         + "     or lower(r.event.eventName) like lower(concat('%', :keyword, '%'))) "
         + "order by r.createdAt desc")
    List<Reservation> searchForOrganizer(@Param("organizerId") Integer organizerId,
                                         @Param("keyword") String keyword);

    @Query("select r from Reservation r where r.schedule.id = :scheduleId and r.status in :statuses")
    List<Reservation> findBySchedule(@Param("scheduleId") Integer scheduleId,
                                     @Param("statuses") Collection<ReservationStatus> statuses);

    @Query("select r from Reservation r where r.event.id = :eventId and r.status in :statuses")
    List<Reservation> findByEvent(@Param("eventId") Integer eventId,
                                  @Param("statuses") Collection<ReservationStatus> statuses);

    @Query("select count(r) from Reservation r where r.schedule.id = :scheduleId")
    long countBySchedule(@Param("scheduleId") Integer scheduleId);

    @Query("select count(r) from Reservation r where r.event.id = :eventId")
    long countByEvent(@Param("eventId") Integer eventId);

    @Query("select r.status, count(r) from Reservation r where r.customer.id = :customerId group by r.status")
    List<Object[]> countByStatusForCustomer(@Param("customerId") Integer customerId);

    @Query("select r.status, count(r) from Reservation r where r.event.organizer.id = :organizerId group by r.status")
    List<Object[]> countByStatusForOrganizer(@Param("organizerId") Integer organizerId);

    @Query("select r from Reservation r where r.customer.id = :customerId order by r.createdAt desc")
    List<Reservation> findRecentForCustomer(@Param("customerId") Integer customerId, Pageable pageable);

    @Query("select r from Reservation r where r.event.organizer.id = :organizerId order by r.createdAt desc")
    List<Reservation> findRecentForOrganizer(@Param("organizerId") Integer organizerId, Pageable pageable);
}
