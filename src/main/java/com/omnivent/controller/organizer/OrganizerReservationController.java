package com.omnivent.controller.organizer;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.omnivent.exception.BusinessRuleException;
import com.omnivent.model.Reservation;
import com.omnivent.model.ReservationStatus;
import com.omnivent.security.CustomUserDetails;
import com.omnivent.service.ReservationService;

/**
 * Manage Reservations and Reservation Details for organizers.
 * An organizer only ever sees reservations of events they own (checked in ReservationService).
 */
@Controller
@RequestMapping("/organizer/reservations")
public class OrganizerReservationController {

    private final ReservationService reservationService;

    public OrganizerReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal CustomUserDetails me,
                       @RequestParam(name = "keyword", required = false) String keyword,
                       @RequestParam(name = "status", required = false) ReservationStatus status,
                       Model model) {
        model.addAttribute("reservations", reservationService.searchForOrganizer(me.getId(), keyword, status));
        model.addAttribute("keyword", keyword == null ? "" : keyword.trim());
        model.addAttribute("selected", status);
        model.addAttribute("statuses", ReservationStatus.values());
        return "organizer/reservations";
    }

    @GetMapping("/{id}")
    public String details(@AuthenticationPrincipal CustomUserDetails me,
                          @PathVariable("id") Integer id, Model model) {
        model.addAttribute("reservation", reservationService.getForOrganizer(id, me.getId()));
        return "organizer/reservation-details";
    }

    /** Confirm, reject or cancel. "from" decides whether to return to the list or the details page. */
    @PostMapping("/{id}/status")
    public String changeStatus(@AuthenticationPrincipal CustomUserDetails me,
                               @PathVariable("id") Integer id,
                               @RequestParam("status") ReservationStatus status,
                               @RequestParam(name = "from", defaultValue = "details") String from,
                               RedirectAttributes redirectAttributes) {
        try {
            Reservation r = reservationService.changeStatusByOrganizer(id, me.getId(), status);
            redirectAttributes.addFlashAttribute("success",
                    "Reservation #" + r.getId() + " is now " + r.getStatus().getLabel().toLowerCase() + ".");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "list".equals(from) ? "redirect:/organizer/reservations" : "redirect:/organizer/reservations/" + id;
    }
}
