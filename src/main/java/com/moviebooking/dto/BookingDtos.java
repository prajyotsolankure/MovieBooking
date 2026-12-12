package com.moviebooking.dto;

import com.moviebooking.entity.enums.BookingStatus;
import com.moviebooking.entity.enums.PaymentMethod;
import com.moviebooking.entity.enums.PaymentStatus;
import com.moviebooking.entity.enums.SeatType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class BookingDtos {
    private BookingDtos() {}

    public record LockSeatsRequest(
            @NotNull(message = "Showtime ID is required")
            Long showtimeId,

            @NotEmpty(message = "At least one seat must be selected")
            @Size(max = 10, message = "Maximum 10 seats can be booked per transaction")
            List<Long> showSeatIds
    ) {}

    public record SnackOrderItem(
            @NotNull Long snackItemId,
            @Min(1) int quantity
    ) {}

    public record UpdateSnacksRequest(
            @Valid List<SnackOrderItem> snacks
    ) {}

    public record ConfirmBookingRequest(
            @NotNull(message = "Payment method is required")
            PaymentMethod paymentMethod,

            @Size(max = 40)
            String promoCode,

            @Valid
            List<SnackOrderItem> snacks
    ) {
        public ConfirmBookingRequest(PaymentMethod paymentMethod) {
            this(paymentMethod, null, null);
        }
    }

    public record BookingSeatResponse(
            Long showSeatId,
            String seatCode,
            SeatType seatType,
            BigDecimal price
    ) {}

    public record BookingSnackResponse(
            Long snackItemId,
            String name,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal totalPrice
    ) {}

    public record PaymentResponse(
            String transactionId,
            PaymentMethod paymentMethod,
            BigDecimal amount,
            PaymentStatus status,
            Instant paidAt
    ) {}

    public record BookingResponse(
            Long id,
            String bookingReference,
            BookingStatus status,
            Long showtimeId,
            String movieTitle,
            String movieCertification,
            String showFormat,
            String theaterName,
            String city,
            String screenName,
            LocalDateTime showDateTime,
            BigDecimal subtotalAmount,
            BigDecimal snacksAmount,
            BigDecimal discountAmount,
            BigDecimal convenienceFee,
            BigDecimal gstAmount,
            BigDecimal totalAmount,
            String appliedPromoCode,
            BigDecimal refundAmount,
            String mTicketQrPayload,
            Instant createdAt,
            Instant expiresAt,
            Instant confirmedAt,
            Instant cancelledAt,
            List<BookingSeatResponse> seats,
            List<BookingSnackResponse> snacks,
            PaymentResponse payment
    ) {}
}

