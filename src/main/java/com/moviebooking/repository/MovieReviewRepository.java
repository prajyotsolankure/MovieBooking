package com.moviebooking.repository;

import com.moviebooking.entity.MovieReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MovieReviewRepository extends JpaRepository<MovieReview, Long> {

    @Query("""
            SELECT r FROM MovieReview r
            JOIN FETCH r.user
            WHERE r.movie.id = :movieId
            ORDER BY r.createdAt DESC
            """)
    List<MovieReview> findByMovieIdWithUser(@Param("movieId") Long movieId);

    Optional<MovieReview> findByMovieIdAndUserId(Long movieId, Long userId);
}

