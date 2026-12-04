package com.omnivent.model;

/** AVAILABLE = nobody holds the slot. BOOKED = a pending or confirmed reservation holds it. */
public enum AvailabilityStatus {
    AVAILABLE("Available"), BOOKED("Booked");

    private final String label;
    AvailabilityStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
