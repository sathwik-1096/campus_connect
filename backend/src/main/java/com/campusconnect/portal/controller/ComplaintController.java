package com.campusconnect.portal.controller;

import com.campusconnect.portal.dto.ComplaintCreateRequest;
import com.campusconnect.portal.dto.ComplaintLikeResponse;
import com.campusconnect.portal.dto.ComplaintReplyRequest;
import com.campusconnect.portal.dto.ComplaintReplyResponse;
import com.campusconnect.portal.dto.ComplaintResponse;
import com.campusconnect.portal.dto.ComplaintStatusUpdateRequest;
import com.campusconnect.portal.service.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    @PostMapping
    public ComplaintResponse createComplaint(@Valid @RequestBody ComplaintCreateRequest request) {
        return complaintService.createComplaint(request);
    }

    @GetMapping("/public")
    public List<ComplaintResponse> getPublicComplaints(@RequestParam(required = false) Long userId) {
        return complaintService.getPublicComplaints(userId);
    }

    @GetMapping("/mine")
    public List<ComplaintResponse> getMyComplaints(@RequestParam Long userId) {
        return complaintService.getMyComplaints(userId);
    }

    @GetMapping("/inbox")
    public List<ComplaintResponse> getModeratorInbox(@RequestParam Long actorUserId) {
        return complaintService.getInboxForModerator(actorUserId);
    }

    @PatchMapping("/{complaintId}/status")
    public ComplaintResponse updateComplaintStatus(@PathVariable Long complaintId,
                                                   @Valid @RequestBody ComplaintStatusUpdateRequest request) {
        return complaintService.updateComplaintStatus(complaintId, request.getActorUserId(), request.getStatus());
    }

    @PostMapping("/{complaintId}/escalate")
    public ComplaintResponse escalateComplaint(@PathVariable Long complaintId, @RequestParam Long actorUserId) {
        return complaintService.escalateComplaint(complaintId, actorUserId);
    }

    @PostMapping("/{complaintId}/replies")
    public ComplaintReplyResponse addReply(@PathVariable Long complaintId,
                                           @Valid @RequestBody ComplaintReplyRequest request) {
        return complaintService.addReply(complaintId, request);
    }

    @DeleteMapping("/{complaintId}/replies/{replyId}")
    public void deleteReply(@PathVariable Long complaintId,
                            @PathVariable Long replyId,
                            @RequestParam Long actorUserId) {
        complaintService.deleteReply(complaintId, replyId, actorUserId);
    }

    @PostMapping("/{complaintId}/likes")
    public ComplaintLikeResponse toggleLike(@PathVariable Long complaintId, @RequestParam Long userId) {
        return complaintService.toggleLike(complaintId, userId);
    }
}
