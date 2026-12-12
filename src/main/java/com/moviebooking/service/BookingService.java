package com.moviebooking.service;

import com.moviebooking.dto.BookingDtos.*;
import com.moviebooking.entity.*;
import com.moviebooking.entity.enums.*;
import com.moviebooking.exception.BusinessRuleException;
import com.moviebooking.exception.ForbiddenOperationException;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.exception.SeatUnavailableException;
import com.moviebooking.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {

    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);
    private static final BigDecimal GST_RATE = BigDecimal.valueOf(0.18);

    private final BookingRepository bookingRepository;
    private final ShowtimeRepository showtimeRepository;
    private final ShowSeatRepository showSeatRepository;
    private final UserRepository userRepository;
    private final SnackItemRepository snackItemRepository;
    private final PromoOfferService promoOfferService;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final int seatLockMinutes;
    private final BigDecimal convenienceFeeRate;

    public BookingService(BookingRepository bookingRepository,
                          ShowtimeRepository showtimeRepository,
                          ShowSeatRepository showSeatRepository,
                          UserRepository userRepository,
                          SnackItemRepository snackItemRepository,
                          PromoOfferService promoOfferService,
                          WalletService walletService,
                          NotificationService notificationService,
                          @Value("${app.booking.seat-lock-minutes:5}") int seatLockMinutes,
                          @Value("${app.booking.convenience-fee-rate:0.05}") BigDecimal convenienceFeeRate) {
        this.bookingRepository = bookingRepository;
        this.showtimeRepository = showtimeRepository;
        this.showSeatRepository = showSeatRepository;
        this.userRepository = userRepository;
        this.snackItemRepository = snackItemRepository;
        this.promoOfferService = promoOfferService;
        this.walletService = walletService;
        this.notificationService = notificationService;
        this.seatLockMinutes = seatLockMinutes;
        this.convenienceFeeRate = convenienceFeeRate;
    }

    @Transactional
    public BookingResponse lockSeats(LockSeatsRequest request, Long userId) {
        List<Long> uniqueSeatIds = request.showSeatIds().stream().distinct().sorted().toList();
        if (uniqueSeatIds.isEmpty()) {
            throw new BusinessRuleException("At least one seat must be selected");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Showtime showtime = showtimeRepository.findByIdWithDetails(request.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException("Showtime not found with id: " + request.showtimeId()));

        if (showtime.getStatus() != ShowtimeStatus.SCHEDULED) {
            throw new BusinessRuleException("This showtime is no longer available for booking");
        }
        if (showtime.getShowDateTime().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Cannot book seats for a showtime that has already started");
        }

        List<ShowSeat> lockedCandidates = showSeatRepository
                .findByShowtimeIdAndIdsForUpdate(showtime.getId(), uniqueSeatIds);

        if (lockedCandidates.size() != uniqueSeatIds.size()) {
            throw new ResourceNotFoundException("One or more selected seats do not belong to this showtime");
        }

        Instant now = Instant.now();
        List<String> unavailableSeats = lockedCandidates.stream()
                .filter(ss -> !ss.isAvailableAt(now))
                .map(ss -> ss.getSeat().getSeatCode())
                .toList();

        if (!unavailableSeats.isEmpty()) {
            throw new SeatUnavailableException(
                    "Seats already reserved or booked: " + String.join(", ", unavailableSeats));
        }

        Instant expiresAt = now.plus(seatLockMinutes, ChronoUnit.MINUTES);
        BigDecimal subtotal = BigDecimal.ZERO;

        Booking booking = new Booking();
        booking.setBookingReference(generateReference(now));
        booking.setUser(user);
        booking.setShowtime(showtime);
        booking.setStatus(BookingStatus.PENDING);
        booking.setExpiresAt(expiresAt);

        for (ShowSeat showSeat : lockedCandidates) {
            showSeat.lockForUser(userId, expiresAt);
            subtotal = subtotal.add(showSeat.getPrice());
            booking.addBookingSeat(new BookingSeat(showSeat, showSeat.getPrice()));
        }

        booking.setSubtotalAmount(subtotal.setScale(2, RoundingMode.HALF_UP));
        booking.setSnacksAmount(BigDecimal.ZERO);
        booking.setDiscountAmount(BigDecimal.ZERO);
        recalculateTotals(booking);

        showSeatRepository.saveAll(lockedCandidates);
        Booking saved = bookingRepository.save(booking);
        return toBookingResponse(bookingRepository.findByIdWithDetails(saved.getId()).orElse(saved));
    }

    @Transactional
    public BookingResponse updateSnacks(Long bookingId, UpdateSnacksRequest request, Long userId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You are not authorized to modify this booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("Snacks can only be updated for pending bookings");
        }

        applySnacksToBooking(booking, request.snacks());
        recalculateTotals(booking);
        return toBookingResponse(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse confirmBooking(Long bookingId, ConfirmBookingRequest request, Long userId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You are not authorized to confirm this booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("Only pending bookings can be confirmed (current status: " + booking.getStatus() + ")");
        }

        Instant now = Instant.now();
        List<Long> seatIds = booking.getBookingSeats().stream()
                .map(bs -> bs.getShowSeat().getId())
                .sorted()
                .toList();

        List<ShowSeat> showSeats = showSeatRepository.findByShowtimeIdAndIdsForUpdate(
                booking.getShowtime().getId(), seatIds);

        if (booking.getExpiresAt() != null && booking.getExpiresAt().isBefore(now)) {
            expireBookingInternal(booking, showSeats);
            throw new BusinessRuleException("Seat reservation lock has expired. Please select seats again.");
        }

        for (ShowSeat ss : showSeats) {
            if (ss.getStatus() != SeatStatus.LOCKED || !userId.equals(ss.getLockedByUserId())) {
                throw new SeatUnavailableException("Seat " + ss.getSeat().getSeatCode() + " is no longer locked for your session");
            }
            ss.markBooked();
        }

        if (request.snacks() != null) {
            applySnacksToBooking(booking, request.snacks());
        }

        if (request.promoCode() != null && !request.promoCode().isBlank()) {
            BigDecimal grossOrder = booking.getSubtotalAmount().add(booking.getSnacksAmount());
            BigDecimal discount = promoOfferService.applyAndConsumePromo(request.promoCode(), grossOrder);
            booking.setDiscountAmount(discount);
            booking.setAppliedPromoCode(request.promoCode().trim().toUpperCase());
        } else {
            booking.setDiscountAmount(BigDecimal.ZERO);
            booking.setAppliedPromoCode(null);
        }

        recalculateTotals(booking);

        if (request.paymentMethod() == PaymentMethod.WALLET) {
            walletService.debitForBooking(userId, booking.getTotalAmount(), booking.getBookingReference());
        }

        Payment payment = new Payment(
                booking,
                "TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(),
                request.paymentMethod(),
                booking.getTotalAmount(),
                PaymentStatus.SUCCESS
        );

        booking.setPayment(payment);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setConfirmedAt(now);
        booking.setExpiresAt(null);

        showSeatRepository.saveAll(showSeats);
        Booking saved = bookingRepository.save(booking);

        String seatCodes = saved.getBookingSeats().stream()
                .map(bs -> bs.getShowSeat().getSeat().getSeatCode())
                .sorted()
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        Showtime st = saved.getShowtime();
        notificationService.dispatchBookingConfirmed(
                saved.getUser(),
                saved.getBookingReference(),
                st.getMovie().getTitle(),
                st.getScreen().getTheater().getName() + " (" + st.getScreen().getName() + ")",
                seatCodes,
                saved.getTotalAmount()
        );

        return toBookingResponse(saved);
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You are not authorized to cancel this booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("Booking cannot be cancelled in status: " + booking.getStatus());
        }
        LocalDateTime nowDt = LocalDateTime.now();
        if (!isAdmin && booking.getShowtime().getShowDateTime().isBefore(nowDt)) {
            throw new BusinessRuleException("Cannot cancel a booking after the showtime has started");
        }

        List<Long> seatIds = booking.getBookingSeats().stream()
                .map(bs -> bs.getShowSeat().getId())
                .sorted()
                .toList();

        List<ShowSeat> showSeats = showSeatRepository.findByShowtimeIdAndIdsForUpdate(
                booking.getShowtime().getId(), seatIds);

        for (ShowSeat ss : showSeats) {
            ss.release();
        }

        BigDecimal refund = BigDecimal.ZERO;
        if (booking.getStatus() == BookingStatus.CONFIRMED && booking.getPayment() != null) {
            boolean fullRefund = isAdmin || booking.getShowtime().getShowDateTime().isAfter(nowDt.plusHours(4));
            refund = fullRefund
                    ? booking.getTotalAmount()
                    : booking.getTotalAmount().multiply(BigDecimal.valueOf(0.75)).setScale(2, RoundingMode.HALF_UP);
            booking.getPayment().setStatus(PaymentStatus.REFUNDED);

            if (booking.getPayment().getPaymentMethod() == PaymentMethod.WALLET) {
                walletService.creditRefund(booking.getUser().getId(), refund, booking.getBookingReference());
            }
        }

        booking.setRefundAmount(refund);
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(Instant.now());
        booking.setExpiresAt(null);

        showSeatRepository.saveAll(showSeats);
        Booking saved = bookingRepository.save(booking);

        if (refund.compareTo(BigDecimal.ZERO) > 0) {
            notificationService.dispatchBookingCancelled(
                    saved.getUser(),
                    saved.getBookingReference(),
                    saved.getShowtime().getMovie().getTitle(),
                    refund
            );
        }

        return toBookingResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getUserBookings(Long userId) {
        return bookingRepository.findByUserIdWithDetails(userId).stream()
                .map(this::toBookingResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));
        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You are not authorized to view this booking");
        }
        return toBookingResponse(booking);
    }

    private void applySnacksToBooking(Booking booking, List<SnackOrderItem> items) {
        booking.getBookingSnacks().clear();
        BigDecimal snacksTotal = BigDecimal.ZERO;
        if (items != null) {
            for (SnackOrderItem item : items) {
                if (item.quantity() <= 0) continue;
                SnackItem snack = snackItemRepository.findById(item.snackItemId())
                        .orElseThrow(() -> new ResourceNotFoundException("Snack item not found: " + item.snackItemId()));
                if (!snack.isAvailable()) {
                    throw new BusinessRuleException("Snack item currently unavailable: " + snack.getName());
                }
                BookingSnack bs = new BookingSnack(snack, item.quantity(), snack.getPrice());
                booking.addBookingSnack(bs);
                snacksTotal = snacksTotal.add(bs.getTotalPrice());
            }
        }
        booking.setSnacksAmount(snacksTotal.setScale(2, RoundingMode.HALF_UP));
    }

    private void recalculateTotals(Booking booking) {
        BigDecimal ticketSubtotal = booking.getSubtotalAmount();
        BigDecimal snacks = booking.getSnacksAmount() != null ? booking.getSnacksAmount() : BigDecimal.ZERO;
        BigDecimal discount = booking.getDiscountAmount() != null ? booking.getDiscountAmount() : BigDecimal.ZERO;

        BigDecimal fee = ticketSubtotal.multiply(convenienceFeeRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal gst = fee.multiply(GST_RATE).setScale(2, RoundingMode.HALF_UP);

        BigDecimal netItems = ticketSubtotal.add(snacks).subtract(discount);
        if (netItems.compareTo(BigDecimal.ZERO) < 0) {
            netItems = BigDecimal.ZERO;
        }
        BigDecimal total = netItems.add(fee).add(gst).setScale(2, RoundingMode.HALF_UP);

        booking.setConvenienceFee(fee);
        booking.setGstAmount(gst);
        booking.setTotalAmount(total);
    }

    private void expireBookingInternal(Booking booking, List<ShowSeat> showSeats) {
        booking.setStatus(BookingStatus.EXPIRED);
        booking.setExpiresAt(null);
        for (ShowSeat ss : showSeats) {
            if (ss.getStatus() == SeatStatus.LOCKED && booking.getUser().getId().equals(ss.getLockedByUserId())) {
                ss.release();
            }
        }
        showSeatRepository.saveAll(showSeats);
        bookingRepository.save(booking);
    }

    private String generateReference(Instant now) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "CB-" + REF_DATE.format(now) + "-" + suffix;
    }

    public BookingResponse toBookingResponse(Booking b) {
        Showtime st = b.getShowtime();
        Movie m = st.getMovie();
        Screen sc = st.getScreen();
        Theater t = sc.getTheater();
        String showFormatLabel = (st.getFormat() != null ? st.getFormat() : ShowFormat.TWO_D).getLabel();

        List<BookingSeatResponse> seatResponses = b.getBookingSeats().stream()
                .map(bs -> new BookingSeatResponse(
                        bs.getShowSeat().getId(),
                        bs.getShowSeat().getSeat().getSeatCode(),
                        bs.getShowSeat().getSeat().getSeatType(),
                        bs.getPriceAtBooking()
                ))
                .sorted(Comparator.comparing(BookingSeatResponse::seatCode))
                .toList();

        List<BookingSnackResponse> snackResponses = b.getBookingSnacks().stream()
                .map(sn -> new BookingSnackResponse(
                        sn.getSnackItem().getId(),
                        sn.getSnackItem().getName(),
                        sn.getQuantity(),
                        sn.getUnitPrice(),
                        sn.getTotalPrice()
                ))
                .toList();

        PaymentResponse paymentResponse = null;
        if (b.getPayment() != null) {
            Payment p = b.getPayment();
            paymentResponse = new PaymentResponse(
                    p.getTransactionId(),
                    p.getPaymentMethod(),
                    p.getAmount(),
                    p.getStatus(),
                    p.getPaidAt()
            );
        }

        String qrPayload = null;
        if (b.getStatus() == BookingStatus.CONFIRMED) {
            String codes = seatResponses.stream().map(BookingSeatResponse::seatCode)
                    .reduce((a, c) -> a + "," + c).orElse("");
            qrPayload = "BMS-MTKT|" + b.getBookingReference() + "|" + m.getTitle()
                    + "|" + t.getName() + "|" + sc.getName() + "|" + codes;
        }

        return new BookingResponse(
                b.getId(),
                b.getBookingReference(),
                b.getStatus(),
                st.getId(),
                m.getTitle(),
                m.getCertification(),
                showFormatLabel,
                t.getName(),
                t.getCity(),
                sc.getName(),
                st.getShowDateTime(),
                b.getSubtotalAmount(),
                b.getSnacksAmount(),
                b.getDiscountAmount(),
                b.getConvenienceFee(),
                b.getGstAmount(),
                b.getTotalAmount(),
                b.getAppliedPromoCode(),
                b.getRefundAmount(),
                qrPayload,
                b.getCreatedAt(),
                b.getExpiresAt(),
                b.getConfirmedAt(),
                b.getCancelledAt(),
                seatResponses,
                snackResponses,
                paymentResponse
        );
    }
}
