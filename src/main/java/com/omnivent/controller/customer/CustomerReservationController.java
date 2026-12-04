package com.omnivent.controller.customer;

import java.util.List;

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

import com.omnivent.dto.ReservationForm;
import com.omnivent.exception.BusinessRuleException;
import com.omnivent.exception.ScheduleUnavailableException;
import com.omnivent.model.Event;
import com.omnivent.model.EventSchedule;
import com.omnivent.model.Reservation;
import com.omnivent.model.ReservationStatus;
import com.omnivent.security.CustomUserDetails;
import com.omnivent.service.EventService;
import com.omnivent.service.ReservationService;
import com.omnivent.service.ScheduleService;
import com.omnivent.service.UserService;

/**
 * My Reservations, Reservation Details, cancelling, and the 3-step "Make a Reservation" flow:
 *   1. GET  .../reserve          choose a slot + remarks
 *   2. POST .../reserve/review   review the details (nothing is saved yet)
 *   3. POST .../reserve          save the reservation (status PENDING)
 * Customers only ever see or change reservations that belong to them (checked in ReservationService).
 */
@Controller
@RequestMapping("/customer")
public class CustomerReservationController {

    private final ReservationService reservationService;
    private final EventService eventService;
    private final ScheduleService scheduleService;
    private final UserService userService;

    public CustomerReservationController(ReservationService reservationService, EventService eventService,
                                         ScheduleService scheduleService, UserService userService) {
        this.reservationService = reservationService;
        this.eventService = eventService;
        this.scheduleService = scheduleService;
        this.userService = userService;
    }

    // ------------------------------------------------------------------ list / details / cancel

    @GetMapping("/reservations")
    public String list(@AuthenticationPrincipal CustomUserDetails me,
                       @RequestParam(name = "status", required = false) ReservationStatus status,
                       Model model) {
        List<Reservation> all = reservationService.listForCustomer(me.getId());
        List<Reservation> shown = status == null ? all
                : all.stream().filter(r -> r.getStatus() == status).toList();
        model.addAttribute("reservations", shown);
        model.addAttribute("selected", status);
        model.addAttribute("statuses", ReservationStatus.values());
        model.addAttribute("totalCount", all.size());
        return "customer/reservations";
    }

    @GetMapping("/reservations/{id}")
    public String details(@AuthenticationPrincipal CustomUserDetails me,
                          @PathVariable("id") Integer id, Model model) {
        model.addAttribute("reservation", reservationService.getForCustomer(id, me.getId()));
        return "customer/reservation-details";
    }

    @PostMapping("/reservations/{id}/cancel")
    public String cancel(@AuthenticationPrincipal CustomUserDetails me,
                         @PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            reservationService.cancelByCustomer(id, me.getId());
            redirectAttributes.addFlashAttribute("success", "Reservation #" + id + " was cancelled. The slot is open again.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/customer/reservations/" + id;
    }

    // ------------------------------------------------------------------ make a reservation

    /** Step 1: pick a slot. scheduleId and remarks are optional and only pre-fill the form. */
    @GetMapping("/events/{eventId}/reserve")
    public String reserveForm(@PathVariable("eventId") Integer eventId,
                              @RequestParam(name = "scheduleId", required = false) Integer scheduleId,
                              @RequestParam(name = "remarks", required = false) String remarks,
                              Model model) {
        ReservationForm form = new ReservationForm();
        form.setScheduleId(scheduleId);
        form.setRemarks(remarks);
        model.addAttribute("reservationForm", form);
        return showStepOne(eventId, model);
    }

    /** Step 2: validate everything on the server, then show the review page. Nothing is saved. */
    @PostMapping("/events/{eventId}/reserve/review")
    public String review(@AuthenticationPrincipal CustomUserDetails me,
                         @PathVariable("eventId") Integer eventId,
                         @Validated @ModelAttribute("reservationForm") ReservationForm form,
                         BindingResult result, Model model) {
        if (!result.hasErrors()) {
            try {
                EventSchedule slot = reservationService.previewSlot(eventId, form.getScheduleId());
                model.addAttribute("event", slot.getEvent());
                model.addAttribute("schedule", slot);
                model.addAttribute("user", userService.getById(me.getId()));
                return "customer/reserve-review";
            } catch (BusinessRuleException ex) {
                result.reject("reservation.invalid", ex.getMessage());
            }
        }
        return showStepOne(eventId, model);
    }

    /** Step 3: create the reservation. The service locks the slot, so two customers cannot both get it. */
    @PostMapping("/events/{eventId}/reserve")
    public String reserve(@AuthenticationPrincipal CustomUserDetails me,
                          @PathVariable("eventId") Integer eventId,
                          @Validated @ModelAttribute("reservationForm") ReservationForm form,
                          BindingResult result, Model model, RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                EventSchedule slot = reservationService.previewSlot(eventId, form.getScheduleId());
                Reservation saved = reservationService.create(me.getId(), form);
                redirectAttributes.addFlashAttribute("success",
                        "Reservation #" + saved.getId() + " for " + slot.getEvent().getEventName()
                        + " was submitted. The organizer will confirm it soon.");
                return "redirect:/customer/reservations/" + saved.getId();
            } catch (ScheduleUnavailableException ex) {
                result.reject("reservation.taken", ex.getMessage());
                form.setScheduleId(null);
            } catch (BusinessRuleException ex) {
                result.reject("reservation.invalid", ex.getMessage());
            }
        }
        return showStepOne(eventId, model);
    }

    private String showStepOne(Integer eventId, Model model) {
        Event event = eventService.getPublished(eventId);
        List<EventSchedule> open = scheduleService.listUpcomingForPublicEvent(eventId).stream()
                .filter(EventSchedule::isAvailable).toList();
        model.addAttribute("event", event);
        model.addAttribute("slots", open);
        return "customer/reserve";
    }
}
