package com.moviebooking.dto;

import com.moviebooking.entity.enums.SnackCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class SnackDtos {
    private SnackDtos() {}

    public record CreateSnackRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 250) String description,
            @NotNull SnackCategory category,
            @NotNull @DecimalMin("1.00") BigDecimal price,
            boolean vegetarian
    ) {}

    public record SnackItemResponse(
            Long id,
            String name,
            String description,
            SnackCategory category,
            BigDecimal price,
            boolean vegetarian,
            boolean available
    ) {}
}

