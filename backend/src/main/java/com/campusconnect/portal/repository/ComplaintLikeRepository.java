package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.ComplaintLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ComplaintLikeRepository extends JpaRepository<ComplaintLike, Long> {

    long countByComplaintId(Long complaintId);

    Optional<ComplaintLike> findByComplaintIdAndUserId(Long complaintId, Long userId);

    List<ComplaintLike> findByComplaintIdIn(List<Long> complaintIds);
}
