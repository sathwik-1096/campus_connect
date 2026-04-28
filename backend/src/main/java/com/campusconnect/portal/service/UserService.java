package com.campusconnect.portal.service;

import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final AppUserRepository userRepository;

    public UserService(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public AppUser getRequiredUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public Optional<AppUser> findUser(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return userRepository.findById(userId);
    }

    public AppUser getRequiredHodForDepartment(String department) {
        List<AppUser> hods = userRepository.findByRoleAndDepartmentIgnoreCase(Role.HOD, department);
        if (hods.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No HOD found for department");
        }
        return hods.get(0);
    }

    public AppUser findUserByEmailOrCollegeId(String email, String collegeId) {
        if (email != null && !email.isBlank()) {
            return userRepository.findByEmailIgnoreCase(email)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found by email"));
        }
        if (collegeId != null && !collegeId.isBlank()) {
            return userRepository.findByCollegeIdIgnoreCase(collegeId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found by college ID"));
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide email or college ID");
    }

    public List<AppUser> getAdmins() {
        return userRepository.findByRole(Role.ADMIN);
    }

    public List<AppUser> getAllUsers() {
        return userRepository.findAll();
    }

    public List<AppUser> searchUsers(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return userRepository.searchUsers(query.trim()).stream()
                .limit(10)
                .toList();
    }
}
