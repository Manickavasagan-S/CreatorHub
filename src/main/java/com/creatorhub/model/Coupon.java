package com.creatorhub.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "coupons")
public class Coupon {
    @Id
    private String id;
    @Column(nullable = false, unique = true, length = 40)
    private String code;
    private String type;
    @Column(name = "discount_value", precision = 12, scale = 2)
    private BigDecimal value;
    @JsonProperty("limit")
    private int usageLimit;
    @Column(precision = 12, scale = 2)
    private BigDecimal minimum;
    private LocalDate expiresAt;
    private String productId;
    private String creatorId;
}
