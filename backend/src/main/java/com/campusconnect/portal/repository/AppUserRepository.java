package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.AppUser;
import com.campusconnect.portal.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmailIgnoreCase(String email);

    Optional<AppUser> findByCollegeIdIgnoreCase(String collegeId);

    List<AppUser> findByRole(Role role);

    List<AppUser> findByRoleAndDepartmentIgnoreCase(Role role, String department);

    @Query("""
            select user from AppUser user
            where lower(user.fullName) like lower(concat('%', :query, '%'))
               or lower(user.email) like lower(concat('%', :query, '%'))
               or lower(user.collegeId) like lower(concat('%', :query, '%'))
            order by user.fullName asc
            """)
    List<AppUser> searchUsers(String query);

    List<AppUser> findByRoleIn(List<Role> roles);
}
