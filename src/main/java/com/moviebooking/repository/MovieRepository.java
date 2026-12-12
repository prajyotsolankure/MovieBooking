package com.moviebooking.repository;

import com.moviebooking.entity.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    @Query("""
            SELECT m FROM Movie m
            WHERE m.active = true
              AND (:search IS NULL OR LOWER(m.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(m.description) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(m.castMembers, '')) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:genre IS NULL OR LOWER(m.genre) = LOWER(:genre))
              AND (:language IS NULL OR LOWER(m.language) = LOWER(:language))
              AND (:format IS NULL OR LOWER(COALESCE(m.formats, '')) LIKE LOWER(CONCAT('%', :format, '%')))
              AND (:comingSoon IS NULL OR m.comingSoon = :comingSoon)
            """)
    Page<Movie> searchActiveMovies(
            @Param("search") String search,
            @Param("genre") String genre,
            @Param("language") String language,
            @Param("format") String format,
            @Param("comingSoon") Boolean comingSoon,
            Pageable pageable);

    @Query("SELECT DISTINCT m.genre FROM Movie m WHERE m.active = true ORDER BY m.genre")
    List<String> findDistinctActiveGenres();

    @Query("SELECT DISTINCT m.language FROM Movie m WHERE m.active = true ORDER BY m.language")
    List<String> findDistinctActiveLanguages();

    long countByActiveTrue();
}

