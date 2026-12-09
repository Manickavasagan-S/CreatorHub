package com.creatorhub.repository;

import com.creatorhub.model.Download;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DownloadRepository extends JpaRepository<Download, String> {
    Optional<Download> findByTicketHash(String ticketHash);
}
