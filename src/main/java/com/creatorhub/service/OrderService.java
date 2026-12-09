package com.creatorhub.service;

import com.creatorhub.model.*;
import com.creatorhub.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

import static com.creatorhub.service.Checks.*;

/** Checkout, orders, refunds, the purchase library and downloads. */
@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {
    private static final BigDecimal COMMISSION_RATE = new BigDecimal("0.10");
    private static final Duration DOWNLOAD_LINK_LIFE = Duration.ofMinutes(5);

    private final PurchaseRepository orders;
    private final ProductRepository products;
    private final CouponRepository coupons;
    private final UserRepository users;
    private final DownloadRepository downloads;
    private final FileStorage storage;

    public record Checkout(String mode, Purchase order, long amount) {
    }

    public record DownloadLink(String url, String filename) {
    }

    public record DownloadFile(Resource resource, String filename) {
    }

    /** Creates a pending order. Prices always come from the database, never from the browser. */
    public Checkout checkout(User user, List<String> productIds, String couponCode) {
        Purchase order = quote(user, productIds, couponCode);
        order.setId(UUID.randomUUID().toString());
        order.setUserId(user.getId());
        order.setCustomer(user.getName());
        order.setCreatedAt(Instant.now());
        order.setMode("demo");
        order.setStatus("pending");
        orders.save(order);
        return new Checkout("demo", order, order.getTotal().movePointRight(2).longValueExact());
    }

    /** Marks a pending order as paid without a real payment. */
    public Purchase completeDemo(User user, String orderId) {
        users.lockById(user.getId());
        Purchase order = found(orders.lockById(orderId).filter(o -> o.getUserId().equals(user.getId())), "Order");
        if (order.getStatus().equals("paid")) {
            return order;
        }
        check(order.getStatus().equals("pending"), "This order cannot be completed.");
        Purchase current = quote(user, order.getItems().stream().map(OrderItem::getProductId).toList(), order.getCoupon());
        boolean unchanged = current.getTotal().compareTo(order.getTotal()) == 0;
        for (int i = 0; unchanged && i < order.getItems().size(); i++) {
            unchanged = current.getItems().get(i).getNet().compareTo(order.getItems().get(i).getNet()) == 0;
        }
        check(unchanged, "Cart prices changed. Start checkout again.");
        order.setStatus("paid");
        order.setPaidAt(Instant.now());
        return order;
    }

    private Purchase quote(User user, List<String> productIds, String code) {
        check(productIds != null && !productIds.isEmpty() && productIds.size() <= 100,
                "Add a product to your cart first.");
        List<OrderItem> owned = library(user);
        List<Product> cart = new LinkedHashSet<>(productIds).stream().map(id -> {
            check(id != null, "Product could not be found.");
            Product p = found(products.findById(id), "Product");
            check(p.getStatus().equals("published"), p.getTitle() + " is no longer available.");
            check(owned.stream().noneMatch(i -> i.getProductId().equals(id)),
                    p.getTitle() + " is already in your library.");
            return p;
        }).toList();

        BigDecimal subtotal = total(cart);
        Coupon coupon = null;
        List<Product> eligible = List.of();
        BigDecimal eligibleTotal = BigDecimal.ZERO;
        BigDecimal discount = money(BigDecimal.ZERO);
        if (!clean(code).isEmpty()) {
            Coupon c = found(coupons.lockByCode(clean(code).toUpperCase(Locale.ROOT)), "Coupon code");
            check(c.getExpiresAt() == null || !LocalDate.now(ZoneOffset.UTC).isAfter(c.getExpiresAt()),
                    "This coupon has expired.");
            check(c.getUsageLimit() == 0
                    || orders.countByCouponIdAndStatusIn(c.getId(), List.of("paid", "refunded")) < c.getUsageLimit(),
                    "This coupon has reached its usage limit.");
            eligible = cart.stream()
                    .filter(p -> c.getProductId() == null || c.getProductId().equals(p.getId()))
                    .filter(p -> c.getCreatorId() == null || c.getCreatorId().equals(p.getCreatorId()))
                    .toList();
            eligibleTotal = total(eligible);
            check(eligibleTotal.signum() > 0 && eligibleTotal.compareTo(c.getMinimum()) >= 0,
                    "This cart does not qualify for the coupon.");
            discount = money(c.getType().equals("percent")
                    ? eligibleTotal.multiply(c.getValue()).movePointLeft(2)
                    : c.getValue()).min(eligibleTotal);
            coupon = c;
        }

        // Spread the discount over eligible items so the item amounts add up exactly
        Purchase order = new Purchase();
        BigDecimal seen = BigDecimal.ZERO;
        BigDecimal allocated = money(BigDecimal.ZERO);
        for (Product p : cart) {
            BigDecimal reduction = BigDecimal.ZERO;
            if (eligible.contains(p)) {
                seen = seen.add(p.getPrice());
                BigDecimal cumulative = discount.multiply(seen).divide(eligibleTotal, 2, RoundingMode.HALF_UP);
                reduction = cumulative.subtract(allocated);
                allocated = cumulative;
            }
            BigDecimal net = money(p.getPrice().subtract(reduction));
            BigDecimal commission = money(net.multiply(COMMISSION_RATE));
            OrderItem item = new OrderItem();
            item.setProductId(p.getId());
            item.setTitle(p.getTitle());
            item.setCreatorId(p.getCreatorId());
            item.setCreator(p.getCreator());
            item.setImage(p.getImage());
            item.setPrice(p.getPrice());
            item.setNet(net);
            item.setCommission(commission);
            item.setEarnings(net.subtract(commission));
            item.setFileName(p.getFileName());
            item.setFileKey(p.getFileKey());
            order.getItems().add(item);
        }
        order.setSubtotal(subtotal);
        order.setDiscount(discount);
        order.setTotal(subtotal.subtract(discount));
        order.setCoupon(coupon == null ? "" : coupon.getCode());
        order.setCouponId(coupon == null ? null : coupon.getId());
        return order;
    }

    private static BigDecimal total(List<Product> list) {
        return money(list.stream().map(Product::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Transactional(readOnly = true)
    public List<Purchase> ordersOf(User user) {
        return orders.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public List<OrderItem> library(User user) {
        return orders.findByUserIdAndStatusOrderByCreatedAtDesc(user.getId(), "paid").stream()
                .flatMap(o -> o.getItems().stream())
                .toList();
    }

    public Purchase requestRefund(User user, String orderId, String reasonValue) {
        Purchase order = found(orders.lockById(orderId).filter(o -> o.getUserId().equals(user.getId())), "Order");
        check(order.getStatus().equals("paid"), "Only paid orders can be refunded.");
        check(order.getRefundStatus() == null, "This refund cannot be requested.");
        String reason = clean(reasonValue);
        check(!reason.isEmpty() && reason.length() <= 500, "Enter a reason for your request.");
        order.setRefundStatus("requested");
        order.setRefundReason(reason);
        return order;
    }

    public Purchase decideRefund(String orderId, boolean approved) {
        Purchase order = found(orders.lockById(orderId), "Order");
        check("requested".equals(order.getRefundStatus()), "There is no pending refund.");
        order.setRefundStatus(approved ? "approved" : "rejected");
        if (approved) {
            order.setStatus("refunded");
        }
        return order;
    }

    /**
     * A browser download link cannot send the sign-in header, so the buyer gets a
     * short-lived link with a random ticket instead.
     */
    public DownloadLink createDownload(User user, String productId) {
        OrderItem item = library(user).stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Purchase this product to download it."));
        String ticket = Tokens.create();
        Download row = new Download();
        row.setId(UUID.randomUUID().toString());
        row.setUserId(user.getId());
        row.setProductId(productId);
        row.setCreatedAt(Instant.now());
        row.setTicketHash(Tokens.hash(ticket));
        row.setExpiresAt(Instant.now().plus(DOWNLOAD_LINK_LIFE));
        row.setFileName(item.getFileName());
        row.setFileKey(item.getFileKey());
        downloads.save(row);
        return new DownloadLink("/api/files/" + ticket, item.getFileName());
    }

    @Transactional(readOnly = true)
    public DownloadFile openDownload(String ticket) {
        Download row = found(downloads.findByTicketHash(Tokens.hash(ticket))
                .filter(d -> d.getExpiresAt().isAfter(Instant.now())), "Download link");
        return new DownloadFile(storage.load(row.getFileKey()), row.getFileName());
    }
}
