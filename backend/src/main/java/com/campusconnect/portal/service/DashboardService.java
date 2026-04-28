package com.campusconnect.portal.service;

import com.campusconnect.portal.dto.ComplaintResponse;
import com.campusconnect.portal.dto.DashboardResponse;
import com.campusconnect.portal.dto.NoticeResponse;
import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Complaint;
import com.campusconnect.portal.model.ComplaintStatus;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.repository.AppUserRepository;
import com.campusconnect.portal.repository.ComplaintLikeRepository;
import com.campusconnect.portal.repository.ComplaintRepository;
import com.campusconnect.portal.repository.EventRepository;
import com.campusconnect.portal.repository.HelpdeskTicketRepository;
import com.campusconnect.portal.repository.NoticeRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {

    private static final int DASHBOARD_ITEM_LIMIT = 5;

    private final UserService userService;
    private final ComplaintService complaintService;
    private final NoticeService noticeService;
    private final HelpdeskService helpdeskService;
    private final AppUserRepository appUserRepository;
    private final ComplaintRepository complaintRepository;
    private final ComplaintLikeRepository complaintLikeRepository;
    private final NoticeRepository noticeRepository;
    private final EventRepository eventRepository;
    private final HelpdeskTicketRepository helpdeskTicketRepository;

    public DashboardService(UserService userService,
                            ComplaintService complaintService,
                            NoticeService noticeService,
                            HelpdeskService helpdeskService,
                            AppUserRepository appUserRepository,
                            ComplaintRepository complaintRepository,
                            ComplaintLikeRepository complaintLikeRepository,
                            NoticeRepository noticeRepository,
                            EventRepository eventRepository,
                            HelpdeskTicketRepository helpdeskTicketRepository) {
        this.userService = userService;
        this.complaintService = complaintService;
        this.noticeService = noticeService;
        this.helpdeskService = helpdeskService;
        this.appUserRepository = appUserRepository;
        this.complaintRepository = complaintRepository;
        this.complaintLikeRepository = complaintLikeRepository;
        this.noticeRepository = noticeRepository;
        this.eventRepository = eventRepository;
        this.helpdeskTicketRepository = helpdeskTicketRepository;
    }

    public DashboardResponse getDashboard(Long actorUserId) {
        AppUser actor = userService.getRequiredUser(actorUserId);
        DashboardResponse response = new DashboardResponse();

        if (actor.getRole() == Role.ADMIN) {
            populateAdminDashboard(response, actorUserId);
        } else if (actor.getRole() == Role.HOD) {
            populateHodDashboard(response, actor, actorUserId);
        } else if (actor.getRole() == Role.FACULTY) {
            populatePersonalDashboard(response, actorUserId, true);
        } else {
            populatePersonalDashboard(response, actorUserId);
        }

        return response;
    }

    private void populateAdminDashboard(DashboardResponse response, Long actorUserId) {
        List<ComplaintResponse> complaints = complaintService.getInboxForModerator(actorUserId);
        List<ComplaintResponse> escalatedComplaints = complaints.stream()
                .filter(complaint -> complaint.getStatus() == ComplaintStatus.ESCALATED)
                .toList();

        response.setTotalComplaints(complaints.size());
        response.setEscalatedComplaints(escalatedComplaints.size());
        response.setActiveUsers(appUserRepository.count());
        response.setActivityLogs(
                complaintRepository.countByDeletedFalse()
                        + noticeRepository.count()
                        + eventRepository.count()
                        + helpdeskTicketRepository.count()
        );
        response.setRecentComplaints((escalatedComplaints.isEmpty() ? complaints : escalatedComplaints).stream()
                .limit(DASHBOARD_ITEM_LIMIT)
                .toList());
    }

    private void populateHodDashboard(DashboardResponse response, AppUser actor, Long actorUserId) {
        List<Complaint> departmentComplaints = complaintRepository.findByDeletedFalseOrderByCreatedAtDesc()
                .stream()
                .filter(complaint -> complaint.getCreatedBy() != null
                        && actor.getDepartment().equalsIgnoreCase(complaint.getCreatedBy().getDepartment()))
                .toList();
        List<ComplaintResponse> visibleDepartmentComplaints = complaintService.getInboxForModerator(actorUserId);

        response.setTotalComplaints(departmentComplaints.size());
        response.setPendingComplaints(departmentComplaints.stream()
                .filter(complaint -> complaint.getStatus() == ComplaintStatus.PENDING)
                .count());
        response.setEscalatedComplaints(departmentComplaints.stream()
                .filter(complaint -> complaint.getStatus() == ComplaintStatus.ESCALATED)
                .count());
        response.setMostLikedCount(departmentComplaints.stream()
                .mapToLong(complaint -> complaintLikeRepository.countByComplaintId(complaint.getId()))
                .max()
                .orElse(0));
        response.setRecentComplaints(visibleDepartmentComplaints.stream()
                .limit(DASHBOARD_ITEM_LIMIT)
                .toList());
        response.setRecentNotices(getRecentNoticesByAuthor(actorUserId, actorUserId));
    }

    private void populatePersonalDashboard(DashboardResponse response, Long actorUserId) {
        populatePersonalDashboard(response, actorUserId, false);
    }

    private void populatePersonalDashboard(DashboardResponse response, Long actorUserId, boolean ownNoticesOnly) {
        List<ComplaintResponse> complaints = complaintService.getMyComplaints(actorUserId);

        response.setTotalComplaints(complaints.size());
        response.setPendingComplaints(complaints.stream()
                .filter(complaint -> complaint.getStatus() != ComplaintStatus.RESOLVED)
                .count());
        response.setResolvedComplaints(complaints.stream()
                .filter(complaint -> complaint.getStatus() == ComplaintStatus.RESOLVED)
                .count());
        response.setHelpdeskQueries(helpdeskService.getTickets(actorUserId).size());
        response.setRecentComplaints(complaints.stream()
                .sorted(Comparator.comparing(ComplaintResponse::getCreatedAt).reversed())
                .limit(DASHBOARD_ITEM_LIMIT)
                .toList());
        response.setRecentNotices(ownNoticesOnly
                ? getRecentNoticesByAuthor(actorUserId, actorUserId)
                : getRecentNotices(actorUserId));
    }

    private List<NoticeResponse> getRecentNotices(Long actorUserId) {
        return noticeService.getAllNotices(actorUserId).stream()
                .limit(DASHBOARD_ITEM_LIMIT)
                .toList();
    }

    private List<NoticeResponse> getRecentNoticesByAuthor(Long actorUserId, Long createdByUserId) {
        return noticeService.getNoticesByAuthor(actorUserId, createdByUserId).stream()
                .limit(DASHBOARD_ITEM_LIMIT)
                .toList();
    }
}
