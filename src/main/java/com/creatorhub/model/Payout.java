package com.creatorhub.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "payouts")
public class Payout {
    @Id
    private String id;
    @Column(nullable = false)
    private String creatorId;
    private String creator;
    @Column(precision = 14, scale = 2)
    private BigDecimal amount;
    private String status;
    private Instant createdAt;
}
