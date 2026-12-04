package com.omnivent.dto;

import org.springframework.web.multipart.MultipartFile;

import com.omnivent.model.Event;
import com.omnivent.model.EventStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Add Event / Edit Event form. */
public class EventForm {

    @NotBlank(message = "Event name is required.")
    @Size(max = 150, message = "Event name must be at most 150 characters.")
    private String eventName;

    @NotBlank(message = "Description is required.")
    @Size(max = 5000, message = "Description must be at most 5000 characters.")
    private String description;

    @NotBlank(message = "Category is required.")
    @Size(max = 60, message = "Category must be at most 60 characters.")
    private String category;

    @NotBlank(message = "Location is required.")
    @Size(max = 200, message = "Location must be at most 200 characters.")
    private String location;

    @NotNull(message = "Choose a status.")
    private EventStatus status = EventStatus.UNPUBLISHED;

    /** Optional. On edit, leaving it empty keeps the current image. */
    private MultipartFile imageFile;

    /** Pre-fills the edit form from an existing event. */
    public static EventForm from(Event e) {
        EventForm f = new EventForm();
        f.eventName = e.getEventName();
        f.description = e.getDescription();
        f.category = e.getCategory();
        f.location = e.getLocation();
        f.status = e.getStatus();
        return f;
    }

    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public EventStatus getStatus() { return status; }
    public void setStatus(EventStatus status) { this.status = status; }
    public MultipartFile getImageFile() { return imageFile; }
    public void setImageFile(MultipartFile imageFile) { this.imageFile = imageFile; }
}
