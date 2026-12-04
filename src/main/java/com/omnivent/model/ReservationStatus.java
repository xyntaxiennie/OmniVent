package com.omnivent.model;

/**
 * Life cycle of a reservation.
 *
 * PENDING   -> CONFIRMED | REJECTED | CANCELLED
 * CONFIRMED -> CANCELLED
 * CANCELLED and REJECTED are final.
 *
 * PENDING and CONFIRMED are "active": they hold the schedule slot.
 */
public enum ReservationStatus {
    PENDING("Pending"), CONFIRMED("Confirmed"), CANCELLED("Cancelled"), REJECTED("Rejected");

    private final String label;
    ReservationStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** CSS suffix used by the status badge (ov-status--pending, ...). */
    public String getCssClass() { return name().toLowerCase(); }

    public boolean isActive() { return this == PENDING || this == CONFIRMED; }

    public boolean canTransitionTo(ReservationStatus next) {
        switch (this) {
            case PENDING:   return next == CONFIRMED || next == REJECTED || next == CANCELLED;
            case CONFIRMED: return next == CANCELLED;
            default:        return false;
        }
    }
}
