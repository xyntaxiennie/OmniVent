package com.omnivent.exception;

/** The chosen slot is already held by another active reservation (or is closed). */
public class ScheduleUnavailableException extends BusinessRuleException {
    public ScheduleUnavailableException() {
        super("Sorry, that time slot was just taken. Please choose another one.");
    }
}
