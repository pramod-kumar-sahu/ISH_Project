package com.ish.cases.repository;

import com.ish.cases.entity.SupportTicket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    Optional<SupportTicket> findByTicketUuid(String ticketUuid);

    List<SupportTicket> findByCitizenUsernameOrderByCreatedAtDesc(String citizenUsername);

    List<SupportTicket> findAllByOrderByCreatedAtDesc();
}
