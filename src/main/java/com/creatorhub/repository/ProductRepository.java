package com.creatorhub.repository;

import com.creatorhub.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, String> {
    List<Product> findAllByOrderByCreatedAtAsc();

    List<Product> findByStatusOrderByCreatedAtAsc(String status);

    List<Product> findByCreatorIdOrderByCreatedAtDesc(String creatorId);

    boolean existsByCategoryAndStatusNot(String category, String status);
}
