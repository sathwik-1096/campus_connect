package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.ClubPost;
import com.campusconnect.portal.model.PostType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClubPostRepository extends JpaRepository<ClubPost, Long> {

    List<ClubPost> findByClubIdAndPostTypeOrderByCreatedAtDesc(Long clubId, PostType postType);
}
