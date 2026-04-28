package com.campusconnect.portal.controller;

import com.campusconnect.portal.dto.EventCreateRequest;
import com.campusconnect.portal.dto.EventLikeResponse;
import com.campusconnect.portal.dto.EventResponse;
import com.campusconnect.portal.service.EventService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public List<EventResponse> getAllEvents(@RequestParam(required = false) Long actorUserId) {
        return eventService.getAllEvents(actorUserId);
    }

    @PostMapping
    public EventResponse createEvent(@Valid @RequestBody EventCreateRequest request) {
        return eventService.createEvent(request);
    }

    @DeleteMapping("/{eventId}")
    public void deleteEvent(@PathVariable Long eventId, @RequestParam Long actorUserId) {
        eventService.deleteEvent(eventId, actorUserId);
    }

    @PostMapping("/{eventId}/likes")
    public EventLikeResponse toggleLike(@PathVariable Long eventId, @RequestParam Long actorUserId) {
        return eventService.toggleLike(eventId, actorUserId);
    }
}
