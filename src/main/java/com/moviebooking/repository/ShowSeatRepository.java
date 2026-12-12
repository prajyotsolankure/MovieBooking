package com.moviebooking.repository;

import com.moviebooking.entity.ShowSeat;
import com.moviebooking.entity.enums.SeatStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ShowSeatRepository extends JpaRepository<ShowSeat, Long> {

    @Query("""
            SELECT ss FROM ShowSeat ss
            JOIN FETCH ss.seat s
            WHERE ss.showtime.id = :showtimeId
            ORDER BY s.rowLabel ASC, s.seatNumber ASC
            """)
    List<ShowSeat> findByShowtimeIdWithSeat(@Param("showtimeId") Long showtimeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT ss FROM ShowSeat ss
            JOIN FETCH ss.seat
            WHERE ss.showtime.id = :showtimeId
              AND ss.id IN :showSeatIds
            ORDER BY ss.id ASC
            """)
    List<ShowSeat> findByShowtimeIdAndIdsForUpdate(
            @Param("showtimeId") Long showtimeId,
            @Param("showSeatIds") List<Long> showSeatIds);

    @Query("""
            SELECT ss.showtime.id, COUNT(ss)
            FROM ShowSeat ss
            WHERE ss.showtime.id IN :showtimeIds
              AND (ss.status = 'AVAILABLE' OR (ss.status = 'LOCKED' AND ss.lockExpiresAt < :now))
            GROUP BY ss.showtime.id
            """)
    List<Object[]> countAvailableSeatsByShowtimeIds(
            @Param("showtimeIds") List<Long> showtimeIds,
            @Param("now") Instant now);

    @Modifying
    @Query("""
            UPDATE ShowSeat ss
            SET ss.status = :available, ss.lockedByUserId = null, ss.lockExpiresAt = null
            WHERE ss.status = :locked AND ss.lockExpiresAt < :now
            """)
    int releaseExpiredLocks(
            @Param("available") SeatStatus available,
            @Param("locked") SeatStatus locked,
            @Param("now") Instant now);

    long countByStatus(SeatStatus status);
}

