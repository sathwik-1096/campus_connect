package com.campusconnect.portal.service;

import com.campusconnect.portal.dto.EventCreateRequest;
import com.campusconnect.portal.dto.EventLikeResponse;
import com.campusconnect.portal.dto.EventResponse;
import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Event;
import com.campusconnect.portal.model.EventLike;
import com.campusconnect.portal.model.EventType;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.repository.EventLikeRepository;
import com.campusconnect.portal.repository.EventRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final EventLikeRepository eventLikeRepository;
    private final UserService userService;
    private final ClubAccessService clubAccessService;
    private final EmailNotificationService emailNotificationService;

    public EventService(EventRepository eventRepository,
                        EventLikeRepository eventLikeRepository,
                        UserService userService,
                        ClubAccessService clubAccessService,
                        EmailNotificationService emailNotificationService) {
        this.eventRepository = eventRepository;
        this.eventLikeRepository = eventLikeRepository;
        this.userService = userService;
        this.clubAccessService = clubAccessService;
        this.emailNotificationService = emailNotificationService;
    }

    public List<EventResponse> getAllEvents(Long actorUserId) {
        try {
            return eventRepository.findAllByOrderByCreatedAtDesc()
                    .stream()
                    .map(event -> toResponse(event, actorUserId))
                    .toList();
        } catch (RuntimeException exception) {
            return eventRepository.findAllEventRows()
                    .stream()
                    .map(row -> toResponse(row, actorUserId))
                    .toList();
        }
    }

    @Transactional
    public EventResponse createEvent(EventCreateRequest request) {
        AppUser actor = userService.getRequiredUser(request.getActorUserId());
        if (actor.getRole() == Role.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Students cannot post events");
        }

        validateEventPayload(request);

        Event event = new Event();
        event.setTitle(request.getTitle().trim());
        event.setDescription(request.getDescription().trim());
        event.setType(request.getType());
        event.setMediaData(request.getMediaData());
        event.setExternalUrl(request.getExternalUrl());
        event.setCreatedBy(actor);
        event.setCreatedAt(LocalDateTime.now());

        Event saved = eventRepository.save(event);

        emailNotificationService.send(
                "Campus Connect: New event posted",
                actor.getRole() + " posted a new event: " + saved.getTitle(),
                userService.getAllUsers()
        );

        return toResponse(saved, actor.getId());
    }

    @Transactional
    public void deleteEvent(Long eventId, Long actorUserId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        AppUser actor = userService.getRequiredUser(actorUserId);

        boolean canDelete = actor.getRole() == Role.ADMIN
                || actor.getRole() == Role.HOD
                || event.getCreatedBy().getId().equals(actorUserId)
                || clubAccessService.canManageMentionedContent(event.getTitle(), actorUserId);
        if (!canDelete) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete this event");
        }

        eventRepository.delete(event);
    }

    @Transactional
    public EventLikeResponse toggleLike(Long eventId, Long actorUserId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        AppUser actor = userService.getRequiredUser(actorUserId);

        eventLikeRepository.findByEventIdAndUserId(eventId, actorUserId)
                .ifPresentOrElse(
                        eventLikeRepository::delete,
                        () -> {
                            EventLike eventLike = new EventLike();
                            eventLike.setEvent(event);
                            eventLike.setUser(actor);
                            eventLikeRepository.save(eventLike);
                        }
                );

        EventLikeResponse response = new EventLikeResponse();
        response.setEventId(eventId);
        response.setLikeCount(eventLikeRepository.countByEvent(event));
        response.setLikedByCurrentUser(eventLikeRepository.findByEventIdAndUserId(eventId, actorUserId).isPresent());
        return response;
    }

    private void validateEventPayload(EventCreateRequest request) {
        EventType type = request.getType();
        if ((type == EventType.IMAGE || type == EventType.VIDEO || type == EventType.PDF)
                && (request.getMediaData() == null || request.getMediaData().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Media data is required for this event type");
        }
        if (type == EventType.LINK && (request.getExternalUrl() == null || request.getExternalUrl().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "External URL is required for link events");
        }
    }

    private EventResponse toResponse(Event event, Long actorUserId) {
        EventResponse response = new EventResponse();
        response.setId(event.getId());
        response.setTitle(event.getTitle());
        response.setDescription(event.getDescription());
        response.setType(event.getType());
        response.setMediaData(normalizeMediaData(event.getMediaData(), event.getType()));
        response.setExternalUrl(event.getExternalUrl());
        response.setAuthorName(event.getCreatedBy().getFullName());
        response.setAuthorRole(event.getCreatedBy().getRole().name());
        response.setCreatedAt(event.getCreatedAt());
        try {
            response.setLikeCount(eventLikeRepository.countByEvent(event));
            response.setLikedByCurrentUser(actorUserId != null
                    && eventLikeRepository.findByEventIdAndUserId(event.getId(), actorUserId).isPresent());
        } catch (RuntimeException ignored) {
            response.setLikeCount(0);
            response.setLikedByCurrentUser(false);
        }

        try {
            userService.findUser(actorUserId)
                    .ifPresent(actor -> response.setCanDelete(
                            actor.getRole() == Role.ADMIN
                                    || actor.getRole() == Role.HOD
                                    || event.getCreatedBy().getId().equals(actorUserId)
                                    || clubAccessService.canManageMentionedContent(event.getTitle(), actorUserId)
                    ));
        } catch (RuntimeException ignored) {
            response.setCanDelete(false);
        }
        return response;
    }

    private EventResponse toResponse(Object[] row, Long actorUserId) {
        EventResponse response = new EventResponse();

        Long eventId = row[0] instanceof Number number ? number.longValue() : null;
        Long createdByUserId = row[6] instanceof Number number ? number.longValue() : null;

        response.setId(eventId);
        response.setTitle(row[1] != null ? row[1].toString() : "Untitled Event");
        response.setDescription(row[2] != null ? row[2].toString() : "");
        EventType eventType = parseEventType(row[3]);
        response.setType(eventType);
        response.setMediaData(normalizeMediaData(row[4] != null ? row[4].toString() : null, eventType));
        response.setExternalUrl(row[5] != null ? row[5].toString() : null);
        response.setCreatedAt(parseCreatedAt(row[7]));

        userService.findUser(createdByUserId)
                .ifPresentOrElse(
                        author -> {
                            response.setAuthorName(author.getFullName());
                            response.setAuthorRole(author.getRole().name());
                        },
                        () -> {
                            response.setAuthorName("Unknown User");
                            response.setAuthorRole("UNKNOWN");
                        }
                );

        if (eventId != null) {
            try {
                response.setLikedByCurrentUser(actorUserId != null
                        && eventLikeRepository.findByEventIdAndUserId(eventId, actorUserId).isPresent());
            } catch (RuntimeException ignored) {
                response.setLikedByCurrentUser(false);
            }
        }

        userService.findUser(actorUserId)
                .ifPresent(actor -> response.setCanDelete(
                        actor.getRole() == Role.ADMIN
                                || actor.getRole() == Role.HOD
                                || (createdByUserId != null && createdByUserId.equals(actorUserId))
                                || clubAccessService.canManageMentionedContent(response.getTitle(), actorUserId)
                ));

        return response;
    }

    private EventType parseEventType(Object rawType) {
        if (rawType == null) {
            return EventType.TEXT;
        }
        try {
            return EventType.valueOf(rawType.toString().trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return EventType.TEXT;
        }
    }

    private LocalDateTime parseCreatedAt(Object rawCreatedAt) {
        if (rawCreatedAt instanceof LocalDateTime localDateTime) {
            return localDateTime;
        }
        if (rawCreatedAt instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (rawCreatedAt instanceof java.util.Date date) {
            return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
        }
        return LocalDateTime.now();
    }

    private String normalizeMediaData(String mediaData, EventType eventType) {
        if (mediaData == null || mediaData.isBlank()) {
            return null;
        }

        String trimmed = mediaData.trim();
        if (trimmed.startsWith("data:") || trimmed.startsWith("blob:") || trimmed.startsWith("http")) {
            return trimmed;
        }

        if ((eventType == EventType.PDF || eventType == EventType.IMAGE || eventType == EventType.VIDEO)
                && trimmed.matches("\\d+")) {
            return null;
        }

        return trimmed;
    }
}
