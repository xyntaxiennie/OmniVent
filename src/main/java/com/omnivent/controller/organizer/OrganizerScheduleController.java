package com.omnivent.controller.organizer;

import java.time.LocalDate;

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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.omnivent.dto.ScheduleForm;
import com.omnivent.exception.BusinessRuleException;
import com.omnivent.model.Event;
import com.omnivent.model.EventSchedule;
import com.omnivent.security.CustomUserDetails;
import com.omnivent.service.EventService;
import com.omnivent.service.ScheduleService;

/** Manage Schedules: add, edit and remove the dates and time slots of one of the organizer's events. */
@Controller
@RequestMapping("/organizer")
public class OrganizerScheduleController {

    private final ScheduleService scheduleService;
    private final EventService eventService;

    public OrganizerScheduleController(ScheduleService scheduleService, EventService eventService) {
        this.scheduleService = scheduleService;
        this.eventService = eventService;
    }

    @GetMapping("/events/{eventId}/schedules")
    public String list(@AuthenticationPrincipal CustomUserDetails me,
                       @PathVariable("eventId") Integer eventId, Model model) {
        model.addAttribute("scheduleForm", new ScheduleForm());
        return listPage(model, eventId, me.getId());
    }

    @PostMapping("/events/{eventId}/schedules")
    public String add(@AuthenticationPrincipal CustomUserDetails me,
                      @PathVariable("eventId") Integer eventId,
                      @Validated @ModelAttribute("scheduleForm") ScheduleForm form, BindingResult result,
                      Model model, RedirectAttributes redirectAttributes) {
        eventService.getOwned(eventId, me.getId());   // 404 / 403 first
        if (!result.hasErrors()) {
            try {
                scheduleService.add(eventId, form, me.getId());
                redirectAttributes.addFlashAttribute("success", "Time slot added.");
                return "redirect:/organizer/events/" + eventId + "/schedules";
            } catch (BusinessRuleException ex) {
                result.reject("schedule.invalid", ex.getMessage());
            }
        }
        return listPage(model, eventId, me.getId());
    }

    @GetMapping("/schedules/{id}/edit")
    public String editForm(@AuthenticationPrincipal CustomUserDetails me,
                           @PathVariable("id") Integer id, Model model) {
        EventSchedule schedule = scheduleService.getOwnedSchedule(id, me.getId());
        model.addAttribute("scheduleForm", ScheduleForm.from(schedule));
        return editPage(model, schedule);
    }

    @PostMapping("/schedules/{id}/edit")
    public String edit(@AuthenticationPrincipal CustomUserDetails me,
                       @PathVariable("id") Integer id,
                       @Validated @ModelAttribute("scheduleForm") ScheduleForm form, BindingResult result,
                       Model model, RedirectAttributes redirectAttributes) {
        EventSchedule schedule = scheduleService.getOwnedSchedule(id, me.getId());
        if (!result.hasErrors()) {
            try {
                scheduleService.update(id, form, me.getId());
                redirectAttributes.addFlashAttribute("success", "Time slot updated.");
                return "redirect:/organizer/events/" + schedule.getEvent().getId() + "/schedules";
            } catch (BusinessRuleException ex) {
                result.reject("schedule.invalid", ex.getMessage());
            }
        }
        return editPage(model, schedule);
    }

    @PostMapping("/schedules/{id}/delete")
    public String delete(@AuthenticationPrincipal CustomUserDetails me,
                         @PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        Integer eventId = scheduleService.getOwnedSchedule(id, me.getId()).getEvent().getId();
        try {
            scheduleService.delete(id, me.getId());
            redirectAttributes.addFlashAttribute("success", "Time slot removed.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/organizer/events/" + eventId + "/schedules";
    }

    // ------------------------------------------------------------------ helpers

    private String listPage(Model model, Integer eventId, Integer organizerId) {
        Event event = eventService.getOwned(eventId, organizerId);
        model.addAttribute("event", event);
        model.addAttribute("rows", scheduleService.listForOrganizer(eventId, organizerId));
        model.addAttribute("today", LocalDate.now());
        return "organizer/schedules";
    }

    private String editPage(Model model, EventSchedule schedule) {
        model.addAttribute("event", schedule.getEvent());
        model.addAttribute("schedule", schedule);
        model.addAttribute("today", LocalDate.now());
        return "organizer/schedule-edit";
    }
}
