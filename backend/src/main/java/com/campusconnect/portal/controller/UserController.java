package com.campusconnect.portal.controller;

import com.campusconnect.portal.dto.UserSearchResponse;
import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/search")
    public List<UserSearchResponse> searchUsers(@RequestParam Long actorUserId,
                                                @RequestParam String q) {
        AppUser actor = userService.getRequiredUser(actorUserId);
        if (actor.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admin can search users");
        }

        return userService.searchUsers(q).stream()
                .map(this::toResponse)
                .toList();
    }

    private UserSearchResponse toResponse(AppUser user) {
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
