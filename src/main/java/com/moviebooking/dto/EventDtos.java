package com.moviebooking.dto;

import com.moviebooking.entity.enums.BookingStatus;
import com.moviebooking.entity.enums.EventCategory;
import com.moviebooking.entity.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class EventDtos {
    private EventDtos() {}

    public record CreateEventTierRequest(
            @NotBlank @Size(max = 60) String name,
            @NotNull @DecimalMin("1.00") BigDecimal price,
            @NotNull @Min(1) Integer totalCapacity
    ) {}

    public record CreateLiveEventRequest(
            @NotBlank @Size(max = 160) String title,
            @NotBlank @Size(max = 1000) String description,
            @NotNull EventCategory category,
            @NotBlank @Size(max = 60) String city,
            @NotBlank @Size(max = 150) String venue,
            @NotBlank @Size(max = 80) String artistOrHost,
            @NotBlank @Size(max = 40) String language,
            @NotNull @Min(15) @Max(600) Integer durationMinutes,
            @NotNull @Future LocalDateTime eventDateTime,
            @NotEmpty @Valid List<CreateEventTierRequest> tiers
    ) {}

    public record EventTierResponse(
            Long id,
            String name,
            BigDecimal price,
            Integer totalCapacity,
            Integer availableCapacity
    ) {}

    public record LiveEventResponse(
            Long id,
            String title,
            String description,
            EventCategory category,
            String city,
            String venue,
            String artistOrHost,
            String language,
            Integer durationMinutes,
            LocalDateTime eventDateTime,
            BigDecimal startingPrice,
            List<EventTierResponse> tiers
    ) {}

    public record BookEventRequest(
            @NotNull Long tierId,
            @NotNull @Min(1) @Max(10) Integer quantity,
            @NotNull PaymentMethod paymentMethod
    ) {}

    public record EventBookingResponse(
            Long id,
            String bookingReference,
            BookingStatus status,
            Long eventId,
            String eventTitle,
            EventCategory category,
            String city,
            String venue,
            LocalDateTime eventDateTime,
            String tierName,
            Integer quantity,
            BigDecimal totalAmount,
            PaymentMethod paymentMethod,
            String transactionId,
            String mTicketQrPayload,
            Instant createdAt
    ) {}
}

