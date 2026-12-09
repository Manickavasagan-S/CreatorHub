package com.creatorhub.repository;

import com.creatorhub.model.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, String> {
    boolean existsByCode(String code);

    /** Row lock so a limited coupon cannot be over-used by parallel checkouts. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Coupon c where c.code = ?1")
    Optional<Coupon> lockByCode(String code);
}
