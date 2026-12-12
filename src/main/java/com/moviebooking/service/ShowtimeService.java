package com.moviebooking.service;

import com.moviebooking.dto.ShowtimeDtos.*;
import com.moviebooking.entity.Movie;
import com.moviebooking.entity.Screen;
import com.moviebooking.entity.Seat;
import com.moviebooking.entity.ShowSeat;
import com.moviebooking.entity.Showtime;
import com.moviebooking.entity.enums.SeatStatus;
import com.moviebooking.entity.enums.ShowFormat;
import com.moviebooking.entity.enums.ShowtimeStatus;
import com.moviebooking.exception.BusinessRuleException;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.repository.MovieRepository;
import com.moviebooking.repository.ScreenRepository;
import com.moviebooking.repository.SeatRepository;
import com.moviebooking.repository.ShowSeatRepository;
import com.moviebooking.repository.ShowtimeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ShowtimeService {

    private final ShowtimeRepository showtimeRepository;
    private final ShowSeatRepository showSeatRepository;
    private final MovieRepository movieRepository;
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;

    public ShowtimeService(ShowtimeRepository showtimeRepository,
                           ShowSeatRepository showSeatRepository,
                           MovieRepository movieRepository,
                           ScreenRepository screenRepository,
                           SeatRepository seatRepository) {
        this.showtimeRepository = showtimeRepository;
        this.showSeatRepository = showSeatRepository;
        this.movieRepository = movieRepository;
        this.screenRepository = screenRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    public List<ShowtimeResponse> getUpcomingShowtimes(Long movieId, Long theaterId, String city,
                                                       ShowFormat format, LocalDate date) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime fromTime = date != null ? date.atStartOfDay() : now;
        if (fromTime.isBefore(now)) {
            fromTime = now;
        }
        LocalDateTime toTime = date != null ? date.plusDays(1).atStartOfDay() : null;

        List<Showtime> showtimes = showtimeRepository.findUpcomingShowtimes(
                ShowtimeStatus.SCHEDULED,
                fromTime,
                toTime,
                movieId,
                theaterId,
                (city == null || city.isBlank()) ? null : city.trim(),
                format
        );

        return mapShowtimesWithAvailability(showtimes);
    }

    @Transactional(readOnly = true)
    public List<ShowtimeResponse> getAllShowtimesForAdmin() {
        return mapShowtimesWithAvailability(showtimeRepository.findAllWithDetailsOrderByDateDesc());
    }

    @Transactional(readOnly = true)
    public SeatMapResponse getSeatMap(Long showtimeId, Long currentUserId) {
        Showtime showtime = showtimeRepository.findByIdWithDetails(showtimeId)
                .orElseThrow(() -> new ResourceNotFoundException("Showtime not found with id: " + showtimeId));

        Instant now = Instant.now();
        List<ShowSeat> showSeats = showSeatRepository.findByShowtimeIdWithSeat(showtimeId);

        long availableCount = showSeats.stream().filter(ss -> ss.isAvailableAt(now)).count();
        ShowtimeResponse showtimeResponse = toShowtimeResponse(showtime, availableCount);

        List<ShowSeatResponse> seatResponses = showSeats.stream()
                .map(ss -> toShowSeatResponse(ss, currentUserId, now))
                .toList();

        return new SeatMapResponse(showtimeResponse, seatResponses);
    }

    @Transactional
    public ShowtimeResponse createShowtime(CreateShowtimeRequest request) {
        Movie movie = movieRepository.findById(request.movieId())
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: " + request.movieId()));
        if (!movie.isActive()) {
            throw new BusinessRuleException("Cannot schedule showtime for an inactive movie");
        }

        Screen screen = screenRepository.findById(request.screenId())
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found with id: " + request.screenId()));

        LocalDateTime startWindow = request.showDateTime().minusMinutes(movie.getDurationMinutes() + 30L);
        LocalDateTime endWindow = request.showDateTime().plusMinutes(movie.getDurationMinutes() + 30L);
        if (showtimeRepository.existsByScreenIdAndShowDateTimeBetweenAndStatus(
                screen.getId(), startWindow, endWindow, ShowtimeStatus.SCHEDULED)) {
            throw new BusinessRuleException("This screen already has an overlapping showtime scheduled");
        }

        Showtime showtime = new Showtime(movie, screen, request.showDateTime(), request.basePrice());
        showtime.setFormat(request.format() != null ? request.format() : ShowFormat.TWO_D);
        Showtime saved = showtimeRepository.save(showtime);

        List<Seat> screenSeats = seatRepository.findByScreenIdOrderByRowLabelAscSeatNumberAsc(screen.getId());
        List<ShowSeat> showSeats = screenSeats.stream()
                .map(seat -> {
                    BigDecimal price = request.basePrice()
                            .multiply(seat.getSeatType().getPriceMultiplier())
                            .setScale(2, RoundingMode.HALF_UP);
                    return new ShowSeat(saved, seat, price);
                })
                .toList();
        showSeatRepository.saveAll(showSeats);

        Showtime loaded = showtimeRepository.findByIdWithDetails(saved.getId()).orElse(saved);
        return toShowtimeResponse(loaded, showSeats.size());
    }

    @Transactional
    public ShowtimeResponse cancelShowtime(Long showtimeId) {
        Showtime showtime = showtimeRepository.findByIdWithDetails(showtimeId)
                .orElseThrow(() -> new ResourceNotFoundException("Showtime not found with id: " + showtimeId));
        showtime.setStatus(ShowtimeStatus.CANCELLED);
        showtimeRepository.save(showtime);
        return toShowtimeResponse(showtime, 0);
    }

    private List<ShowtimeResponse> mapShowtimesWithAvailability(List<Showtime> showtimes) {
        if (showtimes.isEmpty()) {
            return List.of();
        }
        List<Long> ids = showtimes.stream().map(Showtime::getId).toList();
        Map<Long, Long> availableByShowtime = new HashMap<>();
        for (Object[] row : showSeatRepository.countAvailableSeatsByShowtimeIds(ids, Instant.now())) {
            availableByShowtime.put((Long) row[0], (Long) row[1]);
        }

        return showtimes.stream()
                .map(st -> toShowtimeResponse(st, availableByShowtime.getOrDefault(st.getId(), 0L)))
                .toList();
    }

    public ShowtimeResponse toShowtimeResponse(Showtime st, long availableSeats) {
        Movie movie = st.getMovie();
        Screen screen = st.getScreen();
        ShowFormat fmt = st.getFormat() != null ? st.getFormat() : ShowFormat.TWO_D;
        return new ShowtimeResponse(
                st.getId(),
                movie.getId(),
                movie.getTitle(),
                movie.getCertification(),
                movie.getDurationMinutes(),
                screen.getTheater().getId(),
                screen.getTheater().getName(),
                screen.getTheater().getCity(),
                screen.getTheater().getAddress(),
                screen.getTheater().getAmenities(),
                screen.getId(),
                screen.getName(),
                st.getShowDateTime(),
                st.getBasePrice(),
                fmt,
                fmt.getLabel(),
                st.getStatus(),
                availableSeats,
                screen.getTotalSeats()
        );
    }

    private ShowSeatResponse toShowSeatResponse(ShowSeat ss, Long currentUserId, Instant now) {
        Seat seat = ss.getSeat();
        SeatStatus effectiveStatus = ss.isAvailableAt(now) ? SeatStatus.AVAILABLE : ss.getStatus();
        boolean lockedByCurrentUser = effectiveStatus == SeatStatus.LOCKED
                && currentUserId != null
                && currentUserId.equals(ss.getLockedByUserId());

        return new ShowSeatResponse(
                ss.getId(),
                seat.getSeatCode(),
                seat.getRowLabel(),
                seat.getSeatNumber(),
                seat.getSeatType(),
                effectiveStatus,
                ss.getPrice(),
                lockedByCurrentUser,
                effectiveStatus == SeatStatus.LOCKED ? ss.getLockExpiresAt() : null
        );
    }
}
