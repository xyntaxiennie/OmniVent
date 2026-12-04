package com.omnivent.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.omnivent.model.AvailabilityStatus;
import com.omnivent.model.EventSchedule;

import jakarta.persistence.LockModeType;

public interface EventScheduleRepository extends JpaRepository<EventSchedule, Integer> {

    @Query("select s from EventSchedule s where s.event.id = :eventId order by s.eventDate, s.startTime")
    List<EventSchedule> findByEvent(@Param("eventId") Integer eventId);

    @Query("select count(s) from EventSchedule s where s.event.id = :eventId "
         + "and s.availabilityStatus = :availability "
         + "and (s.eventDate > :today or (s.eventDate = :today and s.startTime > :now))")
    long countOpenSlots(@Param("eventId") Integer eventId,
                        @Param("availability") AvailabilityStatus availability,
                        @Param("today") LocalDate today,
                        @Param("now") LocalTime now);

    /** Number of other slots of the same event that overlap the given time range. excludeId = -1 when adding. */
    @Query("select count(s) from EventSchedule s where s.event.id = :eventId and s.eventDate = :day "
         + "and s.startTime < :newEnd and s.endTime > :newStart and s.id <> :excludeId")
    long countOverlapping(@Param("eventId") Integer eventId,
                          @Param("day") LocalDate day,
                          @Param("newStart") LocalTime newStart,
                          @Param("newEnd") LocalTime newEnd,
                          @Param("excludeId") Integer excludeId);

    /** SELECT ... FOR UPDATE: other transactions wait here, which prevents simultaneous double booking. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from EventSchedule s where s.id = :id")
    Optional<EventSchedule> findByIdForUpdate(@Param("id") Integer id);
}
