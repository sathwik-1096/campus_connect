package com.campusconnect.portal.service;

import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Club;
import com.campusconnect.portal.model.ClubMembership;
import com.campusconnect.portal.model.ClubRole;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.repository.ClubMembershipRepository;
import com.campusconnect.portal.repository.ClubRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class ClubAccessService {

    private final ClubRepository clubRepository;
    private final ClubMembershipRepository membershipRepository;
    private final UserService userService;

    public ClubAccessService(ClubRepository clubRepository,
                             ClubMembershipRepository membershipRepository,
                             UserService userService) {
        this.clubRepository = clubRepository;
        this.membershipRepository = membershipRepository;
        this.userService = userService;
    }

    public Club getRequiredClub(Long clubId) {
        return clubRepository.findById(clubId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club not found"));
    }

    public Optional<ClubMembership> findMembership(Long clubId, Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return membershipRepository.findByClubIdAndUserIdAndActiveTrue(clubId, userId);
    }

    public ClubMembership getRequiredMembership(Long clubId, Long userId) {
        return findMembership(clubId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "User has no active access for this club"));
    }

    public boolean canManageClub(Long clubId, Long actorUserId) {
        return findMembership(clubId, actorUserId)
                .map(membership -> membership.getRole() == ClubRole.PRESIDENT || membership.getRole() == ClubRole.CORE_MEMBER)
                .orElse(false);
    }

    public boolean canEditClubProfile(Long clubId, Long actorUserId) {
        return findMembership(clubId, actorUserId)
                .map(membership -> membership.getRole() == ClubRole.PRESIDENT)
                .orElse(false);
    }

    public Optional<Club> findClubByMentionedTitle(String title) {
        String normalizedTitle = title == null ? "" : title.trim();
        if (!normalizedTitle.startsWith("@")) {
            return Optional.empty();
        }

        int firstSpace = normalizedTitle.indexOf(' ');
        String mention = firstSpace >= 0 ? normalizedTitle.substring(1, firstSpace) : normalizedTitle.substring(1);
        if (mention.isBlank()) {
            return Optional.empty();
        }

        return clubRepository.findByNameIgnoreCase(mention.replace("-", " "));
    }

    public boolean canManageMentionedContent(String title, Long actorUserId) {
        return findClubByMentionedTitle(title)
                .map(club -> canManageClub(club.getId(), actorUserId))
                .orElse(false);
    }

    public String applyClubMention(Club club, String title) {
        String trimmedTitle = title == null ? "" : title.trim();
        String mention = "@" + club.getName().trim().replaceAll("\\s+", "-");
        if (trimmedTitle.toLowerCase().startsWith(mention.toLowerCase())) {
            return trimmedTitle;
        }
        return mention + " " + trimmedTitle;
    }

    public List<AppUser> getEligibleClubUsers(String query) {
        return userService.searchUsers(query).stream()
                .filter(user -> user.getRole() == Role.STUDENT || user.getRole() == Role.FACULTY)
                .toList();
    }
}
