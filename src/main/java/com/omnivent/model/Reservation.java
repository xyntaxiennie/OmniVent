package com.omnivent.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.*;

/**
 * Table: reservations. The database also has a generated column
 * active_schedule_id (the double-booking guard); it is maintained by the
 * database itself, so it is intentionally not mapped here.
 */
@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_id")
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(optional = false)
    @JoinColumn(name = "schedule_id", nullable = false)
    private EventSchedule schedule;

    @Column(name = "reservation_date", nullable = false)
    private LocalDate reservationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "reservation_status", nullable = false)
    private ReservationStatus status = ReservationStatus.PENDING;

    @Column(length = 500)
    private String remarks;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); updatedAt = createdAt; }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    // Convenience checks used by templates to decide which buttons to show.
    // (The JPA mapping is on the fields, so these methods are not persisted.)
    public boolean isConfirmable() { return status.canTransitionTo(ReservationStatus.CONFIRMED); }
    public boolean isRejectable() { return status.canTransitionTo(ReservationStatus.REJECTED); }
    public boolean isOrganizerCancellable() { return status.canTransitionTo(ReservationStatus.CANCELLED); }
    /** Customers may cancel only while the status allows it and the slot has not started. */
    public boolean isCustomerCancellable() {
        return status.canTransitionTo(ReservationStatus.CANCELLED) && schedule.isUpcoming();
    }

    public Integer getId() { return id; }
    public User getCustomer() { return customer; }
    public void setCustomer(User customer) { this.customer = customer; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
    public EventSchedule getSchedule() { return schedule; }
    public void setSchedule(EventSchedule schedule) { this.schedule = schedule; }
    public LocalDate getReservationDate() { return reservationDate; }
    public void setReservationDate(LocalDate reservationDate) { this.reservationDate = reservationDate; }
    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
