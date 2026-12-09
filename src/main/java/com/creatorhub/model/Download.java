package com.creatorhub.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "downloads")
public class Download {
    @Id
    private String id;
    private String userId;
    private String productId;
    private Instant createdAt;
    @Column(unique = true, length = 64)
    private String ticketHash;
    private Instant expiresAt;
    private String fileName;
    private String fileKey;
}
