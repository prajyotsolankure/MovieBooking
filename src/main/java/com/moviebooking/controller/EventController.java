package com.moviebooking.controller;

import com.moviebooking.dto.EventDtos.*;
import com.moviebooking.entity.enums.EventCategory;
import com.moviebooking.entity.enums.Role;
import com.moviebooking.security.UserPrincipal;
import com.moviebooking.service.LiveEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/events")
@Tag(name = "Live Events", description = "Concerts, stand-up comedy, sports, and live experiences")
public class EventController {

    private final LiveEventService liveEventService;

    public EventController(LiveEventService liveEventService) {
        this.liveEventService = liveEventService;
    }

    @GetMapping
    @Operation(summary = "Search upcoming live events by city, category, and keyword")
    public ResponseEntity<List<LiveEventResponse>> listEvents(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) EventCategory category,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(liveEventService.searchEvents(city, category, search));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get live event details and ticket tiers")
    public ResponseEntity<LiveEventResponse> getEvent(@PathVariable Long id) {
        return ResponseEntity.ok(liveEventService.getEvent(id));
    }

    @PostMapping("/book")
    @Operation(summary = "Book tickets for a live event tier atomically")
    public ResponseEntity<EventBookingResponse> bookEvent(
            @Valid @RequestBody BookEventRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(liveEventService.bookEventTier(principal.getId(), request));
    }

    @GetMapping("/bookings/my")
    @Operation(summary = "List live event bookings for the authenticated user")
    public ResponseEntity<List<EventBookingResponse>> myEventBookings(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(liveEventService.getUserEventBookings(principal.getId()));
    }

    @PostMapping("/bookings/{id}/cancel")
    @Operation(summary = "Cancel a live event booking and restore tier inventory")
    public ResponseEntity<EventBookingResponse> cancelEventBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        return ResponseEntity.ok(liveEventService.cancelEventBooking(id, principal.getId(), isAdmin));
    }
}

