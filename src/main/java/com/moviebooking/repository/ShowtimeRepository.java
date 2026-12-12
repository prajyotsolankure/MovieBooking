package com.moviebooking.repository;

import com.moviebooking.entity.Showtime;
import com.moviebooking.entity.enums.ShowFormat;
import com.moviebooking.entity.enums.ShowtimeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    @Query("""
            SELECT st FROM Showtime st
            JOIN FETCH st.movie m
            JOIN FETCH st.screen sc
            JOIN FETCH sc.theater t
            WHERE st.status = :status
              AND st.showDateTime >= :fromTime
              AND (:movieId IS NULL OR m.id = :movieId)
              AND (:theaterId IS NULL OR t.id = :theaterId)
              AND (:city IS NULL OR LOWER(t.city) = LOWER(:city))
              AND (:format IS NULL OR st.format = :format)
              AND (:toTime IS NULL OR st.showDateTime < :toTime)
            ORDER BY st.showDateTime ASC
            """)
    List<Showtime> findUpcomingShowtimes(
            @Param("status") ShowtimeStatus status,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTime") LocalDateTime toTime,
            @Param("movieId") Long movieId,
            @Param("theaterId") Long theaterId,
            @Param("city") String city,
            @Param("format") ShowFormat format);

    @Query("""
            SELECT st FROM Showtime st
            JOIN FETCH st.movie
            JOIN FETCH st.screen sc
            JOIN FETCH sc.theater
            WHERE st.id = :id
            """)
    Optional<Showtime> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT st FROM Showtime st
            JOIN FETCH st.movie
            JOIN FETCH st.screen sc
            JOIN FETCH sc.theater
            ORDER BY st.showDateTime DESC
            """)
    List<Showtime> findAllWithDetailsOrderByDateDesc();

    boolean existsByScreenIdAndShowDateTimeBetweenAndStatus(
            Long screenId, LocalDateTime start, LocalDateTime end, ShowtimeStatus status);
}

