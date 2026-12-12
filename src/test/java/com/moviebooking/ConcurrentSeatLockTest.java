package com.moviebooking;

import com.moviebooking.dto.BookingDtos.LockSeatsRequest;
import com.moviebooking.dto.MovieDtos.MovieRequest;
import com.moviebooking.dto.ShowtimeDtos.CreateShowtimeRequest;
import com.moviebooking.dto.ShowtimeDtos.SeatMapResponse;
import com.moviebooking.dto.TheaterDtos.CreateScreenRequest;
import com.moviebooking.dto.TheaterDtos.CreateTheaterRequest;
import com.moviebooking.entity.User;
import com.moviebooking.entity.enums.Role;
import com.moviebooking.repository.UserRepository;
import com.moviebooking.service.BookingService;
import com.moviebooking.service.MovieService;
import com.moviebooking.service.ShowtimeService;
import com.moviebooking.service.TheaterService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ConcurrentSeatLockTest {

    @Autowired private UserRepository userRepository;
    @Autowired private MovieService movieService;
    @Autowired private TheaterService theaterService;
    @Autowired private ShowtimeService showtimeService;
    @Autowired private BookingService bookingService;

    @Test
    void onlyOneConcurrentUserCanLockSameSeat() throws Exception {
        int threads = 8;
        List<Long> userIds = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            User u = userRepository.save(new User(
                    "Concurrent User " + i,
                    "conc-" + System.nanoTime() + "-" + i + "@test.com",
                    "hash",
                    null,
                    Role.USER
            ));
            userIds.add(u.getId());
        }

        var movie = movieService.createMovie(new MovieRequest(
                "Concurrency Test Movie", "Testing pessimistic locking",
                "Action", "English", 110, LocalDate.now(), BigDecimal.valueOf(8.0), "UA", null, true));
        var theater = theaterService.createTheater(new CreateTheaterRequest("Conc Theater", "Delhi", "CP"));
        var screen = theaterService.createScreenWithSeats(theater.id(), new CreateScreenRequest("Audi 1", 2, 4));
        var showtime = showtimeService.createShowtime(new CreateShowtimeRequest(
                movie.id(), screen.id(), LocalDateTime.now().plusDays(2), BigDecimal.valueOf(250)));

        SeatMapResponse seatMap = showtimeService.getSeatMap(showtime.id(), null);
        Long targetSeatId = seatMap.seats().getFirst().id();

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            final Long uid = userIds.get(i);
            futures.add(pool.submit(() -> {
                startGate.await();
                try {
                    bookingService.lockSeats(new LockSeatsRequest(showtime.id(), List.of(targetSeatId)), uid);
                    successCount.incrementAndGet();
                } catch (Exception ex) {
                    failureCount.incrementAndGet();
                }
                return null;
            }));
        }

        startGate.countDown();
        for (Future<?> f : futures) {
            f.get(15, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failureCount.get()).isEqualTo(threads - 1);
    }
}

