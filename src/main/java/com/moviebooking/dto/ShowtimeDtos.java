package com.moviebooking.dto;

import com.moviebooking.entity.enums.SeatStatus;
import com.moviebooking.entity.enums.SeatType;
import com.moviebooking.entity.enums.ShowFormat;
import com.moviebooking.entity.enums.ShowtimeStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class ShowtimeDtos {
    private ShowtimeDtos() {}

    public record CreateShowtimeRequest(
            @NotNull(message = "Movie ID is required")
            Long movieId,

            @NotNull(message = "Screen ID is required")
            Long screenId,

            @NotNull(message = "Show date and time is required")
            @Future(message = "Showtime must be in the future")
            LocalDateTime showDateTime,

            @NotNull(message = "Base price is required")
            @DecimalMin(value = "1.00", message = "Base price must be at least 1.00")
            BigDecimal basePrice,

            ShowFormat format
    ) {
        public CreateShowtimeRequest(Long movieId, Long screenId, LocalDateTime showDateTime, BigDecimal basePrice) {
            this(movieId, screenId, showDateTime, basePrice, ShowFormat.TWO_D);
        }
    }

    public record ShowtimeResponse(
            Long id,
            Long movieId,
            String movieTitle,
            String movieCertification,
            Integer durationMinutes,
            Long theaterId,
            String theaterName,
            String city,
            String theaterAddress,
            String theaterAmenities,
            Long screenId,
            String screenName,
            LocalDateTime showDateTime,
            BigDecimal basePrice,
            ShowFormat format,
            String formatLabel,
            ShowtimeStatus status,
            long availableSeats,
            int totalSeats
    ) {}

    public record ShowSeatResponse(
            Long id,
            String seatCode,
            String rowLabel,
            Integer seatNumber,
            SeatType seatType,
            SeatStatus effectiveStatus,
            BigDecimal price,
            boolean lockedByCurrentUser,
            Instant lockExpiresAt
    ) {}

    public record SeatMapResponse(
            ShowtimeResponse showtime,
            List<ShowSeatResponse> seats
    ) {}
}

