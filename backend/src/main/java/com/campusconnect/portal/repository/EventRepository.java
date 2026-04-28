package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findAllByOrderByCreatedAtDesc();

    List<Event> findByTitleStartingWithIgnoreCaseOrderByCreatedAtDesc(String titlePrefix);

    @Query(value = """
            SELECT id, title, description, type, media_data, external_url, created_by_user_id, created_at
            FROM events
            ORDER BY created_at DESC
            """, nativeQuery = true)
    List<Object[]> findAllEventRows();
}
