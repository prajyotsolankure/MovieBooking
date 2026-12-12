package com.moviebooking.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class MovieDtos {
    private MovieDtos() {}

    public record MovieRequest(
            @NotBlank(message = "Title is required")
            @Size(max = 160)
            String title,

            @NotBlank(message = "Description is required")
            @Size(max = 1000)
            String description,

            @NotBlank(message = "Genre is required")
            @Size(max = 60)
            String genre,

            @NotBlank(message = "Language is required")
            @Size(max = 40)
            String language,

            @NotNull(message = "Duration is required")
            @Min(30) @Max(400)
            Integer durationMinutes,

            @NotNull(message = "Release date is required")
            LocalDate releaseDate,

            @NotNull(message = "Rating is required")
            @DecimalMin("0.0") @DecimalMax("10.0")
            BigDecimal rating,

            @NotBlank(message = "Certification is required")
            @Size(max = 10)
            String certification,

            @Size(max = 500)
            String posterUrl,

            @Size(max = 100)
            String formats,

            @Size(max = 300)
            String castMembers,

            @Size(max = 120)
            String director,

            @Size(max = 500)
            String trailerUrl,

            Boolean comingSoon,

            Boolean active
    ) {
        public MovieRequest(String title, String description, String genre, String language,
                            Integer durationMinutes, LocalDate releaseDate, BigDecimal rating,
                            String certification, String posterUrl, Boolean active) {
            this(title, description, genre, language, durationMinutes, releaseDate, rating,
                    certification, posterUrl, "2D", null, null, null, false, active);
        }
    }

    public record MovieResponse(
            Long id,
            String title,
            String description,
            String genre,
            String language,
            Integer durationMinutes,
            LocalDate releaseDate,
            BigDecimal rating,
            String certification,
            String posterUrl,
            String formats,
            String castMembers,
            String director,
            String trailerUrl,
            boolean comingSoon,
            int reviewCount,
            boolean active
    ) {}

    public record MovieFiltersResponse(
            List<String> genres,
            List<String> languages,
            List<String> cities
    ) {}

    public record PagedMovieResponse(
            List<MovieResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {}
}

