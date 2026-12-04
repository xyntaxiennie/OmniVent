package com.omnivent.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.omnivent.dto.RegistrationForm;
import com.omnivent.exception.BusinessRuleException;
import com.omnivent.model.Role;
import com.omnivent.security.CustomUserDetails;
import com.omnivent.service.UserService;

/**
 * Login page and customer registration.
 * The login form itself is processed by Spring Security (see SecurityConfig), not by this class.
 * Logout is POST /logout, also handled by Spring Security.
 */
@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal CustomUserDetails me,
                        @RequestParam(name = "error", required = false) String error,
                        @RequestParam(name = "logout", required = false) String logout,
                        Model model) {
        if (me != null) { return redirectToDashboard(me); }
        if (error != null) { model.addAttribute("error", "Invalid email or password."); }
        if (logout != null) { model.addAttribute("info", "You have been logged out."); }
        return "public/login";
    }

    @GetMapping("/register")
    public String registerForm(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        if (me != null) { return redirectToDashboard(me); }
        model.addAttribute("form", new RegistrationForm());
        return "public/register";
    }

    @PostMapping("/register")
    public String register(@Validated @ModelAttribute("form") RegistrationForm form,
                           BindingResult result, RedirectAttributes redirectAttributes) {
        if (!result.hasErrors()) {
            try {
                userService.registerCustomer(form);
                redirectAttributes.addFlashAttribute("success", "Account created. You can log in now.");
                return "redirect:/login";
            } catch (BusinessRuleException ex) {
                result.rejectValue("email", "duplicate", ex.getMessage());
            }
        }
        return "public/register";
    }

    private String redirectToDashboard(CustomUserDetails me) {
        return me.getRole() == Role.ORGANIZER ? "redirect:/organizer/dashboard" : "redirect:/customer/dashboard";
    }
}
