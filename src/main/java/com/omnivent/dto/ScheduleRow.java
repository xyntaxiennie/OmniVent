package com.omnivent.dto;

import com.omnivent.model.EventSchedule;
import com.omnivent.model.Reservation;

/** A schedule slot plus the active reservation holding it (null when the slot is free). */
public class ScheduleRow {
    private final EventSchedule schedule;
    private final Reservation reservation;

    public ScheduleRow(EventSchedule schedule, Reservation reservation) {
        this.schedule = schedule;
        this.reservation = reservation;
    }

    public EventSchedule getSchedule() { return schedule; }
    public Reservation getReservation() { return reservation; }
}
