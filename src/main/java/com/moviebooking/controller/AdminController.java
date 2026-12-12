package com.moviebooking.controller;

import com.moviebooking.dto.AdminDtos.AdminStatsResponse;
import com.moviebooking.dto.EventDtos.*;
import com.moviebooking.dto.MovieDtos.*;
import com.moviebooking.dto.OfferDtos.*;
import com.moviebooking.dto.ShowtimeDtos.*;
import com.moviebooking.dto.SnackDtos.*;
import com.moviebooking.dto.TheaterDtos.*;
import com.moviebooking.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Administrative management for movies, theaters, showtimes, events, snacks, and promos")
public class AdminController {

    private final AdminService adminService;
    private final MovieService movieService;
    private final TheaterService theaterService;
    private final ShowtimeService showtimeService;
    private final LiveEventService liveEventService;
    private final PromoOfferService promoOfferService;
    private final SnackService snackService;

    public AdminController(AdminService adminService,
                           MovieService movieService,
                           TheaterService theaterService,
                           ShowtimeService showtimeService,
                           LiveEventService liveEventService,
                           PromoOfferService promoOfferService,
                           SnackService snackService) {
        this.adminService = adminService;
        this.movieService = movieService;
        this.theaterService = theaterService;
        this.showtimeService = showtimeService;
        this.liveEventService = liveEventService;
        this.promoOfferService = promoOfferService;
        this.snackService = snackService;
    }

    @GetMapping("/stats")
    @Operation(summary = "Get platform revenue, booking, and seat occupancy statistics")
    public ResponseEntity<AdminStatsResponse> getStats() {
        return ResponseEntity.ok(adminService.getStats());
    }

    @PostMapping("/movies")
    @Operation(summary = "Create a new movie")
    public ResponseEntity<MovieResponse> createMovie(@Valid @RequestBody MovieRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(movieService.createMovie(request));
    }

    @PutMapping("/movies/{id}")
    @Operation(summary = "Update an existing movie")
    public ResponseEntity<MovieResponse> updateMovie(
            @PathVariable Long id,
            @Valid @RequestBody MovieRequest request) {
        return ResponseEntity.ok(movieService.updateMovie(id, request));
    }

    @DeleteMapping("/movies/{id}")
    @Operation(summary = "Deactivate a movie")
    public ResponseEntity<Void> deactivateMovie(@PathVariable Long id) {
        movieService.deactivateMovie(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/theaters")
    @Operation(summary = "Create a new theater")
    public ResponseEntity<TheaterResponse> createTheater(@Valid @RequestBody CreateTheaterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(theaterService.createTheater(request));
    }

    @PostMapping("/theaters/{theaterId}/screens")
    @Operation(summary = "Add a screen with auto-generated seat layout to a theater")
    public ResponseEntity<ScreenResponse> createScreen(
            @PathVariable Long theaterId,
            @Valid @RequestBody CreateScreenRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(theaterService.createScreenWithSeats(theaterId, request));
    }

    @GetMapping("/showtimes")
    @Operation(summary = "List all scheduled and historical showtimes")
    public ResponseEntity<List<ShowtimeResponse>> listAllShowtimes() {
        return ResponseEntity.ok(showtimeService.getAllShowtimesForAdmin());
    }

    @PostMapping("/showtimes")
    @Operation(summary = "Schedule a new showtime and generate show seats")
    public ResponseEntity<ShowtimeResponse> createShowtime(@Valid @RequestBody CreateShowtimeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(showtimeService.createShowtime(request));
    }

    @PostMapping("/showtimes/{id}/cancel")
    @Operation(summary = "Cancel a scheduled showtime")
    public ResponseEntity<ShowtimeResponse> cancelShowtime(@PathVariable Long id) {
        return ResponseEntity.ok(showtimeService.cancelShowtime(id));
    }

    @PostMapping("/events")
    @Operation(summary = "Create a new live event with ticket tiers")
    public ResponseEntity<LiveEventResponse> createEvent(@Valid @RequestBody CreateLiveEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(liveEventService.createEvent(request));
    }

    @GetMapping("/offers")
    @Operation(summary = "List all promo codes")
    public ResponseEntity<List<PromoCodeResponse>> listAllOffers() {
        return ResponseEntity.ok(promoOfferService.getAllOffersForAdmin());
    }

    @PostMapping("/offers")
    @Operation(summary = "Create a new promo code")
    public ResponseEntity<PromoCodeResponse> createOffer(@Valid @RequestBody CreatePromoCodeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(promoOfferService.createPromoCode(request));
    }

    @PostMapping("/snacks")
    @Operation(summary = "Add a new snack or combo item")
    public ResponseEntity<SnackItemResponse> createSnack(@Valid @RequestBody CreateSnackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(snackService.createSnack(request));
    }
}

