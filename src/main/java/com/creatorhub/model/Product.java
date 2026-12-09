package com.creatorhub.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "products")
public class Product {
    @Id
    private String id;
    @Column(nullable = false, length = 120)
    private String title;
    @Column(nullable = false, length = 5000)
    private String description;
    @Column(nullable = false, length = 60)
    private String category;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;
    @Column(length = 500)
    private String image;
    @JsonProperty("file")
    private String fileName;
    /** Name of the uploaded file on disk. */
    @JsonIgnore
    private String fileKey;
    @Column(nullable = false)
    private String creatorId;
    @Column(nullable = false, length = 80)
    private String creator;
    @Column(nullable = false)
    private String status;
    private Instant createdAt;
    private Instant updatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_tags", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "tag", length = 400)
    private List<String> tags = new ArrayList<>();

    // Calculated from reviews and orders, not stored
    @Transient
    private Double rating;
    @Transient
    private long reviewCount;
    @Transient
    private long sales;
}
