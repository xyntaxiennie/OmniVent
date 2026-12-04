package com.omnivent.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.omnivent.dto.EventCard;
import com.omnivent.model.Event;
import com.omnivent.model.EventSchedule;
import com.omnivent.service.EventService;
import com.omnivent.service.ScheduleService;

/**
 * Public pages (no login needed): Home, About, Browse Events, Event Details.
 * Everything shown here comes from the database through the services.
 */
@Controller
public class PublicController {

    private final EventService eventService;
    private final ScheduleService scheduleService;

    public PublicController(EventService eventService, ScheduleService scheduleService) {
        this.eventService = eventService;
        this.scheduleService = scheduleService;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<EventCard> featured = eventService.searchPublished("", "").stream().limit(3).toList();
        model.addAttribute("featured", featured);
        return "public/home";
    }

    @GetMapping("/about")
    public String about() {
        return "public/about";
    }

    /** Browse Events with optional keyword (q) and category filters. */
    @GetMapping("/events")
    public String browse(@RequestParam(name = "q", required = false) String q,
                         @RequestParam(name = "category", required = false) String category,
                         Model model) {
        model.addAttribute("cards", eventService.searchPublished(q, category));
        model.addAttribute("categories", eventService.publishedCategories());
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("category", category == null ? "" : category.trim());
        return "public/events";
    }

    /** Event Details. Unpublished or archived events answer 404 for everyone. */
    @GetMapping("/events/{id}")
    public String details(@PathVariable("id") Integer id, Model model) {
        Event event = eventService.getPublished(id);
        List<EventSchedule> schedules = scheduleService.listUpcomingForPublicEvent(id);
        long open = schedules.stream().filter(EventSchedule::isAvailable).count();
        model.addAttribute("event", event);
        model.addAttribute("schedules", schedules);
        model.addAttribute("openCount", open);
        return "public/event-details";
    }
}
