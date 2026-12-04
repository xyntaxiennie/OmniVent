package com.omnivent.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Make a Reservation form: which slot, plus optional remarks. */
public class ReservationForm {

    @NotNull(message = "Choose a date and time slot.")
    private Integer scheduleId;

    @Size(max = 500, message = "Remarks must be at most 500 characters.")
    private String remarks;

    public Integer getScheduleId() { return scheduleId; }
    public void setScheduleId(Integer scheduleId) { this.scheduleId = scheduleId; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
