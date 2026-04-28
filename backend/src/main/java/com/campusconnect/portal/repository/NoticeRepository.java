package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.Notice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    List<Notice> findAllByOrderByCreatedAtDesc();

    List<Notice> findAllByCreatedByIdOrderByCreatedAtDesc(Long createdByUserId);

    List<Notice> findByTitleStartingWithIgnoreCaseOrderByCreatedAtDesc(String titlePrefix);

    @Query(value = """
            SELECT id, title, description, type, media_data, external_url, created_by_user_id, created_at
            FROM notices
            ORDER BY created_at DESC
            """, nativeQuery = true)
    List<Object[]> findAllNoticeRows();
}
