package com.omnivent.controller.organizer;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.omnivent.dto.EventForm;
import com.omnivent.exception.BusinessRuleException;
import com.omnivent.model.Event;
import com.omnivent.model.EventStatus;
import com.omnivent.security.CustomUserDetails;
import com.omnivent.service.EventService;

/**
 * Manage Events, Add Event, Edit Event, publish / unpublish / archive, delete.
 * EventService checks that the logged-in organizer owns the event (403 otherwise).
 */
@Controller
@RequestMapping("/organizer/events")
public class OrganizerEventController {

    private final EventService eventService;

    public OrganizerEventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        model.addAttribute("cards", eventService.listForOrganizer(me.getId()));
        return "organizer/events";
    }

    // ------------------------------------------------------------------ add

    @GetMapping("/new")
    public String addForm(Model model) {
        model.addAttribute("eventForm", new EventForm());
        return addPage(model);
    }

    @PostMapping("/new")
    public String add(@AuthenticationPrincipal CustomUserDetails me,
                      @Validated @ModelAttribute("eventForm") EventForm form, BindingResult result,
                      Model model, RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                Event saved = eventService.create(form, me.getId());
                redirectAttributes.addFlashAttribute("success",
                        "Event \"" + saved.getEventName() + "\" was created. Now add its dates and time slots.");
                return "redirect:/organizer/events/" + saved.getId() + "/schedules";
            } catch (BusinessRuleException ex) {
                result.reject("event.invalid", ex.getMessage());
            }
        }
        return addPage(model);
    }

    // ------------------------------------------------------------------ edit

    @GetMapping("/{id}/edit")
    public String editForm(@AuthenticationPrincipal CustomUserDetails me,
                           @PathVariable("id") Integer id, Model model) {
        Event event = eventService.getOwned(id, me.getId());
        model.addAttribute("eventForm", EventForm.from(event));
        return editPage(model, event);
    }

    @PostMapping("/{id}/edit")
    public String edit(@AuthenticationPrincipal CustomUserDetails me,
                       @PathVariable("id") Integer id,
                       @Validated @ModelAttribute("eventForm") EventForm form, BindingResult result,
                       Model model, RedirectAttributes redirectAttributes) {
        Event event = eventService.getOwned(id, me.getId());   // 404 / 403 before anything else
        if (!result.hasErrors()) {
            try {
                eventService.update(id, form, me.getId());
                redirectAttributes.addFlashAttribute("success", "Event updated.");
                return "redirect:/organizer/events";
            } catch (BusinessRuleException ex) {
                result.reject("event.invalid", ex.getMessage());
            }
        }
        return editPage(model, event);
    }

    // ------------------------------------------------------------------ status and delete

    /** Publish, unpublish or archive. The status value must be one of the EventStatus constants. */
    @PostMapping("/{id}/status")
    public String changeStatus(@AuthenticationPrincipal CustomUserDetails me,
                               @PathVariable("id") Integer id,
                               @RequestParam("status") EventStatus status,
                               RedirectAttributes redirectAttributes) {
        Event event = eventService.setStatus(id, me.getId(), status);
        redirectAttributes.addFlashAttribute("success",
                "\"" + event.getEventName() + "\" is now " + status.getLabel().toLowerCase() + ".");
        return "redirect:/organizer/events";
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal CustomUserDetails me,
                         @PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        boolean archived = eventService.deleteOrArchive(id, me.getId());
        if (archived) {
            redirectAttributes.addFlashAttribute("info",
                    "This event has reservation history, so it was archived instead of deleted.");
        } else {
            redirectAttributes.addFlashAttribute("success", "Event deleted.");
        }
        return "redirect:/organizer/events";
    }

    // ------------------------------------------------------------------ helpers

    private String addPage(Model model) {
        model.addAttribute("statuses", EventStatus.values());
        model.addAttribute("editing", false);
        return "organizer/event-form";
    }

    private String editPage(Model model, Event event) {
        model.addAttribute("statuses", EventStatus.values());
        model.addAttribute("editing", true);
        model.addAttribute("event", event);
        return "organizer/event-form";
    }
}
