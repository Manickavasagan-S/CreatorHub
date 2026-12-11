package com.creatorhub.service;

import com.creatorhub.model.*;
import com.creatorhub.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

import static com.creatorhub.service.Checks.*;

/** Creator studio and admin dashboard: listings, accounts, analytics, coupons and payouts. */
@Service
@RequiredArgsConstructor
@Transactional
public class DashboardService {
    private final ProductRepository products;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final PurchaseRepository orders;
    private final ReviewRepository reviews;
    private final CouponRepository coupons;
    private final PayoutRepository payouts;

    public record Manage(List<Product> products, List<User> users, List<String> categories) {
    }

    public record Month(String month, BigDecimal gross, BigDecimal earnings) {
    }

    public record ProductSales(String id, String title, long sales, BigDecimal gross) {
    }

    public record OrderView(String id, String userId, String customer, Instant createdAt, Instant paidAt,
                            String status, String refundStatus, String refundReason, BigDecimal total,
                            List<OrderItem> items) {
    }

    /** Sales grouped by a label such as a category or a creator. */
    public record Share(String name, long sales, BigDecimal gross) {
    }

    public record Analytics(int sales, BigDecimal gross, BigDecimal earnings, BigDecimal commission,
                            BigDecimal available, List<Month> monthly, List<ProductSales> products,
                            List<OrderView> orders, List<Payout> payouts, List<Coupon> coupons,
                            List<Review> reviews, long usersCount, long creatorsCount,
                            long publishedCount, long refunds, long paidOrders, BigDecimal averageOrder,
                            long customersCount, Double averageRating, BigDecimal pendingPayouts,
                            List<Share> categories, List<Share> creators) {
    }

    /** A shopper's own purchase history in numbers. */
    public record Spending(long orders, long paidOrders, long itemsOwned, BigDecimal spent, BigDecimal saved,
                           BigDecimal averageOrder, long refunds, long reviews, List<Month> monthly,
                           List<Share> categories, List<Share> creators, List<Purchase> recent) {
    }

    public record CouponForm(String code, String type, String value, String limit, String minimum,
                             String expiresAt, String productId) {
    }

    private static boolean isAdmin(User user) {
        return user.getRole().equals("admin");
    }

    private List<Product> scoped(User user) {
        return isAdmin(user)
                ? products.findAllByOrderByCreatedAtAsc()
                : products.findByCreatorIdOrderByCreatedAtDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public Manage manage(User user) {
        return new Manage(scoped(user),
                isAdmin(user) ? users.findAll() : List.of(),
                categories.findAllByOrderByIdAsc().stream().map(Category::getName).toList());
    }

    public Product moderate(String productId, String status) {
        Product p = found(products.findById(productId), "Product");
        check(status != null && List.of("published", "rejected", "removed").contains(status),
                "Invalid listing status.");
        p.setStatus(status);
        return p;
    }

    public User updateAccount(String userId, Boolean verified, Boolean disabled) {
        User user = found(users.findById(userId), "Account");
        check(!isAdmin(user), "An administrator account cannot be changed.");
        if (verified != null) {
            user.setVerified(verified);
        }
        if (disabled != null) {
            user.setDisabled(disabled);
        }
        return user;
    }

    @Transactional(readOnly = true)
    public Analytics analytics(User user) {
        boolean admin = isAdmin(user);
        Predicate<OrderItem> mine = item -> admin || user.getId().equals(item.getCreatorId());
        List<Product> listed = scoped(user);

        // A creator only sees their own lines of each order
        List<OrderView> views = orders.findAllByOrderByCreatedAtDesc().stream()
                .filter(o -> o.getItems().stream().anyMatch(mine))
                .map(o -> {
                    List<OrderItem> items = o.getItems().stream().filter(mine).toList();
                    return new OrderView(o.getId(), o.getUserId(), o.getCustomer(), o.getCreatedAt(), o.getPaidAt(),
                            o.getStatus(), o.getRefundStatus(), o.getRefundReason(), sum(items, OrderItem::getNet), items);
                })
                .toList();
        List<OrderView> paid = views.stream().filter(o -> o.status().equals("paid")).toList();
        List<OrderItem> sold = paid.stream().flatMap(o -> o.items().stream()).toList();

        Map<String, Month> monthly = new TreeMap<>();
        for (OrderView o : paid) {
            Instant when = o.paidAt() != null ? o.paidAt() : o.createdAt();
            String month = when.toString().substring(0, 7);
            Month row = monthly.getOrDefault(month, new Month(month, money(BigDecimal.ZERO), money(BigDecimal.ZERO)));
            monthly.put(month, new Month(month, row.gross().add(o.total()),
                    row.earnings().add(sum(o.items(), OrderItem::getEarnings))));
        }

        List<ProductSales> performance = listed.stream()
                .map(p -> {
                    List<OrderItem> lines = sold.stream().filter(i -> i.getProductId().equals(p.getId())).toList();
                    return new ProductSales(p.getId(), p.getTitle(), lines.size(), sum(lines, OrderItem::getNet));
                })
                .sorted(Comparator.comparingLong(ProductSales::sales).reversed())
                .toList();

        List<Payout> payoutRows = admin
                ? payouts.findAllByOrderByCreatedAtDesc()
                : payouts.findByCreatorIdOrderByCreatedAtDesc(user.getId());
        BigDecimal earnings = sum(sold, OrderItem::getEarnings);
        BigDecimal withdrawn = sum(payoutRows.stream().filter(p -> !p.getStatus().equals("rejected")).toList(),
                Payout::getAmount);
        Set<String> productIds = new HashSet<>(listed.stream().map(Product::getId).toList());
        List<Review> reviewRows = reviews.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> productIds.contains(r.getProductId())).toList();
        Map<String, String> categoryOf = categoryOf(sold);
        BigDecimal gross = sum(sold, OrderItem::getNet);

        return new Analytics(sold.size(), gross, earnings, sum(sold, OrderItem::getCommission),
                earnings.subtract(withdrawn), new ArrayList<>(monthly.values()), performance, views, payoutRows,
                coupons.findAll().stream().filter(c -> admin || user.getId().equals(c.getCreatorId())).toList(),
                reviewRows,
                users.count(), users.countByRole("creator"),
                listed.stream().filter(p -> p.getStatus().equals("published")).count(),
                views.stream().filter(o -> o.status().equals("refunded")).count(),
                paid.size(), average(gross, paid.size()),
                paid.stream().map(OrderView::userId).distinct().count(),
                reviewRows.isEmpty() ? null : reviewRows.stream().mapToInt(Review::getRating).average().orElse(0),
                sum(payoutRows.stream().filter(p -> p.getStatus().equals("pending")).toList(), Payout::getAmount),
                shares(sold, i -> categoryOf.getOrDefault(i.getProductId(), "Other")),
                admin ? shares(sold, i -> i.getCreator() == null ? "Unknown creator" : i.getCreator()) : List.of());
    }

    @Transactional(readOnly = true)
    public Spending spending(User user) {
        List<Purchase> mine = orders.findByUserIdOrderByCreatedAtDesc(user.getId());
        List<Purchase> paid = mine.stream().filter(o -> "paid".equals(o.getStatus())).toList();
        List<OrderItem> bought = paid.stream().flatMap(o -> o.getItems().stream()).toList();
        BigDecimal spent = sum(paid, o -> o.getTotal() == null ? BigDecimal.ZERO : o.getTotal());

        Map<String, Month> monthly = new TreeMap<>();
        for (Purchase o : paid) {
            Instant when = o.getPaidAt() != null ? o.getPaidAt() : o.getCreatedAt();
            String month = when.toString().substring(0, 7);
            Month row = monthly.getOrDefault(month, new Month(month, money(BigDecimal.ZERO), money(BigDecimal.ZERO)));
            BigDecimal total = o.getTotal() == null ? BigDecimal.ZERO : o.getTotal();
            monthly.put(month, new Month(month, row.gross().add(total), row.earnings()));
        }
        Map<String, String> categoryOf = categoryOf(bought);
        return new Spending(mine.size(), paid.size(), bought.stream().map(OrderItem::getProductId).distinct().count(),
                spent, sum(paid, o -> o.getDiscount() == null ? BigDecimal.ZERO : o.getDiscount()),
                average(spent, paid.size()),
                mine.stream().filter(o -> "refunded".equals(o.getStatus())).count(),
                reviews.findAllByOrderByCreatedAtDesc().stream().filter(r -> user.getId().equals(r.getUserId())).count(),
                new ArrayList<>(monthly.values()),
                shares(bought, i -> categoryOf.getOrDefault(i.getProductId(), "Other")),
                shares(bought, i -> i.getCreator() == null ? "Unknown creator" : i.getCreator()),
                mine.stream().limit(5).toList());
    }

    private Map<String, String> categoryOf(List<OrderItem> items) {
        Set<String> ids = new HashSet<>(items.stream().map(OrderItem::getProductId).toList());
        Map<String, String> result = new HashMap<>();
        products.findAllById(ids).forEach(p -> result.put(p.getId(), p.getCategory()));
        return result;
    }

    /** Groups sold lines by a label, largest gross first. */
    private static List<Share> shares(List<OrderItem> items, Function<OrderItem, String> label) {
        Map<String, List<OrderItem>> groups = new HashMap<>();
        for (OrderItem item : items) {
            groups.computeIfAbsent(label.apply(item), k -> new ArrayList<>()).add(item);
        }
        return groups.entrySet().stream()
                .map(e -> new Share(e.getKey(), e.getValue().size(),
                        sum(e.getValue(), i -> i.getNet() == null ? i.getPrice() : i.getNet())))
                .sorted(Comparator.comparing(Share::gross).reversed())
                .toList();
    }

    private static BigDecimal average(BigDecimal total, long count) {
        return count == 0 ? money(BigDecimal.ZERO) : total.divide(BigDecimal.valueOf(count), 2, java.math.RoundingMode.HALF_UP);
    }

    private static <T> BigDecimal sum(List<T> rows, Function<T, BigDecimal> field) {
        return money(rows.stream().map(field).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public Coupon createCoupon(User user, CouponForm form) {
        String code = clean(form.code()).toUpperCase(Locale.ROOT);
        check(code.matches("[A-Z0-9_-]{2,40}") && !coupons.existsByCode(code),
                "Use a unique coupon code of 2–40 letters, digits, underscores or dashes.");
        BigDecimal value = number(form.value());
        check(("fixed".equals(form.type()) || "percent".equals(form.type()))
                && value != null && value.signum() > 0
                && (!"percent".equals(form.type()) || value.compareTo(new BigDecimal("100")) <= 0),
                "Enter a valid discount.");
        BigDecimal limit = clean(form.limit()).isEmpty() ? BigDecimal.ZERO : number(form.limit());
        BigDecimal minimum = clean(form.minimum()).isEmpty() ? BigDecimal.ZERO : number(form.minimum());
        check(limit != null && limit.signum() >= 0 && limit.stripTrailingZeros().scale() <= 0
                && minimum != null && minimum.signum() >= 0, "Enter a valid usage limit and minimum.");
        String productId = clean(form.productId()).isEmpty() ? null : clean(form.productId());
        if (productId != null) {
            found(scoped(user).stream().filter(p -> p.getId().equals(productId)).findFirst(), "Your product");
        }
        LocalDate expiresAt = null;
        if (!clean(form.expiresAt()).isEmpty()) {
            try {
                expiresAt = LocalDate.parse(clean(form.expiresAt()));
            } catch (DateTimeParseException e) {
                check(false, "Enter a valid expiry date.");
            }
        }
        Coupon coupon = new Coupon();
        coupon.setId(UUID.randomUUID().toString());
        coupon.setCode(code);
        coupon.setType(form.type());
        coupon.setValue(money(value));
        coupon.setUsageLimit(limit.intValue());
        coupon.setMinimum(money(minimum));
        coupon.setExpiresAt(expiresAt);
        coupon.setProductId(productId);
        coupon.setCreatorId(isAdmin(user) ? null : user.getId());
        return coupons.save(coupon);
    }

    public void deleteCoupon(User user, String id) {
        Coupon coupon = found(coupons.findById(id), "Coupon");
        check(isAdmin(user) || user.getId().equals(coupon.getCreatorId()), "This coupon belongs to another creator.");
        coupons.delete(coupon);
    }

    public Payout requestPayout(User user, BigDecimal amount) {
        users.lockById(user.getId());
        check(amount != null && amount.signum() > 0 && amount.stripTrailingZeros().scale() <= 2
                && amount.compareTo(analytics(user).available()) <= 0,
                "Enter an amount within your available earnings.");
        Payout payout = new Payout();
        payout.setId(UUID.randomUUID().toString());
        payout.setCreatorId(user.getId());
        payout.setCreator(user.getName());
        payout.setAmount(money(amount));
        payout.setStatus("pending");
        payout.setCreatedAt(Instant.now());
        return payouts.save(payout);
    }

    public Payout updatePayout(String id, String status) {
        Payout payout = found(payouts.lockById(id), "Payout");
        check(payout.getStatus().equals("pending") && ("paid".equals(status) || "rejected".equals(status)),
                "This payout cannot be updated.");
        payout.setStatus(status);
        return payout;
    }
}
