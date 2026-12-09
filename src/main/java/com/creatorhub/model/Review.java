package com.creatorhub.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "reviews", uniqueConstraints = @UniqueConstraint(columnNames = {"productId", "userId"}))
public class Review {
    @Id
    private String id;
    @Column(nullable = false)
    private String productId;
    @Column(nullable = false)
    private String userId;
    private String name;
    private int rating;
    @JsonProperty("text")
    @Column(name = "body", length = 2000)
    private String text;
    private Instant createdAt;
    private Instant updatedAt;
}
