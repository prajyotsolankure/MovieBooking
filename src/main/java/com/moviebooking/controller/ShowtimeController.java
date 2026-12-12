package com.moviebooking.controller;

import com.moviebooking.dto.ShowtimeDtos.*;
import com.moviebooking.entity.enums.ShowFormat;
import com.moviebooking.security.UserPrincipal;
import com.moviebooking.service.ShowtimeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/showtimes")
@Tag(name = "Showtimes", description = "Upcoming showtimes and interactive seat map endpoints")
public class ShowtimeController {

    private final ShowtimeService showtimeService;

    public ShowtimeController(ShowtimeService showtimeService) {
        this.showtimeService = showtimeService;
    }

    @GetMapping
    @Operation(summary = "Get upcoming showtimes filtered by movie, theater, city, format, and date")
    public ResponseEntity<List<ShowtimeResponse>> getUpcomingShowtimes(
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) Long theaterId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) ShowFormat format,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(showtimeService.getUpcomingShowtimes(movieId, theaterId, city, format, date));
    }

    @GetMapping("/{id}/seats")
    @Operation(summary = "Get live seat availability map for a showtime")
    public ResponseEntity<SeatMapResponse> getSeatMap(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long currentUserId = principal != null ? principal.getId() : null;
        return ResponseEntity.ok(showtimeService.getSeatMap(id, currentUserId));
    }
}

