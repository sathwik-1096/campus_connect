package com.campusconnect.portal.controller;

import com.campusconnect.portal.dto.HelpdeskAnswerRequest;
import com.campusconnect.portal.dto.HelpdeskCreateRequest;
import com.campusconnect.portal.dto.HelpdeskResponse;
import com.campusconnect.portal.service.HelpdeskService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/helpdesk")
public class HelpdeskController {

    private final HelpdeskService helpdeskService;

    public HelpdeskController(HelpdeskService helpdeskService) {
        this.helpdeskService = helpdeskService;
    }

    @GetMapping
    public List<HelpdeskResponse> getTickets(@RequestParam Long actorUserId) {
        return helpdeskService.getTickets(actorUserId);
    }

    @PostMapping
    public HelpdeskResponse createTicket(@Valid @RequestBody HelpdeskCreateRequest request) {
        return helpdeskService.createTicket(request);
    }

    @PutMapping("/{ticketId}/answer")
    public HelpdeskResponse answerTicket(@PathVariable Long ticketId,
                                         @Valid @RequestBody HelpdeskAnswerRequest request) {
        return helpdeskService.answerTicket(ticketId, request);
    }

    @DeleteMapping("/{ticketId}/answer")
    public HelpdeskResponse deleteAnswer(@PathVariable Long ticketId, @RequestParam Long actorUserId) {
        return helpdeskService.deleteAnswer(ticketId, actorUserId);
    }

    @DeleteMapping("/{ticketId}")
    public void deleteTicket(@PathVariable Long ticketId, @RequestParam Long actorUserId) {
        helpdeskService.deleteTicket(ticketId, actorUserId);
    }
}
