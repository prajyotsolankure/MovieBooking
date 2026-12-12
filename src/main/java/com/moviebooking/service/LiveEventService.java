package com.moviebooking.service;

import com.moviebooking.dto.EventDtos.*;
import com.moviebooking.entity.EventBooking;
import com.moviebooking.entity.EventTicketTier;
import com.moviebooking.entity.LiveEvent;
import com.moviebooking.entity.User;
import com.moviebooking.entity.enums.BookingStatus;
import com.moviebooking.entity.enums.EventCategory;
import com.moviebooking.entity.enums.PaymentMethod;
import com.moviebooking.exception.BusinessRuleException;
import com.moviebooking.exception.ForbiddenOperationException;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.repository.EventBookingRepository;
import com.moviebooking.repository.EventTicketTierRepository;
import com.moviebooking.repository.LiveEventRepository;
import com.moviebooking.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class LiveEventService {

    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final LiveEventRepository eventRepository;
    private final EventTicketTierRepository tierRepository;
    private final EventBookingRepository eventBookingRepository;
    private final UserRepository userRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;

    public LiveEventService(LiveEventRepository eventRepository,
                            EventTicketTierRepository tierRepository,
                            EventBookingRepository eventBookingRepository,
                            UserRepository userRepository,
                            WalletService walletService,
                            NotificationService notificationService) {
        this.eventRepository = eventRepository;
        this.tierRepository = tierRepository;
        this.eventBookingRepository = eventBookingRepository;
        this.userRepository = userRepository;
        this.walletService = walletService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<LiveEventResponse> searchEvents(String city, EventCategory category, String search) {
        return eventRepository.searchUpcomingEvents(
                LocalDateTime.now(),
                (city == null || city.isBlank()) ? null : city.trim(),
                category,
                (search == null || search.isBlank()) ? null : search.trim()
        ).stream().map(this::toEventResponse).toList();
    }

    @Transactional(readOnly = true)
    public LiveEventResponse getEvent(Long id) {
        LiveEvent event = eventRepository.findByIdWithTiers(id)
                .orElseThrow(() -> new ResourceNotFoundException("Live event not found with id: " + id));
        return toEventResponse(event);
    }

    @Transactional
    public LiveEventResponse createEvent(CreateLiveEventRequest request) {
        LiveEvent event = new LiveEvent(
                request.title().trim(),
                request.description().trim(),
                request.category(),
                request.city().trim(),
                request.venue().trim(),
                request.artistOrHost().trim(),
                request.language().trim(),
                request.durationMinutes(),
                request.eventDateTime()
        );
        for (CreateEventTierRequest t : request.tiers()) {
            event.addTier(new EventTicketTier(t.name().trim(), t.price(), t.totalCapacity()));
        }
        return toEventResponse(eventRepository.save(event));
    }

    @Transactional
    public EventBookingResponse bookEventTier(Long userId, BookEventRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        EventTicketTier tier = tierRepository.findByIdForUpdate(request.tierId())
                .orElseThrow(() -> new ResourceNotFoundException("Ticket tier not found with id: " + request.tierId()));

        LiveEvent event = tier.getLiveEvent();
        if (!event.isActive() || event.getEventDateTime().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("This event is no longer open for booking");
        }
        if (tier.getAvailableCapacity() < request.quantity()) {
            throw new BusinessRuleException("Only " + tier.getAvailableCapacity()
                    + " tickets left in tier " + tier.getName());
        }

        tier.setAvailableCapacity(tier.getAvailableCapacity() - request.quantity());
        tierRepository.save(tier);

        BigDecimal totalAmount = tier.getPrice()
                .multiply(BigDecimal.valueOf(request.quantity()))
                .setScale(2, RoundingMode.HALF_UP);

        String ref = "EV-" + REF_DATE.format(Instant.now()) + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();

        if (request.paymentMethod() == PaymentMethod.WALLET) {
            walletService.debitForBooking(userId, totalAmount, ref);
        }

        EventBooking booking = new EventBooking();
        booking.setBookingReference(ref);
        booking.setUser(user);
        booking.setTier(tier);
        booking.setQuantity(request.quantity());
        booking.setTotalAmount(totalAmount);
        booking.setPaymentMethod(request.paymentMethod());
        booking.setTransactionId("ETX-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase());
        booking.setStatus(BookingStatus.CONFIRMED);

        EventBooking saved = eventBookingRepository.save(booking);

        notificationService.dispatchBookingConfirmed(
                user, ref, event.getTitle(),
                event.getVenue() + ", " + event.getCity(),
                request.quantity() + "x " + tier.getName(),
                totalAmount
        );

        return toEventBookingResponse(saved);
    }

    @Transactional
    public EventBookingResponse cancelEventBooking(Long bookingId, Long userId, boolean isAdmin) {
        EventBooking booking = eventBookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Event booking not found"));

        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("Not authorized to cancel this event booking");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("Event booking is already " + booking.getStatus());
        }

        EventTicketTier tier = tierRepository.findByIdForUpdate(booking.getTier().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Ticket tier not found"));
        tier.setAvailableCapacity(tier.getAvailableCapacity() + booking.getQuantity());
        tierRepository.save(tier);

        booking.setStatus(BookingStatus.CANCELLED);
        EventBooking saved = eventBookingRepository.save(booking);

        if (booking.getPaymentMethod() == PaymentMethod.WALLET) {
            walletService.creditRefund(booking.getUser().getId(), booking.getTotalAmount(), booking.getBookingReference());
        }

        notificationService.dispatchBookingCancelled(
                booking.getUser(),
                booking.getBookingReference(),
                tier.getLiveEvent().getTitle(),
                booking.getTotalAmount()
        );

        return toEventBookingResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EventBookingResponse> getUserEventBookings(Long userId) {
        return eventBookingRepository.findByUserIdWithDetails(userId).stream()
                .map(this::toEventBookingResponse)
                .toList();
    }

    private LiveEventResponse toEventResponse(LiveEvent e) {
        List<EventTierResponse> tiers = e.getTiers().stream()
                .sorted(Comparator.comparing(EventTicketTier::getPrice))
                .map(t -> new EventTierResponse(
                        t.getId(), t.getName(), t.getPrice(), t.getTotalCapacity(), t.getAvailableCapacity()))
                .toList();

        BigDecimal minPrice = tiers.stream()
                .map(EventTierResponse::price)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        return new LiveEventResponse(
                e.getId(), e.getTitle(), e.getDescription(), e.getCategory(),
                e.getCity(), e.getVenue(), e.getArtistOrHost(), e.getLanguage(),
                e.getDurationMinutes(), e.getEventDateTime(), minPrice, tiers
        );
    }

    private EventBookingResponse toEventBookingResponse(EventBooking eb) {
        EventTicketTier t = eb.getTier();
        LiveEvent e = t.getLiveEvent();
        String qrPayload = "BMS-EVT|" + eb.getBookingReference() + "|" + e.getTitle()
                + "|" + t.getName() + "x" + eb.getQuantity();

        return new EventBookingResponse(
                eb.getId(),
                eb.getBookingReference(),
                eb.getStatus(),
                e.getId(),
                e.getTitle(),
                e.getCategory(),
                e.getCity(),
                e.getVenue(),
                e.getEventDateTime(),
                t.getName(),
                eb.getQuantity(),
                eb.getTotalAmount(),
                eb.getPaymentMethod(),
                eb.getTransactionId(),
                qrPayload,
                eb.getCreatedAt()
        );
    }
}

