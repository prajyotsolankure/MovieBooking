package com.moviebooking.service;

import com.moviebooking.dto.AdminDtos.AdminStatsResponse;
import com.moviebooking.entity.enums.BookingStatus;
import com.moviebooking.entity.enums.SeatStatus;
import com.moviebooking.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AdminService {

    private final MovieRepository movieRepository;
    private final TheaterRepository theaterRepository;
    private final ShowtimeRepository showtimeRepository;
    private final BookingRepository bookingRepository;
    private final ShowSeatRepository showSeatRepository;
    private final LiveEventRepository liveEventRepository;
    private final EventBookingRepository eventBookingRepository;
    private final PromoCodeRepository promoCodeRepository;

    public AdminService(MovieRepository movieRepository,
                        TheaterRepository theaterRepository,
                        ShowtimeRepository showtimeRepository,
                        BookingRepository bookingRepository,
                        ShowSeatRepository showSeatRepository,
                        LiveEventRepository liveEventRepository,
                        EventBookingRepository eventBookingRepository,
                        PromoCodeRepository promoCodeRepository) {
        this.movieRepository = movieRepository;
        this.theaterRepository = theaterRepository;
        this.showtimeRepository = showtimeRepository;
        this.bookingRepository = bookingRepository;
        this.showSeatRepository = showSeatRepository;
        this.liveEventRepository = liveEventRepository;
        this.eventBookingRepository = eventBookingRepository;
        this.promoCodeRepository = promoCodeRepository;
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        long activeMovies = movieRepository.countByActiveTrue();
        long totalTheaters = theaterRepository.count();
        long totalShowtimes = showtimeRepository.count();
        long confirmedBookings = bookingRepository.countByStatus(BookingStatus.CONFIRMED);
        long pendingBookings = bookingRepository.countByStatus(BookingStatus.PENDING);
        BigDecimal totalRevenue = bookingRepository.sumTotalAmountByStatus(BookingStatus.CONFIRMED);
        long activeEvents = liveEventRepository.count();
        long confirmedEventBookings = eventBookingRepository.countByStatus(BookingStatus.CONFIRMED);
        BigDecimal eventRevenue = eventBookingRepository.sumTotalAmountByStatus(BookingStatus.CONFIRMED);
        long activePromoCodes = promoCodeRepository.count();
        long bookedSeats = showSeatRepository.countByStatus(SeatStatus.BOOKED);
        long totalShowSeats = showSeatRepository.count();
        double occupancy = totalShowSeats > 0
                ? Math.round((bookedSeats * 10000.0) / totalShowSeats) / 100.0
                : 0.0;

        return new AdminStatsResponse(
                activeMovies,
                totalTheaters,
                totalShowtimes,
                confirmedBookings,
                pendingBookings,
                totalRevenue,
                activeEvents,
                confirmedEventBookings,
                eventRevenue,
                activePromoCodes,
                bookedSeats,
                totalShowSeats,
                occupancy
        );
    }
}
