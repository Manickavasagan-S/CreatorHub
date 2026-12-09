package com.creatorhub.repository;

import com.creatorhub.model.AuthToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;

public interface AuthTokenRepository extends JpaRepository<AuthToken, String> {
    void deleteByExpiresAtBefore(Instant time);
}
