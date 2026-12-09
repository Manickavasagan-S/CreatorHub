package com.creatorhub.repository;

import com.creatorhub.model.Payout;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import java.util.List;

public interface PayoutRepository extends JpaRepository<Payout, String> {
    List<Payout> findAllByOrderByCreatedAtDesc();

    List<Payout> findByCreatorIdOrderByCreatedAtDesc(String creatorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payout p where p.id = ?1")
    Optional<Payout> lockById(String id);
}
