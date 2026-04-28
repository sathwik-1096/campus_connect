package com.campusconnect.portal.service;

import com.campusconnect.portal.dto.HelpdeskAnswerRequest;
import com.campusconnect.portal.dto.HelpdeskCreateRequest;
import com.campusconnect.portal.dto.HelpdeskResponse;
import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.HelpdeskStatus;
import com.campusconnect.portal.model.HelpdeskTicket;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.repository.HelpdeskTicketRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class HelpdeskService {

    private final HelpdeskTicketRepository helpdeskTicketRepository;
    private final UserService userService;
    private final EmailNotificationService emailNotificationService;

    public HelpdeskService(HelpdeskTicketRepository helpdeskTicketRepository,
                           UserService userService,
                           EmailNotificationService emailNotificationService) {
        this.helpdeskTicketRepository = helpdeskTicketRepository;
        this.userService = userService;
        this.emailNotificationService = emailNotificationService;
    }

    public List<HelpdeskResponse> getTickets(Long actorUserId) {
        AppUser actor = userService.getRequiredUser(actorUserId);
        List<HelpdeskTicket> tickets = actor.getRole() == Role.STUDENT
                ? helpdeskTicketRepository.findAllByCreatedByIdOrderByCreatedAtDesc(actorUserId)
                : helpdeskTicketRepository.findAllByOrderByCreatedAtDesc();

        return tickets.stream()
                .map(ticket -> toResponse(ticket, actorUserId))
                .toList();
    }

    @Transactional
    public HelpdeskResponse createTicket(HelpdeskCreateRequest request) {
        AppUser actor = userService.getRequiredUser(request.getActorUserId());

        HelpdeskTicket ticket = new HelpdeskTicket();
        ticket.setQuestion(request.getQuestion().trim());
        ticket.setStatus(HelpdeskStatus.OPEN);
        ticket.setCreatedBy(actor);
        ticket.setCreatedAt(LocalDateTime.now());

        HelpdeskTicket saved = helpdeskTicketRepository.save(ticket);

        emailNotificationService.send(
                "Campus Connect: New helpdesk query",
                actor.getFullName() + " submitted a new helpdesk query.",
                userService.getAllUsers()
        );

        return toResponse(saved, actor.getId());
    }

    @Transactional
    public HelpdeskResponse answerTicket(Long ticketId, HelpdeskAnswerRequest request) {
        HelpdeskTicket ticket = getRequiredTicket(ticketId);
        AppUser actor = userService.getRequiredUser(request.getActorUserId());
        if (actor.getRole() == Role.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Students cannot answer helpdesk queries");
        }

        ticket.setAnswerText(request.getAnswerText().trim());
        ticket.setAnsweredBy(actor);
        ticket.setAnsweredAt(LocalDateTime.now());
        ticket.setStatus(HelpdeskStatus.ANSWERED);

        HelpdeskTicket saved = helpdeskTicketRepository.save(ticket);

        emailNotificationService.send(
                "Campus Connect: Helpdesk reply posted",
                "Your helpdesk query has a new reply.",
                List.of(ticket.getCreatedBy())
        );

        return toResponse(saved, actor.getId());
    }

    @Transactional
    public void deleteTicket(Long ticketId, Long actorUserId) {
        HelpdeskTicket ticket = getRequiredTicket(ticketId);
        AppUser actor = userService.getRequiredUser(actorUserId);

        boolean moderator = actor.getRole() != Role.STUDENT;
        boolean owner = ticket.getCreatedBy().getId().equals(actorUserId);
        if (!moderator && !owner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete this helpdesk query");
        }

        helpdeskTicketRepository.delete(ticket);
    }

    @Transactional
    public HelpdeskResponse deleteAnswer(Long ticketId, Long actorUserId) {
        HelpdeskTicket ticket = getRequiredTicket(ticketId);
        if (ticket.getAnsweredBy() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This query does not have an answer to delete");
        }

        if (!ticket.getAnsweredBy().getId().equals(actorUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the original replier can delete this answer");
        }

        ticket.setAnswerText(null);
        ticket.setAnsweredBy(null);
        ticket.setAnsweredAt(null);
        ticket.setStatus(HelpdeskStatus.OPEN);

        HelpdeskTicket saved = helpdeskTicketRepository.save(ticket);
        return toResponse(saved, actorUserId);
    }

    private HelpdeskTicket getRequiredTicket(Long ticketId) {
        return helpdeskTicketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Helpdesk query not found"));
    }

    private HelpdeskResponse toResponse(HelpdeskTicket ticket, Long actorUserId) {
        HelpdeskResponse response = new HelpdeskResponse();
        AppUser actor = userService.getRequiredUser(actorUserId);
        response.setId(ticket.getId());
        response.setQuestion(ticket.getQuestion());
        response.setStatus(ticket.getStatus());
        response.setRequesterName(ticket.getCreatedBy().getFullName());
        response.setRequesterRole(ticket.getCreatedBy().getRole().name());
        response.setCreatedAt(ticket.getCreatedAt());
        response.setAnswerText(ticket.getAnswerText());
        response.setAnsweredAt(ticket.getAnsweredAt());
        response.setCanDeleteTicket(actor.getRole() == Role.ADMIN
                || actor.getRole() == Role.HOD
                || ticket.getCreatedBy().getId().equals(actorUserId));

        if (ticket.getAnsweredBy() != null) {
            response.setAnsweredByName(ticket.getAnsweredBy().getFullName());
            response.setAnsweredByRole(ticket.getAnsweredBy().getRole().name());
            response.setCanDeleteAnswer(ticket.getAnsweredBy().getId().equals(actorUserId));
        }

        return response;
    }
}
