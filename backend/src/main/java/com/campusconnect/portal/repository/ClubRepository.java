package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.Club;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClubRepository extends JpaRepository<Club, Long> {

    Optional<Club> findByNameIgnoreCase(String name);
}
