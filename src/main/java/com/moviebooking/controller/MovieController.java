package com.moviebooking.controller;

import com.moviebooking.dto.MovieDtos.*;
import com.moviebooking.dto.ReviewDtos.*;
import com.moviebooking.security.UserPrincipal;
import com.moviebooking.service.MovieService;
import com.moviebooking.service.ReviewAndWatchlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/movies")
@Tag(name = "Movies", description = "Public movie catalog search, discovery, and user reviews")
public class MovieController {

    private final MovieService movieService;
    private final ReviewAndWatchlistService reviewAndWatchlistService;

    public MovieController(MovieService movieService,
                           ReviewAndWatchlistService reviewAndWatchlistService) {
        this.movieService = movieService;
        this.reviewAndWatchlistService = reviewAndWatchlistService;
    }

    @GetMapping
    @Operation(summary = "Search and filter active movies")
    public ResponseEntity<PagedMovieResponse> listMovies(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String format,
            @RequestParam(required = false) Boolean comingSoon,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(movieService.searchMovies(
                search, genre, language, format, comingSoon, page, size));
    }

    @GetMapping("/filters")
    @Operation(summary = "Get available filter values for genres, languages, and cities")
    public ResponseEntity<MovieFiltersResponse> getFilters() {
        return ResponseEntity.ok(movieService.getFilterOptions());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get movie details by ID")
    public ResponseEntity<MovieResponse> getMovie(@PathVariable Long id) {
        return ResponseEntity.ok(movieService.getMovie(id));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "List user reviews and ratings for a movie")
    public ResponseEntity<List<MovieReviewResponse>> getReviews(@PathVariable Long id) {
        return ResponseEntity.ok(reviewAndWatchlistService.getMovieReviews(id));
    }

    @PostMapping("/{id}/reviews")
    @Operation(summary = "Submit or update a review for a movie")
    public ResponseEntity<MovieReviewResponse> addReview(
            @PathVariable Long id,
            @Valid @RequestBody CreateReviewRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewAndWatchlistService.addOrUpdateReview(id, principal.getId(), request));
    }
}

