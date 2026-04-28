package com.campusconnect.portal.service;

import com.campusconnect.portal.dto.ComplaintCreateRequest;
import com.campusconnect.portal.dto.ComplaintLikeResponse;
import com.campusconnect.portal.dto.ComplaintReplyRequest;
import com.campusconnect.portal.dto.ComplaintReplyResponse;
import com.campusconnect.portal.dto.ComplaintResponse;
import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Complaint;
import com.campusconnect.portal.model.ComplaintLike;
import com.campusconnect.portal.model.ComplaintReply;
import com.campusconnect.portal.model.ComplaintStatus;
import com.campusconnect.portal.model.ComplaintVisibility;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.repository.ComplaintRepository;
import com.campusconnect.portal.repository.ComplaintLikeRepository;
import com.campusconnect.portal.repository.ComplaintReplyRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintLikeRepository complaintLikeRepository;
    private final ComplaintReplyRepository complaintReplyRepository;
    private final UserService userService;
    private final EmailNotificationService emailNotificationService;

    public ComplaintService(ComplaintRepository complaintRepository,
                            ComplaintLikeRepository complaintLikeRepository,
                            ComplaintReplyRepository complaintReplyRepository,
                            UserService userService,
                            EmailNotificationService emailNotificationService) {
        this.complaintRepository = complaintRepository;
        this.complaintLikeRepository = complaintLikeRepository;
        this.complaintReplyRepository = complaintReplyRepository;
        this.userService = userService;
        this.emailNotificationService = emailNotificationService;
    }

    @Transactional
    public ComplaintResponse createComplaint(ComplaintCreateRequest request) {
        AppUser creator = userService.getRequiredUser(request.getCreatedByUserId());
        AppUser hod = userService.getRequiredHodForDepartment(creator.getDepartment());

        Complaint complaint = new Complaint();
        complaint.setCategory(request.getCategory());
        complaint.setExactLocation(request.getExactLocation());
        complaint.setDescription(request.getDescription());
        complaint.setVisibility(request.getVisibility());
        complaint.setStatus(ComplaintStatus.PENDING);
        complaint.setCreatedBy(creator);
        complaint.setDepartmentHod(hod);
        complaint.setCreatedAt(LocalDateTime.now());
        complaint.setDeleted(false);

        Complaint saved = complaintRepository.save(complaint);

        List<AppUser> recipients = new ArrayList<>();
        recipients.add(creator);
        recipients.add(hod);
        recipients.addAll(userService.getAdmins());

        String subject = "Campus Connect: New complaint submitted";
        String body = "A new " + saved.getVisibility() + " complaint has been submitted.\n"
                + "Category: " + saved.getCategory() + "\n"
                + "Location: " + saved.getExactLocation() + "\n"
                + "Status: " + saved.getStatus();
        emailNotificationService.send(subject, body, recipients);

        return toResponse(saved, creator.getId(), true);
    }

    public List<ComplaintResponse> getPublicComplaints(Long viewerUserId) {
        return sortByLikesThenDate(complaintRepository.findByDeletedFalseAndVisibilityOrderByCreatedAtDesc(ComplaintVisibility.PUBLIC))
                .stream()
                .map(complaint -> toResponse(complaint, viewerUserId, false))
                .toList();
    }

    public List<ComplaintResponse> getMyComplaints(Long userId) {
        return sortByLikesThenDate(complaintRepository.findByDeletedFalseAndCreatedByIdOrderByCreatedAtDesc(userId))
                .stream()
                .map(complaint -> toResponse(complaint, userId, true))
                .toList();
    }

    public List<ComplaintResponse> getInboxForModerator(Long actorUserId) {
        AppUser actor = userService.getRequiredUser(actorUserId);
        if (actor.getRole() == Role.ADMIN) {
            return sortForAdminInbox(complaintRepository.findByDeletedFalseOrderByCreatedAtDesc())
                    .stream()
                    .map(complaint -> toResponse(complaint, actorUserId, true))
                    .toList();
        }
        if (actor.getRole() == Role.HOD) {
            return sortByLikesThenDate(complaintRepository.findByDeletedFalseAndDepartmentHodIdOrderByCreatedAtDesc(actorUserId))
                    .stream()
                    .map(complaint -> toResponse(complaint, actorUserId, true))
                    .toList();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only HOD or admin can access complaint inbox");
    }

    @Transactional
    public ComplaintResponse updateComplaintStatus(Long complaintId, Long actorUserId, ComplaintStatus status) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
        AppUser actor = userService.getRequiredUser(actorUserId);

        boolean isAdmin = actor.getRole() == Role.ADMIN;
        boolean isAssignedHod = actor.getRole() == Role.HOD
                && complaint.getDepartmentHod() != null
                && complaint.getDepartmentHod().getId().equals(actor.getId());

        if (!isAdmin && !isAssignedHod) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admin or assigned HOD can update complaint");
        }

        complaint.setStatus(status);
        complaint.setResolvedAt(status == ComplaintStatus.RESOLVED ? LocalDateTime.now() : null);
        Complaint saved = complaintRepository.save(complaint);

        List<AppUser> recipients = new ArrayList<>();
        recipients.add(saved.getCreatedBy());
        recipients.add(saved.getDepartmentHod());
        recipients.addAll(userService.getAdmins());

        String subject = "Campus Connect: Complaint status updated";
        String body = "Complaint #" + saved.getId() + " status has been updated to " + saved.getStatus() + ".";
        emailNotificationService.send(subject, body, recipients);

        return toResponse(saved, actorUserId, true);
    }

    @Transactional
    public ComplaintResponse escalateComplaint(Long complaintId, Long actorUserId) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
        AppUser actor = userService.getRequiredUser(actorUserId);

        boolean isAdmin = actor.getRole() == Role.ADMIN;
        boolean isAssignedHod = actor.getRole() == Role.HOD
                && complaint.getDepartmentHod() != null
                && complaint.getDepartmentHod().getId().equals(actor.getId());

        if (!isAdmin && !isAssignedHod) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admin or assigned HOD can escalate complaint");
        }

        return escalateComplaintInternal(complaint, actorUserId, false);
    }

    @Transactional
    public ComplaintReplyResponse addReply(Long complaintId, ComplaintReplyRequest request) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
        AppUser actor = userService.getRequiredUser(request.getActorUserId());

        boolean isAdmin = actor.getRole() == Role.ADMIN;
        boolean isAssignedHod = actor.getRole() == Role.HOD
                && complaint.getDepartmentHod() != null
                && complaint.getDepartmentHod().getId().equals(actor.getId());

        if (!isAdmin && !isAssignedHod) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admin or assigned HOD can reply");
        }

        ComplaintReply reply = new ComplaintReply();
        reply.setComplaint(complaint);
        reply.setCreatedBy(actor);
        reply.setMessage(request.getMessage().trim());
        reply.setCreatedAt(LocalDateTime.now());

        ComplaintReply savedReply = complaintReplyRepository.save(reply);

        List<AppUser> recipients = new ArrayList<>();
        recipients.add(complaint.getCreatedBy());
        recipients.add(complaint.getDepartmentHod());
        recipients.addAll(userService.getAdmins());

        emailNotificationService.send(
                "Campus Connect: New complaint reply",
                actor.getRole() + " replied to complaint #" + complaint.getId() + ".",
                recipients
        );

        return toReplyResponse(savedReply, actor.getId());
    }

    @Transactional
    public void deleteReply(Long complaintId, Long replyId, Long actorUserId) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
        ComplaintReply reply = complaintReplyRepository.findById(replyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reply not found"));

        if (!reply.getComplaint().getId().equals(complaint.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reply does not belong to this complaint");
        }

        if (!canDeleteReply(reply, actorUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete this reply");
        }

        complaintReplyRepository.delete(reply);
    }

    @Transactional
    @Scheduled(fixedRate = 60 * 60 * 1000)
    public void archiveResolvedComplaints() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(3);
        List<Complaint> expired = complaintRepository.findByDeletedFalseAndStatusAndResolvedAtBefore(
                ComplaintStatus.RESOLVED, cutoff);

        for (Complaint complaint : expired) {
            complaint.setDeleted(true);
            complaintRepository.save(complaint);
        }
    }

    @Transactional
    @Scheduled(fixedRate = 60 * 60 * 1000)
    public void autoEscalateStaleComplaints() {
        LocalDateTime cutoff = LocalDateTime.now().minusWeeks(1);
        List<Complaint> staleComplaints = complaintRepository.findByDeletedFalseAndStatusNotAndCreatedAtBefore(
                ComplaintStatus.RESOLVED, cutoff
        );

        for (Complaint complaint : staleComplaints) {
            if (complaint.getStatus() != ComplaintStatus.ESCALATED) {
                escalateComplaintInternal(complaint, null, true);
            }
        }
    }

    @Transactional
    public ComplaintLikeResponse toggleLike(Long complaintId, Long userId) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
        AppUser user = userService.getRequiredUser(userId);

        complaintLikeRepository.findByComplaintIdAndUserId(complaintId, userId)
                .ifPresentOrElse(
                        complaintLikeRepository::delete,
                        () -> {
                            ComplaintLike like = new ComplaintLike();
                            like.setComplaint(complaint);
                            like.setUser(user);
                            complaintLikeRepository.save(like);
                        }
                );

        return toLikeResponse(complaintId, userId);
    }

    private ComplaintResponse toResponse(Complaint complaint, Long viewerUserId, boolean includeIdentity) {
        ComplaintResponse response = new ComplaintResponse();
        response.setId(complaint.getId());
        response.setCategory(complaint.getCategory());
        response.setExactLocation(complaint.getExactLocation());
        response.setDescription(complaint.getDescription());
        response.setVisibility(complaint.getVisibility());
        response.setStatus(complaint.getStatus());
        response.setCreatedAt(complaint.getCreatedAt());
        response.setResolvedAt(complaint.getResolvedAt());
        response.setDepartment(complaint.getCreatedBy().getDepartment());
        response.setReplies(
                complaintReplyRepository.findByComplaintIdOrderByCreatedAtAsc(complaint.getId())
                        .stream()
                        .map(reply -> toReplyResponse(reply, viewerUserId))
                        .toList()
        );
        response.setLikesCount(complaintLikeRepository.countByComplaintId(complaint.getId()));
        response.setLikedByCurrentUser(
                viewerUserId != null
                        && complaintLikeRepository.findByComplaintIdAndUserId(complaint.getId(), viewerUserId).isPresent()
        );
        if (includeIdentity) {
            response.setComplainantName(complaint.getCreatedBy().getFullName());
            response.setComplainantEmail(complaint.getCreatedBy().getEmail());
        }
        return response;
    }

    private ComplaintReplyResponse toReplyResponse(ComplaintReply reply, Long actorUserId) {
        ComplaintReplyResponse response = new ComplaintReplyResponse();
        response.setId(reply.getId());
        response.setComplaintId(reply.getComplaint().getId());
        response.setMessage(reply.getMessage());
        response.setAuthorName(reply.getCreatedBy().getFullName());
        response.setAuthorRole(reply.getCreatedBy().getRole().name());
        response.setCreatedAt(reply.getCreatedAt());
        response.setCanDelete(canDeleteReply(reply, actorUserId));
        return response;
    }

    private boolean canDeleteReply(ComplaintReply reply, Long actorUserId) {
        if (actorUserId == null) {
            return false;
        }

        AppUser actor = userService.getRequiredUser(actorUserId);
        if (reply.getCreatedBy() != null && reply.getCreatedBy().getId().equals(actorUserId)) {
            return true;
        }
        if (actor.getRole() == Role.ADMIN) {
            return true;
        }
        return actor.getRole() == Role.HOD
                && reply.getComplaint().getDepartmentHod() != null
                && reply.getComplaint().getDepartmentHod().getId().equals(actorUserId);
    }

    private ComplaintLikeResponse toLikeResponse(Long complaintId, Long userId) {
        ComplaintLikeResponse response = new ComplaintLikeResponse();
        response.setComplaintId(complaintId);
        response.setLikesCount(complaintLikeRepository.countByComplaintId(complaintId));
        response.setLikedByCurrentUser(complaintLikeRepository.findByComplaintIdAndUserId(complaintId, userId).isPresent());
        return response;
    }

    private ComplaintResponse escalateComplaintInternal(Complaint complaint, Long actorUserId, boolean automatic) {
        if (complaint.getStatus() == ComplaintStatus.RESOLVED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resolved complaints cannot be escalated");
        }

        complaint.setStatus(ComplaintStatus.ESCALATED);
        complaint.setDepartmentHod(null);
        Complaint saved = complaintRepository.save(complaint);

        List<AppUser> recipients = new ArrayList<>();
        recipients.add(saved.getCreatedBy());
        recipients.addAll(userService.getAdmins());

        String reason = automatic ? "automatically after one week without resolution" : "by the HOD";
        emailNotificationService.send(
                "Campus Connect: Complaint escalated to admin",
                "Complaint #" + saved.getId() + " was escalated to admin " + reason + ".",
                recipients
        );

        return toResponse(saved, actorUserId, true);
    }

    private List<Complaint> sortByLikesThenDate(List<Complaint> complaints) {
        return complaints.stream()
                .sorted((first, second) -> {
                    int visibilityComparison = Boolean.compare(
                            first.getVisibility() == ComplaintVisibility.PRIVATE,
                            second.getVisibility() == ComplaintVisibility.PRIVATE
                    );
                    if (visibilityComparison != 0) {
                        return -visibilityComparison;
                    }

                    int likeComparison = Long.compare(
                            complaintLikeRepository.countByComplaintId(second.getId()),
                            complaintLikeRepository.countByComplaintId(first.getId())
                    );
                    if (likeComparison != 0) {
                        return likeComparison;
                    }
                    return second.getCreatedAt().compareTo(first.getCreatedAt());
                })
                .toList();
    }

    private List<Complaint> sortForAdminInbox(List<Complaint> complaints) {
        return complaints.stream()
                .sorted((first, second) -> {
                    int escalatedComparison = Boolean.compare(
                            first.getStatus() == ComplaintStatus.ESCALATED,
                            second.getStatus() == ComplaintStatus.ESCALATED
                    );
                    if (escalatedComparison != 0) {
                        return -escalatedComparison;
                    }

                    int visibilityRankComparison = Integer.compare(
                            visibilityRank(first.getVisibility()),
                            visibilityRank(second.getVisibility())
                    );
                    if (visibilityRankComparison != 0) {
                        return visibilityRankComparison;
                    }

                    int likeComparison = Long.compare(
                            complaintLikeRepository.countByComplaintId(second.getId()),
                            complaintLikeRepository.countByComplaintId(first.getId())
                    );
                    if (likeComparison != 0) {
                        return likeComparison;
                    }

                    return second.getCreatedAt().compareTo(first.getCreatedAt());
                })
                .toList();
    }

    private int visibilityRank(ComplaintVisibility visibility) {
        if (visibility == ComplaintVisibility.PRIVATE) {
            return 0;
        }
        return 1;
    }
}
