package com.creatorhub.repository;

import com.creatorhub.model.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import java.util.Collection;
import java.util.List;

public interface PurchaseRepository extends JpaRepository<Purchase, String> {
    List<Purchase> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Purchase> findByUserIdAndStatusOrderByCreatedAtDesc(String userId, String status);

    List<Purchase> findByStatus(String status);

    List<Purchase> findAllByOrderByCreatedAtDesc();

    long countByCouponIdAndStatusIn(String couponId, Collection<String> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Purchase p where p.id = ?1")
    Optional<Purchase> lockById(String id);
}
