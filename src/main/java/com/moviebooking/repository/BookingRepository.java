package com.moviebooking.repository;

import com.moviebooking.entity.Booking;
import com.moviebooking.entity.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.user
            JOIN FETCH b.showtime st
            JOIN FETCH st.movie
            JOIN FETCH st.screen sc
            JOIN FETCH sc.theater
            LEFT JOIN FETCH b.bookingSeats bs
            LEFT JOIN FETCH bs.showSeat ss
            LEFT JOIN FETCH ss.seat
            LEFT JOIN FETCH b.payment
            WHERE b.id = :id
            """)
    Optional<Booking> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT b FROM Booking b
            JOIN FETCH b.user
            JOIN FETCH b.showtime st
            JOIN FETCH st.movie
            JOIN FETCH st.screen sc
            JOIN FETCH sc.theater
            LEFT JOIN FETCH b.bookingSeats bs
            LEFT JOIN FETCH bs.showSeat ss
            LEFT JOIN FETCH ss.seat
            LEFT JOIN FETCH b.payment
            WHERE b.user.id = :userId
            ORDER BY b.createdAt DESC
            """)
    List<Booking> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.status = :status AND b.expiresAt < :now
            """)
    List<Booking> findExpiredPendingBookings(
            @Param("status") BookingStatus status,
            @Param("now") Instant now);

    long countByStatus(BookingStatus status);

    @Query("SELECT COALESCE(SUM(b.totalAmount), 0) FROM Booking b WHERE b.status = :status")
    BigDecimal sumTotalAmountByStatus(@Param("status") BookingStatus status);
}

