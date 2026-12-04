package com.omnivent.controller.organizer;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.omnivent.dto.ProfileForm;
import com.omnivent.exception.BusinessRuleException;
import com.omnivent.model.User;
import com.omnivent.security.CustomUserDetails;
import com.omnivent.service.DashboardService;
import com.omnivent.service.UserService;

/** Organizer Dashboard and Organizer Profile. Only role ORGANIZER can reach /organizer/** (see SecurityConfig). */
@Controller
@RequestMapping("/organizer")
public class OrganizerDashboardController {

    private final UserService userService;
    private final DashboardService dashboardService;

    public OrganizerDashboardController(UserService userService, DashboardService dashboardService) {
        this.userService = userService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        model.addAttribute("user", userService.getById(me.getId()));
        model.addAttribute("stats", dashboardService.organizerStats(me.getId()));
        model.addAttribute("recent", dashboardService.recentForOrganizer(me.getId(), 8));
        return "organizer/dashboard";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = userService.getById(me.getId());
        ProfileForm form = new ProfileForm();
        form.setFullName(user.getFullName());
        form.setContactNumber(user.getContactNumber());
        model.addAttribute("user", user);
        model.addAttribute("profileForm", form);
        return "organizer/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@AuthenticationPrincipal CustomUserDetails me,
                                @Validated @ModelAttribute("profileForm") ProfileForm form,
                                BindingResult result, Model model, RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                userService.updateProfile(me.getId(), form);
                redirectAttributes.addFlashAttribute("success", "Your profile was updated.");
                return "redirect:/organizer/profile";
            } catch (BusinessRuleException ex) {
                result.rejectValue("currentPassword", "incorrect", ex.getMessage());
            }
        }
        model.addAttribute("user", userService.getById(me.getId()));
        return "organizer/profile";
    }
}
