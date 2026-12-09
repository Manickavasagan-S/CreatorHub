package com.creatorhub.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "auth_tokens")
public class AuthToken {
    @Id
    @Column(length = 64)
    private String tokenHash;
    @Column(nullable = false)
    private String userId;
    private Instant expiresAt;
}
