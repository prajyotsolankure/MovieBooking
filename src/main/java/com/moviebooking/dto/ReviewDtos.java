package com.moviebooking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class ReviewDtos {
    private ReviewDtos() {}

    public record CreateReviewRequest(
            @NotNull @Min(1) @Max(10) Integer rating,
            @Size(max = 500) String comment
    ) {}

    public record MovieReviewResponse(
            Long id,
            Long movieId,
            String userName,
            Integer rating,
            String comment,
            Instant createdAt
    ) {}
}

