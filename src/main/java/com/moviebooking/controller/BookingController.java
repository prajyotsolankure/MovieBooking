package com.moviebooking.controller;

import com.moviebooking.dto.BookingDtos.*;
import com.moviebooking.entity.enums.Role;
import com.moviebooking.security.UserPrincipal;
import com.moviebooking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings")
@Tag(name = "Bookings", description = "Two-phase seat locking, payment confirmation, cancellation, and history")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/lock")
    @Operation(summary = "Lock selected seats for 5 minutes and create a pending booking")
    public ResponseEntity<BookingResponse> lockSeats(
            @Valid @RequestBody LockSeatsRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        BookingResponse response = bookingService.lockSeats(request, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/snacks")
    @Operation(summary = "Attach or update food & beverage items on a pending booking")
    public ResponseEntity<BookingResponse> updateSnacks(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSnacksRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(bookingService.updateSnacks(id, request, principal.getId()));
    }

    @PostMapping("/{id}/confirm")
    @Operation(summary = "Confirm a pending booking with payment")
    public ResponseEntity<BookingResponse> confirmBooking(
            @PathVariable Long id,
            @Valid @RequestBody ConfirmBookingRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(bookingService.confirmBooking(id, request, principal.getId()));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a pending or confirmed booking and release seats")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        return ResponseEntity.ok(bookingService.cancelBooking(id, principal.getId(), isAdmin));
    }

    @GetMapping("/my")
    @Operation(summary = "List bookings for the authenticated user")
    public ResponseEntity<List<BookingResponse>> getMyBookings(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(bookingService.getUserBookings(principal.getId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get booking details by ID")
    public ResponseEntity<BookingResponse> getBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        return ResponseEntity.ok(bookingService.getBookingById(id, principal.getId(), isAdmin));
    }
}

