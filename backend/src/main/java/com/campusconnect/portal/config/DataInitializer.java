package com.campusconnect.portal.config;

import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Role;
import com.campusconnect.portal.repository.AppUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedUsers(AppUserRepository userRepository) {
        return args -> {
            if (userRepository.count() > 0) {
                return;
            }

            userRepository.save(createUser("Student One", "student1@griet.edu", "STU001", "Computer Science", Role.STUDENT));
            userRepository.save(createUser("Student Two", "student2@griet.edu", "STU002", "Computer Science", Role.STUDENT));
            userRepository.save(createUser("Faculty One", "faculty1@griet.edu", "FAC001", "Computer Science", Role.FACULTY));
            userRepository.save(createUser("HOD CSE", "hod.cse@griet.edu", "HOD001", "Computer Science", Role.HOD));
            userRepository.save(createUser("Admin User", "admin@griet.edu", "ADM001", "Administration", Role.ADMIN));
        };
    }

    private AppUser createUser(String fullName, String email, String collegeId, String department, Role role) {
        AppUser user = new AppUser();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setCollegeId(collegeId);
        user.setDepartment(department);
        user.setRole(role);
        return user;
    }
}
