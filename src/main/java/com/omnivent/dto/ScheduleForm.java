package com.omnivent.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.omnivent.model.EventSchedule;

import jakarta.validation.constraints.NotNull;

/** Add / edit one date and time slot. */
public class ScheduleForm {

    @NotNull(message = "Choose a date.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate eventDate;

    @NotNull(message = "Choose a start time.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "Choose an end time.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    public static ScheduleForm from(EventSchedule s) {
        ScheduleForm f = new ScheduleForm();
        f.eventDate = s.getEventDate();
        f.startTime = s.getStartTime();
        f.endTime = s.getEndTime();
        return f;
    }

    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
}
