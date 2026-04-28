package com.campusconnect.portal.service;

import com.campusconnect.portal.dto.NoticeCreateRequest;
import com.campusconnect.portal.dto.NoticeLikeResponse;
import com.campusconnect.portal.dto.NoticeResponse;
import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Notice;
import com.campusconnect.portal.model.NoticeLike;
import com.campusconnect.portal.model.NoticeType;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.repository.NoticeLikeRepository;
import com.campusconnect.portal.repository.NoticeRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class NoticeService {

    private final NoticeRepository noticeRepository;
    private final NoticeLikeRepository noticeLikeRepository;
    private final UserService userService;
    private final ClubAccessService clubAccessService;
    private final EmailNotificationService emailNotificationService;

    public NoticeService(NoticeRepository noticeRepository,
                         NoticeLikeRepository noticeLikeRepository,
                         UserService userService,
                         ClubAccessService clubAccessService,
                         EmailNotificationService emailNotificationService) {
        this.noticeRepository = noticeRepository;
        this.noticeLikeRepository = noticeLikeRepository;
        this.userService = userService;
        this.clubAccessService = clubAccessService;
        this.emailNotificationService = emailNotificationService;
    }

    public List<NoticeResponse> getAllNotices(Long actorUserId) {
        try {
            return noticeRepository.findAllByOrderByCreatedAtDesc()
                    .stream()
                    .map(notice -> toResponse(notice, actorUserId))
                    .toList();
        } catch (RuntimeException exception) {
            return noticeRepository.findAllNoticeRows()
                    .stream()
                    .map(row -> toResponse(row, actorUserId))
                    .toList();
        }
    }

    public List<NoticeResponse> getNoticesByAuthor(Long actorUserId, Long createdByUserId) {
        try {
            return noticeRepository.findAllByCreatedByIdOrderByCreatedAtDesc(createdByUserId)
                    .stream()
                    .map(notice -> toResponse(notice, actorUserId))
                    .toList();
        } catch (RuntimeException exception) {
            return getAllNotices(actorUserId).stream()
                    .filter(notice -> notice.getAuthorName() != null)
                    .filter(notice -> userService.findUser(createdByUserId)
                            .map(user -> user.getFullName().equalsIgnoreCase(notice.getAuthorName()))
                            .orElse(false))
                    .toList();
        }
    }

    @Transactional
    public NoticeResponse createNotice(NoticeCreateRequest request) {
        AppUser actor = userService.getRequiredUser(request.getActorUserId());
        if (actor.getRole() == Role.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Students cannot post notices");
        }

        validateNoticePayload(request);

        Notice notice = new Notice();
        notice.setTitle(request.getTitle().trim());
        notice.setDescription(request.getDescription().trim());
        notice.setType(request.getType());
        notice.setMediaData(request.getMediaData());
        notice.setExternalUrl(request.getExternalUrl());
        notice.setCreatedBy(actor);
        notice.setCreatedAt(LocalDateTime.now());

        Notice saved = noticeRepository.save(notice);

        emailNotificationService.send(
                "Campus Connect: New notice posted",
                actor.getRole() + " posted a new notice: " + saved.getTitle(),
                userService.getAllUsers()
        );

        return toResponse(saved, actor.getId());
    }

    @Transactional
    public void deleteNotice(Long noticeId, Long actorUserId) {
        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notice not found"));
        AppUser actor = userService.getRequiredUser(actorUserId);

        boolean canDelete = actor.getRole() == Role.ADMIN
                || actor.getRole() == Role.HOD
                || notice.getCreatedBy().getId().equals(actorUserId)
                || clubAccessService.canManageMentionedContent(notice.getTitle(), actorUserId);
        if (!canDelete) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete this notice");
        }

        noticeRepository.delete(notice);
    }

    @Transactional
    public NoticeLikeResponse toggleLike(Long noticeId, Long actorUserId) {
        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notice not found"));
        AppUser actor = userService.getRequiredUser(actorUserId);

        noticeLikeRepository.findByNoticeIdAndUserId(noticeId, actorUserId)
                .ifPresentOrElse(
                        noticeLikeRepository::delete,
                        () -> {
                            NoticeLike noticeLike = new NoticeLike();
                            noticeLike.setNotice(notice);
                            noticeLike.setUser(actor);
                            noticeLikeRepository.save(noticeLike);
                        }
                );

        NoticeLikeResponse response = new NoticeLikeResponse();
        response.setNoticeId(noticeId);
        response.setLikeCount(noticeLikeRepository.countByNotice(notice));
        response.setLikedByCurrentUser(noticeLikeRepository.findByNoticeIdAndUserId(noticeId, actorUserId).isPresent());
        return response;
    }

    private void validateNoticePayload(NoticeCreateRequest request) {
        NoticeType type = request.getType();
        if ((type == NoticeType.IMAGE || type == NoticeType.VIDEO || type == NoticeType.PDF)
                && (request.getMediaData() == null || request.getMediaData().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Media data is required for this notice type");
        }
        if (type == NoticeType.LINK && (request.getExternalUrl() == null || request.getExternalUrl().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "External URL is required for link notices");
        }
    }

    private NoticeResponse toResponse(Notice notice, Long actorUserId) {
        NoticeResponse response = new NoticeResponse();
        response.setId(notice.getId());
        response.setTitle(notice.getTitle());
        response.setDescription(notice.getDescription());
        response.setType(notice.getType());
        response.setMediaData(normalizeMediaData(notice.getMediaData(), notice.getType()));
        response.setExternalUrl(notice.getExternalUrl());
        response.setAuthorName(notice.getCreatedBy().getFullName());
        response.setAuthorRole(notice.getCreatedBy().getRole().name());
        response.setCreatedAt(notice.getCreatedAt());
        try {
            response.setLikeCount(noticeLikeRepository.countByNotice(notice));
            response.setLikedByCurrentUser(actorUserId != null
                    && noticeLikeRepository.findByNoticeIdAndUserId(notice.getId(), actorUserId).isPresent());
        } catch (RuntimeException ignored) {
            response.setLikeCount(0);
            response.setLikedByCurrentUser(false);
        }

        try {
            userService.findUser(actorUserId)
                    .ifPresent(actor -> response.setCanDelete(
                            actor.getRole() == Role.ADMIN
                                    || actor.getRole() == Role.HOD
                                    || notice.getCreatedBy().getId().equals(actorUserId)
                                    || clubAccessService.canManageMentionedContent(notice.getTitle(), actorUserId)
                    ));
        } catch (RuntimeException ignored) {
            response.setCanDelete(false);
        }
        return response;
    }

    private NoticeResponse toResponse(Object[] row, Long actorUserId) {
        NoticeResponse response = new NoticeResponse();

        Long noticeId = row[0] instanceof Number number ? number.longValue() : null;
        Long createdByUserId = row[6] instanceof Number number ? number.longValue() : null;

        response.setId(noticeId);
        response.setTitle(row[1] != null ? row[1].toString() : "Untitled Notice");
        response.setDescription(row[2] != null ? row[2].toString() : "");
        NoticeType noticeType = parseNoticeType(row[3]);
        response.setType(noticeType);
        response.setMediaData(normalizeMediaData(row[4] != null ? row[4].toString() : null, noticeType));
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

        if (noticeId != null) {
            try {
                response.setLikedByCurrentUser(actorUserId != null
                        && noticeLikeRepository.findByNoticeIdAndUserId(noticeId, actorUserId).isPresent());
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

    private NoticeType parseNoticeType(Object rawType) {
        if (rawType == null) {
            return NoticeType.TEXT;
        }
        try {
            return NoticeType.valueOf(rawType.toString().trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return NoticeType.TEXT;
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

    private String normalizeMediaData(String mediaData, NoticeType noticeType) {
        if (mediaData == null || mediaData.isBlank()) {
            return null;
        }

        String trimmed = mediaData.trim();
        if (trimmed.startsWith("data:") || trimmed.startsWith("blob:") || trimmed.startsWith("http")) {
            return trimmed;
        }

        if ((noticeType == NoticeType.PDF || noticeType == NoticeType.IMAGE || noticeType == NoticeType.VIDEO)
                && trimmed.matches("\\d+")) {
            return null;
        }

        return trimmed;
    }
}
