package com.campusconnect.portal.service;

import com.campusconnect.portal.dto.ClubCreateRequest;
import com.campusconnect.portal.dto.ClubMemberResponse;
import com.campusconnect.portal.dto.ClubMemberRequest;
import com.campusconnect.portal.dto.ClubPostRequest;
import com.campusconnect.portal.dto.ClubPostResponse;
import com.campusconnect.portal.dto.ClubResponse;
import com.campusconnect.portal.dto.ClubUpdateRequest;
import com.campusconnect.portal.dto.UserSearchResponse;
import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Club;
import com.campusconnect.portal.model.ClubMembership;
import com.campusconnect.portal.model.ClubRole;
import com.campusconnect.portal.model.Event;
import com.campusconnect.portal.model.Notice;
import com.campusconnect.portal.model.PostType;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.repository.ClubMembershipRepository;
import com.campusconnect.portal.repository.ClubRepository;
import com.campusconnect.portal.repository.EventRepository;
import com.campusconnect.portal.repository.NoticeRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ClubService {

    private static final int MAX_CORE_MEMBERS = 5;

    private final ClubRepository clubRepository;
    private final ClubMembershipRepository membershipRepository;
    private final NoticeRepository noticeRepository;
    private final EventRepository eventRepository;
    private final UserService userService;
    private final ClubAccessService clubAccessService;
    private final EmailNotificationService emailNotificationService;

    public ClubService(ClubRepository clubRepository,
                       ClubMembershipRepository membershipRepository,
                       NoticeRepository noticeRepository,
                       EventRepository eventRepository,
                       UserService userService,
                       ClubAccessService clubAccessService,
                       EmailNotificationService emailNotificationService) {
        this.clubRepository = clubRepository;
        this.membershipRepository = membershipRepository;
        this.noticeRepository = noticeRepository;
        this.eventRepository = eventRepository;
        this.userService = userService;
        this.clubAccessService = clubAccessService;
        this.emailNotificationService = emailNotificationService;
    }

    public List<ClubResponse> getClubs(Long actorUserId) {
        return clubRepository.findAll().stream()
                .map(club -> toClubResponse(club, actorUserId))
                .toList();
    }

    public ClubResponse getClub(Long clubId, Long actorUserId) {
        return toClubResponse(clubAccessService.getRequiredClub(clubId), actorUserId);
    }

    public List<UserSearchResponse> searchEligibleMembers(Long actorUserId, Long clubId, String query) {
        AppUser actor = userService.getRequiredUser(actorUserId);
        boolean isCreator = actor.getRole() == Role.ADMIN || actor.getRole() == Role.HOD;
        boolean isPresident = clubId != null && clubAccessService.findMembership(clubId, actorUserId)
                .map(membership -> membership.getRole() == ClubRole.PRESIDENT)
                .orElse(false);

        if (!isCreator && !isPresident) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot search club candidates");
        }

        return clubAccessService.getEligibleClubUsers(query).stream()
                .map(this::toUserSearchResponse)
                .toList();
    }

    @Transactional
    public ClubResponse createClub(ClubCreateRequest request) {
        Long actorId = request.getActorUserId() != null ? request.getActorUserId() : request.getHodUserId();
        AppUser actor = userService.getRequiredUser(actorId);
        if (actor.getRole() != Role.HOD && actor.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only HOD or admin can create clubs");
        }

        AppUser president = resolveClubUser(request.getPresidentUserId(), request.getPresidentEmail(), request.getPresidentCollegeId());
        validateClubUserRole(president, "President");

        clubRepository.findByNameIgnoreCase(request.getName().trim())
                .ifPresent(club -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Club name already exists");
                });

        Club club = new Club();
        club.setName(request.getName().trim());
        club.setDescription(request.getDescription().trim());
        club.setDepartment(resolveDepartment(request.getDepartment(), actor, president));
        club.setCreatedAt(LocalDateTime.now());
        Club savedClub = clubRepository.save(club);

        ClubMembership presidentMembership = new ClubMembership();
        presidentMembership.setClub(savedClub);
        presidentMembership.setUser(president);
        presidentMembership.setRole(ClubRole.PRESIDENT);
        presidentMembership.setActive(true);
        presidentMembership.setAssignedAt(LocalDateTime.now());
        membershipRepository.save(presidentMembership);

        emailNotificationService.send(
                "Campus Connect: Club president assigned",
                "You have been assigned as president of club " + savedClub.getName() + ".",
                List.of(president));

        return toClubResponse(savedClub, actorId);
    }

    @Transactional
    public ClubResponse updateClub(Long clubId, ClubUpdateRequest request) {
        Club club = clubAccessService.getRequiredClub(clubId);
        if (!clubAccessService.canEditClubProfile(clubId, request.getActorUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot edit this club");
        }

        Optional<Club> existingClub = clubRepository.findByNameIgnoreCase(request.getName().trim());
        if (existingClub.isPresent() && !existingClub.get().getId().equals(clubId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Another club already uses this name");
        }

        String oldMention = "@" + club.getName().trim().replaceAll("\\s+", "-");
        String newMention = "@" + request.getName().trim().replaceAll("\\s+", "-");
        if (!oldMention.equalsIgnoreCase(newMention)) {
            noticeRepository.findByTitleStartingWithIgnoreCaseOrderByCreatedAtDesc(oldMention)
                    .forEach(notice -> notice.setTitle(notice.getTitle().replaceFirst("(?i)^" + java.util.regex.Pattern.quote(oldMention), newMention)));
            eventRepository.findByTitleStartingWithIgnoreCaseOrderByCreatedAtDesc(oldMention)
                    .forEach(event -> event.setTitle(event.getTitle().replaceFirst("(?i)^" + java.util.regex.Pattern.quote(oldMention), newMention)));
        }

        club.setName(request.getName().trim());
        club.setDescription(request.getDescription().trim());
        club.setDepartment(request.getDepartment().trim());
        return toClubResponse(clubRepository.save(club), request.getActorUserId());
    }

    @Transactional
    public ClubMemberResponse addCoreMember(Long clubId, ClubMemberRequest request) {
        ClubMembership actorMembership = clubAccessService.getRequiredMembership(clubId, request.getActorUserId());
        if (actorMembership.getRole() != ClubRole.PRESIDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only club president can add core members");
        }

        long coreCount = membershipRepository.countByClubIdAndRoleAndActiveTrue(clubId, ClubRole.CORE_MEMBER);
        if (coreCount >= MAX_CORE_MEMBERS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A club can have only 5 active core members");
        }

        AppUser member = resolveClubUser(request.getMemberUserId(), request.getMemberEmail(), request.getMemberCollegeId());
        validateClubUserRole(member, "Core member");

        membershipRepository.findByClubIdAndUserIdAndActiveTrue(clubId, member.getId())
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User is already an active club member");
                });

        ClubMembership membership = new ClubMembership();
        membership.setClub(actorMembership.getClub());
        membership.setUser(member);
        membership.setRole(ClubRole.CORE_MEMBER);
        membership.setActive(true);
        membership.setAssignedAt(LocalDateTime.now());
        ClubMembership saved = membershipRepository.save(membership);

        emailNotificationService.send(
                "Campus Connect: Added as club core member",
                "You have been added as a core member in club " + actorMembership.getClub().getName() + ".",
                List.of(member));

        return toMemberResponse(saved);
    }

    @Transactional
    public void removeCoreMember(Long clubId, Long memberUserId, Long actorUserId) {
        ClubMembership actorMembership = clubAccessService.getRequiredMembership(clubId, actorUserId);
        if (actorMembership.getRole() != ClubRole.PRESIDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only club president can remove core members");
        }

        ClubMembership membership = membershipRepository.findByClubIdAndUserIdAndActiveTrue(clubId, memberUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club member not found"));

        if (membership.getRole() != ClubRole.CORE_MEMBER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only core members can be removed here");
        }

        membership.setActive(false);
        membershipRepository.save(membership);
    }

    @Transactional
    public ClubPostResponse createClubPost(Long clubId, ClubPostRequest request) {
        Club club = clubAccessService.getRequiredClub(clubId);
        ClubMembership membership = clubAccessService.getRequiredMembership(clubId, request.getActorUserId());
        if (membership.getRole() != ClubRole.PRESIDENT && membership.getRole() != ClubRole.CORE_MEMBER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only president or core members can post");
        }

        String mentionedTitle = clubAccessService.applyClubMention(club, request.getTitle());
        AppUser actor = membership.getUser();

        if (request.getPostType() == PostType.NOTICE) {
            Notice notice = new Notice();
            notice.setTitle(mentionedTitle);
            notice.setDescription(request.getDescription().trim());
            notice.setType(request.getNoticeType());
            notice.setMediaData(request.getAttachmentUrl());
            notice.setExternalUrl(request.getExternalUrl());
            notice.setCreatedBy(actor);
            notice.setCreatedAt(LocalDateTime.now());
            Notice saved = noticeRepository.save(notice);
            return toNoticePostResponse(saved, request.getActorUserId(), clubId);
        }

        Event event = new Event();
        event.setTitle(mentionedTitle);
        event.setDescription(request.getDescription().trim());
        event.setType(request.getEventType());
        event.setMediaData(request.getAttachmentUrl());
        event.setExternalUrl(request.getExternalUrl());
        event.setCreatedBy(actor);
        event.setCreatedAt(LocalDateTime.now());
        Event saved = eventRepository.save(event);
        return toEventPostResponse(saved, request.getActorUserId(), clubId);
    }

    @Transactional
    public void deleteClubPost(Long clubId, Long postId, PostType type, Long actorUserId) {
        if (!clubAccessService.canManageClub(clubId, actorUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only club president or core members can delete club posts");
        }

        if (type == PostType.NOTICE) {
            Notice notice = noticeRepository.findById(postId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club notice not found"));
            noticeRepository.delete(notice);
            return;
        }

        Event event = eventRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club event not found"));
        eventRepository.delete(event);
    }

    public List<ClubPostResponse> getPosts(Long clubId, PostType postType, Long actorUserId) {
        Club club = clubAccessService.getRequiredClub(clubId);
        String titlePrefix = "@" + club.getName().trim().replaceAll("\\s+", "-");
        if (postType == PostType.NOTICE) {
            return noticeRepository.findByTitleStartingWithIgnoreCaseOrderByCreatedAtDesc(titlePrefix)
                    .stream()
                    .map(notice -> toNoticePostResponse(notice, actorUserId, clubId))
                    .toList();
        }

        return eventRepository.findByTitleStartingWithIgnoreCaseOrderByCreatedAtDesc(titlePrefix)
                .stream()
                .map(event -> toEventPostResponse(event, actorUserId, clubId))
                .toList();
    }

    private ClubResponse toClubResponse(Club club, Long actorUserId) {
        ClubResponse response = new ClubResponse();
        response.setId(club.getId());
        response.setName(club.getName());
        response.setDescription(club.getDescription());
        response.setDepartment(club.getDepartment());
        response.setCreatedAt(club.getCreatedAt());

        membershipRepository.findByClubIdAndRoleAndActiveTrue(club.getId(), ClubRole.PRESIDENT)
                .ifPresent(presidentMembership -> {
                    response.setPresidentName(presidentMembership.getUser().getFullName());
                    response.setPresidentEmail(presidentMembership.getUser().getEmail());
                    response.setPresidentUserId(presidentMembership.getUser().getId());
                });

        List<ClubMembership> activeMembers = membershipRepository.findByClubIdAndActiveTrue(club.getId());
        response.setMemberCount(activeMembers.size());
        response.setCoreMembers(activeMembers.stream()
                .filter(member -> member.getRole() == ClubRole.CORE_MEMBER)
                .map(this::toMemberResponse)
                .toList());

        String titlePrefix = "@" + club.getName().trim().replaceAll("\\s+", "-");
        response.setNoticeCount(noticeRepository.findByTitleStartingWithIgnoreCaseOrderByCreatedAtDesc(titlePrefix).size());
        response.setEventCount(eventRepository.findByTitleStartingWithIgnoreCaseOrderByCreatedAtDesc(titlePrefix).size());

        clubAccessService.findMembership(club.getId(), actorUserId)
                .ifPresent(membership -> response.setCurrentUserRole(membership.getRole().name()));
        response.setCanManageClub(clubAccessService.canManageClub(club.getId(), actorUserId));
        response.setCanPost(clubAccessService.findMembership(club.getId(), actorUserId)
                .map(membership -> membership.getRole() == ClubRole.PRESIDENT || membership.getRole() == ClubRole.CORE_MEMBER)
                .orElse(false));
        return response;
    }

    private ClubMemberResponse toMemberResponse(ClubMembership membership) {
        ClubMemberResponse response = new ClubMemberResponse();
        response.setUserId(membership.getUser().getId());
        response.setFullName(membership.getUser().getFullName());
        response.setEmail(membership.getUser().getEmail());
        response.setRole(membership.getRole());
        response.setAssignedAt(membership.getAssignedAt());
        return response;
    }

    private ClubPostResponse toNoticePostResponse(Notice notice, Long actorUserId, Long clubId) {
        ClubPostResponse response = new ClubPostResponse();
        response.setId(notice.getId());
        response.setClubId(clubId);
        response.setClubName(clubAccessService.getRequiredClub(clubId).getName());
        response.setPostType(PostType.NOTICE);
        response.setTitle(notice.getTitle());
        response.setDescription(notice.getDescription());
        response.setAttachmentUrl(notice.getMediaData());
        response.setExternalUrl(notice.getExternalUrl());
        response.setCreatedByName(notice.getCreatedBy().getFullName());
        response.setCreatedAt(notice.getCreatedAt());
        response.setCanDelete(clubAccessService.canManageClub(clubId, actorUserId));
        return response;
    }

    private ClubPostResponse toEventPostResponse(Event event, Long actorUserId, Long clubId) {
        ClubPostResponse response = new ClubPostResponse();
        response.setId(event.getId());
        response.setClubId(clubId);
        response.setClubName(clubAccessService.getRequiredClub(clubId).getName());
        response.setPostType(PostType.EVENT);
        response.setTitle(event.getTitle());
        response.setDescription(event.getDescription());
        response.setAttachmentUrl(event.getMediaData());
        response.setExternalUrl(event.getExternalUrl());
        response.setCreatedByName(event.getCreatedBy().getFullName());
        response.setCreatedAt(event.getCreatedAt());
        response.setCanDelete(clubAccessService.canManageClub(clubId, actorUserId));
        return response;
    }

    private AppUser resolveClubUser(Long userId, String email, String collegeId) {
        if (userId != null) {
            return userService.getRequiredUser(userId);
        }
        return userService.findUserByEmailOrCollegeId(email, collegeId);
    }

    private void validateClubUserRole(AppUser user, String label) {
        if (user.getRole() != Role.STUDENT && user.getRole() != Role.FACULTY) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " must be a faculty or student account");
        }
    }

    private String resolveDepartment(String requestedDepartment, AppUser actor, AppUser president) {
        if (requestedDepartment != null && !requestedDepartment.trim().isEmpty()) {
            return requestedDepartment.trim();
        }
        if (actor.getDepartment() != null && !actor.getDepartment().trim().isEmpty()) {
            return actor.getDepartment().trim();
        }
        if (president.getDepartment() != null && !president.getDepartment().trim().isEmpty()) {
            return president.getDepartment().trim();
        }
        return "General";
    }

    private UserSearchResponse toUserSearchResponse(AppUser user) {
        UserSearchResponse response = new UserSearchResponse();
        response.setId(user.getId());
        response.setFullName(user.getFullName());
        response.setEmail(user.getEmail());
        response.setCollegeId(user.getCollegeId());
        response.setDepartment(user.getDepartment());
        response.setRole(user.getRole().name());
        return response;
    }
}
