package com.moviebooking.scheduler;

import com.moviebooking.entity.Booking;
import com.moviebooking.entity.enums.BookingStatus;
import com.moviebooking.entity.enums.SeatStatus;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.ShowSeatRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class SeatLockCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(SeatLockCleanupScheduler.class);

    private final BookingRepository bookingRepository;
    private final ShowSeatRepository showSeatRepository;

    public SeatLockCleanupScheduler(BookingRepository bookingRepository,
                                    ShowSeatRepository showSeatRepository) {
        this.bookingRepository = bookingRepository;
        this.showSeatRepository = showSeatRepository;
    }

    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void releaseExpiredLocksAndBookings() {
        Instant now = Instant.now();

        List<Booking> expiredBookings = bookingRepository
                .findExpiredPendingBookings(BookingStatus.PENDING, now);
        if (!expiredBookings.isEmpty()) {
            for (Booking booking : expiredBookings) {
                booking.setStatus(BookingStatus.EXPIRED);
                booking.setExpiresAt(null);
            }
            bookingRepository.saveAll(expiredBookings);
        }

        int releasedSeats = showSeatRepository.releaseExpiredLocks(
                SeatStatus.AVAILABLE, SeatStatus.LOCKED, now);

        if (!expiredBookings.isEmpty() || releasedSeats > 0) {
            log.info("Expired {} pending bookings and released {} expired seat locks",
                    expiredBookings.size(), releasedSeats);
        }
    }
}

