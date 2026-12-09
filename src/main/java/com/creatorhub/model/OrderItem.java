package com.creatorhub.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonIgnore
    private Long id;
    private String productId;
    @Column(length = 120)
    private String title;
    private String creatorId;
    private String creator;
    @Column(length = 500)
    private String image;
    @Column(precision = 12, scale = 2)
    private BigDecimal price;
    @Column(precision = 12, scale = 2)
    private BigDecimal net;
    @Column(precision = 12, scale = 2)
    private BigDecimal commission;
    @Column(precision = 12, scale = 2)
    private BigDecimal earnings;
    @JsonProperty("file")
    private String fileName;
    @JsonIgnore
    private String fileKey;
}
