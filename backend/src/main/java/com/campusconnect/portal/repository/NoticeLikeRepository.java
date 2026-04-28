package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.Notice;
import com.campusconnect.portal.model.NoticeLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NoticeLikeRepository extends JpaRepository<NoticeLike, Long> {

    long countByNotice(Notice notice);

    Optional<NoticeLike> findByNoticeIdAndUserId(Long noticeId, Long userId);
}
