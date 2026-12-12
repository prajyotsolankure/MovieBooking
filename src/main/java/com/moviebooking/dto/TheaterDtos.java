package com.moviebooking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class TheaterDtos {
    private TheaterDtos() {}

    public record CreateTheaterRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 60) String city,
            @NotBlank @Size(max = 255) String address,
            @Size(max = 255) String amenities
    ) {
        public CreateTheaterRequest(String name, String city, String address) {
            this(name, city, address, "M-Ticket, Food Court, Dolby Sound");
        }
    }

    public record CreateScreenRequest(
            @NotBlank @Size(max = 60) String name,
            @Min(1) @Max(20) int rows,
            @Min(4) @Max(30) int seatsPerRow
    ) {}

    public record ScreenResponse(
            Long id,
            String name,
            Integer totalSeats,
            Long theaterId,
            String theaterName,
            String city
    ) {}

    public record TheaterResponse(
            Long id,
            String name,
            String city,
            String address,
            String amenities,
            List<ScreenResponse> screens
    ) {}
}

