package com.creatorhub.repository;

import com.creatorhub.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, String> {
    List<Review> findByProductIdOrderByCreatedAtDesc(String productId);

    List<Review> findAllByOrderByCreatedAtDesc();

    Optional<Review> findByProductIdAndUserId(String productId, String userId);
}
