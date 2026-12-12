package com.moviebooking.repository;

import com.moviebooking.entity.EventBooking;
import com.moviebooking.entity.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface EventBookingRepository extends JpaRepository<EventBooking, Long> {

    @Query("""
            SELECT eb FROM EventBooking eb
            JOIN FETCH eb.tier t
            JOIN FETCH t.liveEvent e
            WHERE eb.user.id = :userId
            ORDER BY eb.createdAt DESC
            """)
    List<EventBooking> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("""
            SELECT eb FROM EventBooking eb
            JOIN FETCH eb.user
            JOIN FETCH eb.tier t
            JOIN FETCH t.liveEvent e
            WHERE eb.id = :id
            """)
    Optional<EventBooking> findByIdWithDetails(@Param("id") Long id);

    long countByStatus(BookingStatus status);

    @Query("SELECT COALESCE(SUM(eb.totalAmount), 0) FROM EventBooking eb WHERE eb.status = :status")
    BigDecimal sumTotalAmountByStatus(@Param("status") BookingStatus status);
}

