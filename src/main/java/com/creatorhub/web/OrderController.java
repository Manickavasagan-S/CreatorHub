package com.creatorhub.web;

import com.creatorhub.model.OrderItem;
import com.creatorhub.model.Purchase;
import com.creatorhub.model.User;
import com.creatorhub.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orders;

    public record CheckoutBody(List<String> productIds, String coupon) {
    }

    public record RefundRequest(String reason) {
    }

    public record RefundDecision(boolean approved) {
    }

    @PostMapping("/checkout")
    public OrderService.Checkout checkout(@AuthenticationPrincipal User user, @RequestBody CheckoutBody body) {
        return orders.checkout(user, body.productIds(), body.coupon());
    }

    @PostMapping("/checkout/{id}/demo")
    public Purchase completeDemo(@AuthenticationPrincipal User user, @PathVariable String id) {
        return orders.completeDemo(user, id);
    }

    @GetMapping("/orders")
    public List<Purchase> myOrders(@AuthenticationPrincipal User user) {
        return orders.ordersOf(user);
    }

    @PostMapping("/orders/{id}/refund")
    public Purchase requestRefund(@AuthenticationPrincipal User user, @PathVariable String id,
                                  @RequestBody RefundRequest body) {
        return orders.requestRefund(user, id, body.reason());
    }

    @PatchMapping("/orders/{id}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    public Purchase decideRefund(@PathVariable String id, @RequestBody RefundDecision body) {
        return orders.decideRefund(id, body.approved());
    }

    @GetMapping("/library")
    public List<OrderItem> library(@AuthenticationPrincipal User user) {
        return orders.library(user);
    }

    @PostMapping("/downloads/{productId}")
    public OrderService.DownloadLink createDownload(@AuthenticationPrincipal User user,
                                                    @PathVariable String productId) {
        return orders.createDownload(user, productId);
    }

    @GetMapping("/files/{ticket}")
    public ResponseEntity<Resource> file(@PathVariable String ticket) {
        OrderService.DownloadFile file = orders.openDownload(ticket);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.filename(), StandardCharsets.UTF_8).build().toString())
                .body(file.resource());
    }
}
