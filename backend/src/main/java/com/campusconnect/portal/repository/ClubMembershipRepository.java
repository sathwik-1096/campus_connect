package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.ClubMembership;
import com.campusconnect.portal.model.ClubRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClubMembershipRepository extends JpaRepository<ClubMembership, Long> {

    Optional<ClubMembership> findByClubIdAndUserIdAndActiveTrue(Long clubId, Long userId);

    long countByClubIdAndRoleAndActiveTrue(Long clubId, ClubRole role);

    List<ClubMembership> findByClubIdAndActiveTrue(Long clubId);

    Optional<ClubMembership> findByClubIdAndRoleAndActiveTrue(Long clubId, ClubRole role);

    List<ClubMembership> findByUserIdAndActiveTrue(Long userId);
}
