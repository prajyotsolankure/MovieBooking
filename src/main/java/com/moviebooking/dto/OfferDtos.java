package com.moviebooking.dto;

import com.moviebooking.entity.enums.DiscountType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class OfferDtos {
    private OfferDtos() {}

    public record CreatePromoCodeRequest(
            @NotBlank @Size(min = 3, max = 40) String code,
            @NotBlank @Size(max = 120) String title,
            @Size(max = 300) String description,
            @NotNull DiscountType discountType,
            @NotNull @DecimalMin("1.00") BigDecimal discountValue,
            @DecimalMin("0.00") BigDecimal maxDiscountAmount,
            @DecimalMin("0.00") BigDecimal minOrderAmount,
            @NotNull LocalDateTime validFrom,
            @NotNull LocalDateTime validUntil,
            @Min(1) Integer usageLimit
    ) {}

    public record PromoCodeResponse(
            Long id,
            String code,
            String title,
            String description,
            DiscountType discountType,
            BigDecimal discountValue,
            BigDecimal maxDiscountAmount,
            BigDecimal minOrderAmount,
            LocalDateTime validFrom,
            LocalDateTime validUntil,
            Integer usageLimit,
            Integer usedCount,
            boolean active
    ) {}

    public record ValidatePromoRequest(
            @NotBlank String code,
            @NotNull @DecimalMin("0.00") BigDecimal orderSubtotal
    ) {}

    public record ValidatePromoResponse(
            boolean valid,
            String code,
            String message,
            BigDecimal discountAmount
    ) {}
}

