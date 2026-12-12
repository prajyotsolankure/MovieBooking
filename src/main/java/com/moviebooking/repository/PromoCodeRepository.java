package com.moviebooking.repository;

import com.moviebooking.entity.PromoCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PromoCodeRepository extends JpaRepository<PromoCode, Long> {

    Optional<PromoCode> findByCodeIgnoreCase(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PromoCode p WHERE LOWER(p.code) = LOWER(:code)")
    Optional<PromoCode> findByCodeIgnoreCaseForUpdate(@Param("code") String code);

    @Query("""
            SELECT p FROM PromoCode p
            WHERE p.active = true
              AND p.validFrom <= :now
              AND p.validUntil >= :now
              AND p.usedCount < p.usageLimit
            ORDER BY p.validUntil ASC
            """)
    List<PromoCode> findActiveOffers(@Param("now") LocalDateTime now);
}

