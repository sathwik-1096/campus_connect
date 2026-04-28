package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.Event;
import com.campusconnect.portal.model.EventLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EventLikeRepository extends JpaRepository<EventLike, Long> {

    long countByEvent(Event event);

    Optional<EventLike> findByEventIdAndUserId(Long eventId, Long userId);
}
