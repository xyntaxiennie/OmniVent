package com.omnivent.dto;

import com.omnivent.model.Event;

/** An event plus how many upcoming slots are still open. Used by Browse Events and the organizer list. */
public class EventCard {
    private final Event event;
    private final long openSlots;

    public EventCard(Event event, long openSlots) { this.event = event; this.openSlots = openSlots; }

    public Event getEvent() { return event; }
    public long getOpenSlots() { return openSlots; }
}
