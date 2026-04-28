package com.campusconnect.portal.repository;

import com.campusconnect.portal.model.HelpdeskTicket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HelpdeskTicketRepository extends JpaRepository<HelpdeskTicket, Long> {

    List<HelpdeskTicket> findAllByCreatedByIdOrderByCreatedAtDesc(Long createdById);

    List<HelpdeskTicket> findAllByOrderByCreatedAtDesc();
}
