package com.omnivent.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.omnivent.model.Event;
import com.omnivent.model.EventStatus;

public interface EventRepository extends JpaRepository<Event, Integer> {

    @Query("select e from Event e where e.organizer.id = :organizerId order by e.createdAt desc")
    List<Event> findByOrganizer(@Param("organizerId") Integer organizerId);

    /** Public search. Pass "" for keyword or category to skip that filter. */
    @Query("select e from Event e where e.status = :status "
         + "and (:keyword = '' or lower(e.eventName) like lower(concat('%', :keyword, '%')) "
         + "     or lower(e.location) like lower(concat('%', :keyword, '%')) "
         + "     or lower(e.description) like lower(concat('%', :keyword, '%'))) "
         + "and (:category = '' or e.category = :category) "
         + "order by e.createdAt desc")
    List<Event> search(@Param("status") EventStatus status,
                       @Param("keyword") String keyword,
                       @Param("category") String category);

    @Query("select distinct e.category from Event e where e.status = :status order by e.category")
    List<String> findCategories(@Param("status") EventStatus status);

    @Query("select count(e) from Event e where e.organizer.id = :organizerId")
    long countByOrganizer(@Param("organizerId") Integer organizerId);

    @Query("select count(e) from Event e where e.organizer.id = :organizerId and e.status = :status")
    long countByOrganizerAndStatus(@Param("organizerId") Integer organizerId, @Param("status") EventStatus status);
}
