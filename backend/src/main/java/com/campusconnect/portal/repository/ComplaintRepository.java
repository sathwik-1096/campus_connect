package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.Complaint;
import com.campusconnect.portal.model.ComplaintStatus;
import com.campusconnect.portal.model.ComplaintVisibility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    long countByDeletedFalse();

    List<Complaint> findByDeletedFalseAndVisibilityOrderByCreatedAtDesc(ComplaintVisibility visibility);

    List<Complaint> findByDeletedFalseAndCreatedByIdOrderByCreatedAtDesc(Long createdByUserId);

    Optional<Complaint> findTopByDeletedFalseAndCreatedByIdOrderByCreatedAtDesc(Long createdByUserId);

    List<Complaint> findByDeletedFalseAndDepartmentHodIdOrderByCreatedAtDesc(Long hodId);

    List<Complaint> findByDeletedFalseOrderByCreatedAtDesc();

    List<Complaint> findByDeletedFalseAndStatusAndResolvedAtBefore(ComplaintStatus status, LocalDateTime before);

    List<Complaint> findByDeletedFalseAndStatusNotAndCreatedAtBefore(ComplaintStatus status, LocalDateTime before);
}
