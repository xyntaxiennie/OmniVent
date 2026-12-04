package com.omnivent.model;

/** PUBLISHED events are visible to customers; UNPUBLISHED and ARCHIVED are hidden. */
public enum EventStatus {
    PUBLISHED("Published"), UNPUBLISHED("Unpublished"), ARCHIVED("Archived");

    private final String label;
    EventStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
