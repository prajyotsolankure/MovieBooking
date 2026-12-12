package com.moviebooking.dto;

import java.math.BigDecimal;

public final class AdminDtos {
    private AdminDtos() {}

    public record AdminStatsResponse(
            long activeMovies,
            long totalTheaters,
            long totalShowtimes,
            long confirmedBookings,
            long pendingBookings,
            BigDecimal totalRevenue,
            long activeEvents,
            long confirmedEventBookings,
            BigDecimal eventRevenue,
            long activePromoCodes,
            long bookedSeats,
            long totalShowSeats,
            double occupancyPercentage
    ) {}
}

