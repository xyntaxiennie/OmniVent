package com.omnivent.exception;

import java.net.URI;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Safety net: when a service throws a BusinessRuleException that a controller did not catch,
 * go back to the previous page and show the message as an error alert.
 * (Spring Security's AccessDeniedException is deliberately NOT handled here so it becomes a 403.)
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessRuleException.class)
    public String handleBusinessRule(BusinessRuleException ex, HttpServletRequest request,
                                     RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", ex.getMessage());
        return "redirect:" + safeReturnPath(request);
    }

    /** An uploaded file is larger than spring.servlet.multipart limits. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleTooLarge(MaxUploadSizeExceededException ex, HttpServletRequest request,
                                 RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", "The image is too large. The limit is 5 MB.");
        return "redirect:" + safeReturnPath(request);
    }

    /** Only the path and query of the Referer are used, so this can never redirect to another site. */
    private String safeReturnPath(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null) {
            try {
                URI uri = URI.create(referer);
                if (uri.getRawPath() != null && uri.getRawPath().startsWith("/")) {
                    return uri.getRawPath() + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
                }
            } catch (IllegalArgumentException ignored) { /* fall through */ }
        }
        return "/";
    }
}
