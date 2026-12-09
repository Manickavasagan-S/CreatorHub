package com.creatorhub.model;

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
@Table(name = "orders")
public class Purchase {
    @Id
    private String id;
    @Column(nullable = false)
    private String userId;
    private String customer;
    private Instant createdAt;
    private Instant paidAt;
    private String mode;
    private String status;
    @Column(precision = 14, scale = 2)
    private BigDecimal subtotal;
    @Column(precision = 14, scale = 2)
    private BigDecimal discount;
    @Column(precision = 14, scale = 2)
    private BigDecimal total;
    @Column(length = 40)
    private String coupon;
    private String couponId;
    private String refundStatus;
    @Column(length = 500)
    private String refundReason;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id")
    @OrderColumn(name = "position")
    private List<OrderItem> items = new ArrayList<>();
}
