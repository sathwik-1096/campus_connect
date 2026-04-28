package com.campusconnect.portal.controller;

import com.campusconnect.portal.dto.ClubCreateRequest;
import com.campusconnect.portal.dto.ClubMemberResponse;
import com.campusconnect.portal.dto.ClubMemberRequest;
import com.campusconnect.portal.dto.ClubPostRequest;
import com.campusconnect.portal.dto.ClubPostResponse;
import com.campusconnect.portal.dto.ClubResponse;
import com.campusconnect.portal.dto.ClubUpdateRequest;
import com.campusconnect.portal.dto.UserSearchResponse;
import com.campusconnect.portal.model.PostType;
import com.campusconnect.portal.service.ClubService;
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
@RequestMapping("/api/clubs")
public class ClubController {

    private final ClubService clubService;

    public ClubController(ClubService clubService) {
        this.clubService = clubService;
    }

    @GetMapping
    public List<ClubResponse> getClubs(@RequestParam Long actorUserId) {
        return clubService.getClubs(actorUserId);
    }

    @GetMapping("/{clubId}")
    public ClubResponse getClub(@PathVariable Long clubId, @RequestParam Long actorUserId) {
        return clubService.getClub(clubId, actorUserId);
    }

    @GetMapping("/member-candidates")
    public List<UserSearchResponse> searchEligibleMembers(@RequestParam Long actorUserId,
                                                          @RequestParam String q,
                                                          @RequestParam(required = false) Long clubId) {
        return clubService.searchEligibleMembers(actorUserId, clubId, q);
    }

    @PostMapping
    public ClubResponse createClub(@Valid @RequestBody ClubCreateRequest request) {
        return clubService.createClub(request);
    }

    @PutMapping("/{clubId}")
    public ClubResponse updateClub(@PathVariable Long clubId, @Valid @RequestBody ClubUpdateRequest request) {
        return clubService.updateClub(clubId, request);
    }

    @PostMapping("/{clubId}/members/core")
    public ClubMemberResponse addCoreMember(@PathVariable Long clubId, @Valid @RequestBody ClubMemberRequest request) {
        return clubService.addCoreMember(clubId, request);
    }

    @DeleteMapping("/{clubId}/members/core/{memberUserId}")
    public void removeCoreMember(@PathVariable Long clubId,
                                 @PathVariable Long memberUserId,
                                 @RequestParam Long actorUserId) {
        clubService.removeCoreMember(clubId, memberUserId, actorUserId);
    }

    @PostMapping("/{clubId}/posts")
    public ClubPostResponse createPost(@PathVariable Long clubId, @Valid @RequestBody ClubPostRequest request) {
        return clubService.createClubPost(clubId, request);
    }

    @DeleteMapping("/{clubId}/posts/{postId}")
    public void deletePost(@PathVariable Long clubId,
                           @PathVariable Long postId,
                           @RequestParam PostType type,
                           @RequestParam Long actorUserId) {
        clubService.deleteClubPost(clubId, postId, type, actorUserId);
    }

    @GetMapping("/{clubId}/posts")
    public List<ClubPostResponse> getPosts(@PathVariable Long clubId,
                                           @RequestParam PostType type,
                                           @RequestParam(required = false) Long actorUserId) {
        return clubService.getPosts(clubId, type, actorUserId);
    }
}
