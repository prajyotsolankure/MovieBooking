package com.moviebooking.service;

import com.moviebooking.dto.TheaterDtos.*;
import com.moviebooking.entity.Screen;
import com.moviebooking.entity.Seat;
import com.moviebooking.entity.Theater;
import com.moviebooking.entity.enums.SeatType;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.repository.ScreenRepository;
import com.moviebooking.repository.SeatRepository;
import com.moviebooking.repository.TheaterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TheaterService {

    private final TheaterRepository theaterRepository;
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;

    public TheaterService(TheaterRepository theaterRepository,
                          ScreenRepository screenRepository,
                          SeatRepository seatRepository) {
        this.theaterRepository = theaterRepository;
        this.screenRepository = screenRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    public List<TheaterResponse> getTheaters(String city) {
        List<Theater> theaters = (city == null || city.isBlank())
                ? theaterRepository.findAll()
                : theaterRepository.findByCityIgnoreCaseOrderByNameAsc(city.trim());

        return theaters.stream().map(this::toTheaterResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ScreenResponse> getAllScreens() {
        return screenRepository.findAllWithTheater().stream()
                .map(this::toScreenResponse)
                .toList();
    }

    @Transactional
    public TheaterResponse createTheater(CreateTheaterRequest request) {
        Theater theater = new Theater(
                request.name().trim(),
                request.city().trim(),
                request.address().trim()
        );
        if (request.amenities() != null && !request.amenities().isBlank()) {
            theater.setAmenities(request.amenities().trim());
        }
        return toTheaterResponse(theaterRepository.save(theater));
    }

    @Transactional
    public ScreenResponse createScreenWithSeats(Long theaterId, CreateScreenRequest request) {
        Theater theater = theaterRepository.findById(theaterId)
                .orElseThrow(() -> new ResourceNotFoundException("Theater not found with id: " + theaterId));

        int totalSeats = request.rows() * request.seatsPerRow();
        Screen screen = new Screen(request.name().trim(), totalSeats, theater);
        Screen savedScreen = screenRepository.save(screen);

        List<Seat> seats = buildSeatGrid(savedScreen, request.rows(), request.seatsPerRow());
        seatRepository.saveAll(seats);

        return toScreenResponse(savedScreen);
    }

    public List<Seat> buildSeatGrid(Screen screen, int rows, int seatsPerRow) {
        List<Seat> seats = new ArrayList<>(rows * seatsPerRow);
        for (int r = 0; r < rows; r++) {
            String rowLabel = String.valueOf((char) ('A' + r));
            SeatType seatType = resolveSeatType(r, rows);
            for (int num = 1; num <= seatsPerRow; num++) {
                seats.add(new Seat(screen, rowLabel, num, seatType));
            }
        }
        return seats;
    }

    private SeatType resolveSeatType(int rowIndex, int totalRows) {
        if (totalRows >= 6 && rowIndex >= totalRows - 2) {
            return SeatType.RECLINER;
        }
        if (rowIndex >= totalRows / 2) {
            return SeatType.PREMIUM;
        }
        return SeatType.REGULAR;
    }

    private TheaterResponse toTheaterResponse(Theater theater) {
        List<ScreenResponse> screenResponses = screenRepository.findByTheaterIdWithTheater(theater.getId())
                .stream()
                .map(this::toScreenResponse)
                .toList();
        return new TheaterResponse(
                theater.getId(),
                theater.getName(),
                theater.getCity(),
                theater.getAddress(),
                theater.getAmenities(),
                screenResponses
        );
    }

    private ScreenResponse toScreenResponse(Screen screen) {
        Theater theater = screen.getTheater();
        return new ScreenResponse(
                screen.getId(),
                screen.getName(),
                screen.getTotalSeats(),
                theater.getId(),
                theater.getName(),
                theater.getCity()
        );
    }
}

