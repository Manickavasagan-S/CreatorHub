package com.creatorhub.web;

import com.creatorhub.model.*;
import com.creatorhub.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DashboardController {
    private final DashboardService dashboard;

    public record StatusBody(String status) {
    }

    public record AccountBody(Boolean verified, Boolean disabled) {
    }

    public record PayoutBody(BigDecimal amount) {
    }

    @GetMapping("/manage")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREATOR')")
    public DashboardService.Manage manage(@AuthenticationPrincipal User user) {
        return dashboard.manage(user);
    }

    @GetMapping("/analytics")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREATOR')")
    public DashboardService.Analytics analytics(@AuthenticationPrincipal User user) {
        return dashboard.analytics(user);
    }

    /** Purchase analytics for the signed-in shopper. Any role can see their own. */
    @GetMapping("/analytics/me")
    public DashboardService.Spending spending(@AuthenticationPrincipal User user) {
        return dashboard.spending(user);
    }

    @PatchMapping("/moderate/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Product moderate(@PathVariable String id, @RequestBody StatusBody body) {
        return dashboard.moderate(id, body.status());
    }

    @PatchMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public User updateAccount(@PathVariable String id, @RequestBody AccountBody body) {
        return dashboard.updateAccount(id, body.verified(), body.disabled());
    }

    @PostMapping("/coupons")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREATOR')")
    public Coupon createCoupon(@AuthenticationPrincipal User user, @RequestBody DashboardService.CouponForm body) {
        return dashboard.createCoupon(user, body);
    }

    @DeleteMapping("/coupons/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREATOR')")
    public Map<String, Boolean> deleteCoupon(@AuthenticationPrincipal User user, @PathVariable String id) {
        dashboard.deleteCoupon(user, id);
        return Map.of("ok", true);
    }

    @PostMapping("/payouts")
    @PreAuthorize("hasRole('CREATOR')")
    public Payout requestPayout(@AuthenticationPrincipal User user, @RequestBody PayoutBody body) {
        return dashboard.requestPayout(user, body.amount());
    }

    @PatchMapping("/payouts/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Payout updatePayout(@PathVariable String id, @RequestBody StatusBody body) {
        return dashboard.updatePayout(id, body.status());
    }
}
