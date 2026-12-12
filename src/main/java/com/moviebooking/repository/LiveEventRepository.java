package com.moviebooking.repository;

import com.moviebooking.entity.LiveEvent;
import com.moviebooking.entity.enums.EventCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LiveEventRepository extends JpaRepository<LiveEvent, Long> {

    @Query("""
            SELECT DISTINCT e FROM LiveEvent e
            LEFT JOIN FETCH e.tiers
            WHERE e.active = true
              AND e.eventDateTime >= :now
              AND (:city IS NULL OR LOWER(e.city) = LOWER(:city))
              AND (:category IS NULL OR e.category = :category)
              AND (:search IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.artistOrHost) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY e.eventDateTime ASC
            """)
    List<LiveEvent> searchUpcomingEvents(
            @Param("now") LocalDateTime now,
            @Param("city") String city,
            @Param("category") EventCategory category,
            @Param("search") String search);

    @Query("SELECT DISTINCT e FROM LiveEvent e LEFT JOIN FETCH e.tiers WHERE e.id = :id")
    Optional<LiveEvent> findByIdWithTiers(@Param("id") Long id);

    @Query("SELECT DISTINCT e.city FROM LiveEvent e WHERE e.active = true ORDER BY e.city")
    List<String> findDistinctCities();
}

