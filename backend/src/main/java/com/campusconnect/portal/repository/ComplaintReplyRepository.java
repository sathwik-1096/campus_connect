package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.ComplaintReply;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplaintReplyRepository extends JpaRepository<ComplaintReply, Long> {

    List<ComplaintReply> findByComplaintIdOrderByCreatedAtAsc(Long complaintId);
}
