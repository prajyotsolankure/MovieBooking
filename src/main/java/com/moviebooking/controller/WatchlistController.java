package com.moviebooking.controller;

import com.moviebooking.dto.MovieDtos.MovieResponse;
import com.moviebooking.security.UserPrincipal;
import com.moviebooking.service.ReviewAndWatchlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/watchlist")
@Tag(name = "Watchlist", description = "Save and manage movies the user is interested in")
public class WatchlistController {

    private final ReviewAndWatchlistService reviewAndWatchlistService;

    public WatchlistController(ReviewAndWatchlistService reviewAndWatchlistService) {
        this.reviewAndWatchlistService = reviewAndWatchlistService;
    }

    @GetMapping
    @Operation(summary = "List movies in the user's watchlist")
    public ResponseEntity<List<MovieResponse>> getWatchlist(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(reviewAndWatchlistService.getWatchlist(principal.getId()));
    }

    @PostMapping("/{movieId}")
    @Operation(summary = "Add a movie to watchlist")
    public ResponseEntity<Void> add(
            @PathVariable Long movieId,
            @AuthenticationPrincipal UserPrincipal principal) {
        reviewAndWatchlistService.addToWatchlist(principal.getId(), movieId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/{movieId}")
    @Operation(summary = "Remove a movie from watchlist")
    public ResponseEntity<Void> remove(
            @PathVariable Long movieId,
            @AuthenticationPrincipal UserPrincipal principal) {
        reviewAndWatchlistService.removeFromWatchlist(principal.getId(), movieId);
        return ResponseEntity.noContent().build();
    }
}

