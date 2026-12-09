package com.creatorhub.web;

import com.creatorhub.model.Product;
import com.creatorhub.model.Review;
import com.creatorhub.model.User;
import com.creatorhub.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalog;

    public record ReviewBody(Integer rating, String text) {
    }

    public record CategoryBody(String name) {
    }

    @GetMapping("/products")
    public List<Product> products() {
        return catalog.published();
    }

    @GetMapping("/products/{id}")
    public Product product(@PathVariable String id) {
        return catalog.published(id);
    }

    @PostMapping(value = "/products", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('CREATOR')")
    public Product create(@AuthenticationPrincipal User user, @ModelAttribute CatalogService.ProductForm form) {
        return catalog.save(user, null, form);
    }

    @PatchMapping(value = "/products/{id}", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('CREATOR')")
    public Product update(@AuthenticationPrincipal User user, @PathVariable String id,
                          @ModelAttribute CatalogService.ProductForm form) {
        return catalog.save(user, id, form);
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('CREATOR')")
    public Product remove(@AuthenticationPrincipal User user, @PathVariable String id) {
        return catalog.remove(user, id);
    }

    @GetMapping("/products/{id}/reviews")
    public List<Review> reviews(@PathVariable String id) {
        return catalog.reviewsFor(id);
    }

    @PutMapping("/products/{id}/review")
    public Review saveReview(@AuthenticationPrincipal User user, @PathVariable String id,
                             @RequestBody ReviewBody body) {
        return catalog.saveReview(user, id, body.rating(), body.text());
    }

    @DeleteMapping("/products/{id}/review")
    public Map<String, Boolean> deleteOwnReview(@AuthenticationPrincipal User user, @PathVariable String id) {
        catalog.deleteOwnReview(user, id);
        return Map.of("ok", true);
    }

    @DeleteMapping("/reviews/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Boolean> deleteReview(@PathVariable String id) {
        catalog.deleteReview(id);
        return Map.of("ok", true);
    }

    @GetMapping("/categories")
    public List<String> categories() {
        return catalog.categoryNames();
    }

    @PostMapping("/categories")
    @PreAuthorize("hasRole('ADMIN')")
    public List<String> addCategory(@RequestBody CategoryBody body) {
        return catalog.addCategory(body.name());
    }

    @DeleteMapping("/categories/{name}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<String> removeCategory(@PathVariable String name) {
        return catalog.removeCategory(name);
    }
}
