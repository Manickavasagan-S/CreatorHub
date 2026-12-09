package com.creatorhub.service;

import com.creatorhub.model.*;
import com.creatorhub.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import static com.creatorhub.service.Checks.*;

/** Products, categories, reviews and the user's own profile. */
@Service
@RequiredArgsConstructor
@Transactional
public class CatalogService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ReviewRepository reviews;
    private final PurchaseRepository orders;
    private final UserRepository users;
    private final OrderService orderService;
    private final FileStorage storage;

    public record ProductForm(String title, String description, String category, String price, String tags,
                              String status, MultipartFile thumbnail, MultipartFile file) {
    }

    @Transactional(readOnly = true)
    public List<Product> published() {
        List<Product> rows = products.findByStatusOrderByCreatedAtAsc("published");
        addStats(rows);
        return rows;
    }

    @Transactional(readOnly = true)
    public Product published(String id) {
        Product product = found(products.findById(id).filter(p -> p.getStatus().equals("published")), "Product");
        addStats(List.of(product));
        return product;
    }

    private void addStats(List<Product> rows) {
        Map<String, List<Review>> byProduct = reviews.findAll().stream()
                .collect(Collectors.groupingBy(Review::getProductId));
        Map<String, Long> sales = orders.findByStatus("paid").stream()
                .flatMap(order -> order.getItems().stream())
                .collect(Collectors.groupingBy(OrderItem::getProductId, Collectors.counting()));
        for (Product p : rows) {
            List<Review> list = byProduct.getOrDefault(p.getId(), List.of());
            p.setReviewCount(list.size());
            p.setRating(list.isEmpty() ? null : list.stream().mapToInt(Review::getRating).average().orElse(0));
            p.setSales(sales.getOrDefault(p.getId(), 0L));
        }
    }

    /** Creates a product when id is null, otherwise updates the creator's own product. */
    public Product save(User user, String id, ProductForm form) {
        Product p;
        if (id == null) {
            p = new Product();
            p.setId(UUID.randomUUID().toString());
            p.setCreatorId(user.getId());
            p.setCreator(user.getName());
            p.setCreatedAt(Instant.now());
        } else {
            p = own(user, id);
        }
        String title = clean(form.title());
        String description = clean(form.description());
        String tags = clean(form.tags());
        BigDecimal price = number(form.price());
        check(!title.isEmpty() && title.length() <= 120 && !description.isEmpty() && description.length() <= 5000
                && tags.length() <= 400 && form.category() != null && categories.existsByName(form.category())
                && price != null && price.signum() > 0 && price.stripTrailingZeros().scale() <= 0,
                "Enter valid listing details.");
        boolean newImage = form.thumbnail() != null && !form.thumbnail().isEmpty();
        boolean newFile = form.file() != null && !form.file().isEmpty();
        check(newImage || p.getImage() != null, "Upload a preview image.");
        check(newFile || p.getFileName() != null, "Upload a downloadable file.");

        p.setTitle(title);
        p.setDescription(description);
        p.setPrice(money(price));
        p.setCategory(form.category());
        p.setTags(new ArrayList<>(Arrays.stream(tags.split(",")).map(String::trim).filter(t -> !t.isEmpty()).toList()));
        p.setStatus("pending".equals(form.status()) ? "pending" : "draft");
        p.setUpdatedAt(Instant.now());
        if (newImage) {
            p.setImage(storage.saveImage(form.thumbnail()));
        }
        if (newFile) {
            p.setFileKey(storage.saveFile(form.file()));
            p.setFileName(safeName(form.file().getOriginalFilename()));
        }
        return products.save(p);
    }

    public Product remove(User user, String id) {
        Product p = own(user, id);
        p.setStatus("removed");
        return p;
    }

    private Product own(User user, String id) {
        return found(products.findById(id).filter(p -> p.getCreatorId().equals(user.getId())), "Your product");
    }

    private static String safeName(String original) {
        String name = clean(original).replaceAll("^.*[/\\\\]", "").replaceAll("[\\p{Cntrl}\"]", "");
        if (name.isEmpty()) {
            return "asset";
        }
        return name.length() <= 200 ? name : name.substring(name.length() - 200);
    }

    @Transactional(readOnly = true)
    public List<String> categoryNames() {
        return categories.findAllByOrderByIdAsc().stream().map(Category::getName).toList();
    }

    public List<String> addCategory(String value) {
        String name = clean(value);
        check(!name.isEmpty() && name.length() <= 60 && !categories.existsByNameIgnoreCase(name),
                "Enter a unique category.");
        Category category = new Category();
        category.setName(name);
        categories.saveAndFlush(category);
        return categoryNames();
    }

    public List<String> removeCategory(String name) {
        check(!products.existsByCategoryAndStatusNot(name, "removed"), "This category has active listings.");
        categories.deleteByName(name);
        categories.flush();
        return categoryNames();
    }

    @Transactional(readOnly = true)
    public List<Review> reviewsFor(String productId) {
        return reviews.findByProductIdOrderByCreatedAtDesc(productId);
    }

    public Review saveReview(User user, String productId, Integer rating, String value) {
        requireOwned(user, productId);
        String text = clean(value);
        check(rating != null && rating >= 1 && rating <= 5 && !text.isEmpty() && text.length() <= 2000,
                "Give a rating and a review of up to 2,000 characters.");
        Review review = reviews.findByProductIdAndUserId(productId, user.getId()).orElseGet(() -> {
            Review fresh = new Review();
            fresh.setId(UUID.randomUUID().toString());
            fresh.setProductId(productId);
            fresh.setUserId(user.getId());
            fresh.setCreatedAt(Instant.now());
            return fresh;
        });
        review.setRating(rating);
        review.setText(text);
        review.setName(user.getName());
        review.setUpdatedAt(Instant.now());
        return reviews.save(review);
    }

    public void deleteOwnReview(User user, String productId) {
        requireOwned(user, productId);
        reviews.findByProductIdAndUserId(productId, user.getId()).ifPresent(reviews::delete);
    }

    public void deleteReview(String id) {
        reviews.deleteById(id);
    }

    private void requireOwned(User user, String productId) {
        check(orderService.library(user).stream().anyMatch(i -> i.getProductId().equals(productId)),
                "Purchase this product to review it.");
    }

    public User updateProfile(User current, String nameValue, String bioValue) {
        String name = clean(nameValue);
        String bio = clean(bioValue);
        check(!name.isEmpty() && name.length() <= 80, "Enter a name.");
        check(bio.length() <= 1000, "Keep your bio under 1,000 characters.");
        User user = found(users.findById(current.getId()), "Account");
        user.setName(name);
        user.setBio(bio);
        products.findByCreatorIdOrderByCreatedAtDesc(user.getId()).forEach(p -> p.setCreator(name));
        return user;
    }
}
