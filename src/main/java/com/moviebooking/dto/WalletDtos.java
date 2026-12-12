package com.moviebooking.dto;

import com.moviebooking.entity.enums.NotificationChannel;
import com.moviebooking.entity.enums.WalletTxType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class WalletDtos {
    private WalletDtos() {}

    public record WalletTopUpRequest(
            @NotNull @DecimalMin("10.00") @DecimalMax("50000.00") BigDecimal amount
    ) {}

    public record WalletTransactionResponse(
            Long id,
            WalletTxType type,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String description,
            String referenceCode,
            Instant createdAt
    ) {}

    public record WalletSummaryResponse(
            BigDecimal balance,
            List<WalletTransactionResponse> transactions
    ) {}

    public record NotificationLogResponse(
            Long id,
            String bookingReference,
            NotificationChannel channel,
            String subject,
            String message,
            Instant sentAt
    ) {}
}

