package com.moviebooking.config;

import com.moviebooking.entity.*;
import com.moviebooking.entity.enums.*;
import com.moviebooking.repository.*;
import com.moviebooking.service.TheaterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final MovieRepository movieRepository;
    private final TheaterRepository theaterRepository;
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;
    private final ShowtimeRepository showtimeRepository;
    private final ShowSeatRepository showSeatRepository;
    private final SnackItemRepository snackItemRepository;
    private final PromoCodeRepository promoCodeRepository;
    private final LiveEventRepository liveEventRepository;
    private final MovieReviewRepository movieReviewRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final TheaterService theaterService;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    public DataInitializer(UserRepository userRepository,
                           MovieRepository movieRepository,
                           TheaterRepository theaterRepository,
                           ScreenRepository screenRepository,
                           SeatRepository seatRepository,
                           ShowtimeRepository showtimeRepository,
                           ShowSeatRepository showSeatRepository,
                           SnackItemRepository snackItemRepository,
                           PromoCodeRepository promoCodeRepository,
                           LiveEventRepository liveEventRepository,
                           MovieReviewRepository movieReviewRepository,
                           WalletTransactionRepository walletTransactionRepository,
                           TheaterService theaterService,
                           PasswordEncoder passwordEncoder,
                           TransactionTemplate transactionTemplate) {
        this.userRepository = userRepository;
        this.movieRepository = movieRepository;
        this.theaterRepository = theaterRepository;
        this.screenRepository = screenRepository;
        this.seatRepository = seatRepository;
        this.showtimeRepository = showtimeRepository;
        this.showSeatRepository = showSeatRepository;
        this.snackItemRepository = snackItemRepository;
        this.promoCodeRepository = promoCodeRepository;
        this.liveEventRepository = liveEventRepository;
        this.movieReviewRepository = movieReviewRepository;
        this.walletTransactionRepository = walletTransactionRepository;
        this.theaterService = theaterService;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        log.info("Seeding BookMyShow clone catalog, theaters, events, snacks, and promos...");
        transactionTemplate.executeWithoutResult(status -> seedAll());
    }

    private void seedAll() {
        User admin = new User(
                "CineBook Admin",
                "admin@cinebook.com",
                passwordEncoder.encode("Admin@123"),
                "+91 98000 00001",
                Role.ADMIN
        );
        admin.setWalletBalance(BigDecimal.valueOf(5000.00));
        userRepository.save(admin);

        User demoUser = new User(
                "Aarav Sharma",
                "user@cinebook.com",
                passwordEncoder.encode("User@123"),
                "+91 98000 00002",
                Role.USER
        );
        demoUser.setWalletBalance(BigDecimal.valueOf(1500.00));
        userRepository.save(demoUser);
        walletTransactionRepository.save(new WalletTransaction(
                demoUser, WalletTxType.CREDIT, BigDecimal.valueOf(1500.00),
                BigDecimal.valueOf(1500.00), "Welcome CineBook Wallet Credit", "WLT-WELCOME"));

        List<Movie> nowShowing = List.of(
                createMovie("Orbital Horizon",
                        "When an interstellar relay loses contact near Saturn, a flight engineer must improvise a rescue trajectory before oxygen reserves run dry.",
                        "Sci-Fi", "English", 148, LocalDate.now().minusDays(10), 8.8, "UA",
                        "2D, IMAX, 3D", "Vikramaditya Rao, Elena Vance, Kenji Sato", "Christopher Nair", false),
                createMovie("The Silent Ledger",
                        "An investigative forensic auditor uncovers a decades-old financial conspiracy hidden inside a sleepy coastal port authority.",
                        "Thriller", "English", 126, LocalDate.now().minusDays(5), 8.4, "UA",
                        "2D", "Meera Deshmukh, Kabir Malhotra", "Zoya Sen", false),
                createMovie("Monsoon Raga",
                        "Two estranged classical musicians reunite in Mumbai during a stormy July week to save their mentor's historic auditorium.",
                        "Drama", "Hindi", 134, LocalDate.now().minusDays(18), 8.6, "U",
                        "2D", "Rohan Kulkarni, Ananya Iyer", "Imtiaz Verma", false),
                createMovie("Midnight Express 404",
                        "A rogue cybersecurity specialist boards an overnight bullet train only to discover every passenger's identity has been rewritten.",
                        "Action", "Hindi", 142, LocalDate.now().minusDays(3), 8.1, "UA",
                        "2D, 4DX, IMAX", "Arjun Khanna, Tara Kapoor, Dev Bedi", "Siddharth Bose", false),
                createMovie("Paper Lanterns",
                        "A young apprentice clockmaker in Kyoto discovers a hidden mechanical bird that unlocks memories of a forgotten festival.",
                        "Animation", "Japanese", 112, LocalDate.now().minusDays(12), 9.0, "U",
                        "2D, 3D", "Haruto Takahashi, Mei Lin", "Hayao Fujimoto", false),
                createMovie("Glass Meridian",
                        "Set inside a high-altitude observatory, a meteorologist races to decode an anomalous signal before the winter storm seals the ridge.",
                        "Mystery", "English", 129, LocalDate.now().minusDays(7), 8.3, "UA",
                        "2D, IMAX", "Nadia Roy, Arjun Sen", "Vikram Bhatt", false),
                createMovie("Vanguard: Zero Hour",
                        "An elite rescue squad races against a solar storm to evacuate an Arctic research station before communications collapse.",
                        "Action", "English", 138, LocalDate.now().plusDays(14), 8.9, "UA",
                        "IMAX, 3D, 4DX", "Ranveer Singhania, Maya Lin", "Kabir Khan", true),
                createMovie("Raag Desh Echoes",
                        "A historical musical drama chronicling three generations of theater artists in post-independence Kolkata.",
                        "Drama", "Hindi", 145, LocalDate.now().plusDays(21), 8.5, "U",
                        "2D", "Pankaj Tiwari, Radhika Sen", "Shoojit Menon", true)
        );
        List<Movie> movies = movieRepository.saveAll(nowShowing);

        // Seed sample reviews for top movies
        Movie m0 = movies.get(0);
        movieReviewRepository.save(new MovieReview(m0, demoUser, 9, "Visually breathtaking in IMAX with a gripping final act!"));
        m0.setReviewCount(1);
        movieRepository.save(m0);

        Theater t1 = createTheater("PVR ICON Luxe", "Mumbai", "Phoenix Palladium, Lower Parel, Mumbai",
                "IMAX, Dolby Atmos, Recliner, Gourmet F&B, M-Ticket");
        Theater t2 = createTheater("INOX Insignia", "Mumbai", "Jio World Drive, BKC, Mumbai",
                "4DX, Laser Projection, Valet, M-Ticket");
        Theater t3 = createTheater("PVR Orion Gold", "Bengaluru", "Brigade Gateway, Rajajinagar, Bengaluru",
                "IMAX, Dolby Atmos, Food Court, M-Ticket");
        Theater t4 = createTheater("Cinepolis Select", "Delhi NCR", "DLF Avenue, Saket, New Delhi",
                "4DX, Dolby 7.1, Wheelchair Access, M-Ticket");
        Theater t5 = createTheater("AMB Cinemas", "Hyderabad", "Gachibowli Road, Kondapur, Hyderabad",
                "Laser IMAX, Dolby Atmos, M-Ticket");

        Map<Long, List<Seat>> seatsByScreen = new HashMap<>();
        List<Screen> screens = List.of(
                createScreen(t1, "Screen 1 - IMAX", 7, 10, seatsByScreen),
                createScreen(t1, "Screen 2 - Dolby", 6, 10, seatsByScreen),
                createScreen(t2, "Audi 1 - 4DX", 6, 8, seatsByScreen),
                createScreen(t3, "Screen 1 - IMAX", 7, 10, seatsByScreen),
                createScreen(t4, "Screen 1 - 4DX", 6, 8, seatsByScreen),
                createScreen(t5, "Screen 1 - Laser", 6, 10, seatsByScreen)
        );

        LocalDate today = LocalDate.now();
        List<LocalTime> slots = List.of(
                LocalTime.of(10, 30),
                LocalTime.of(14, 15),
                LocalTime.of(18, 0),
                LocalTime.of(21, 30)
        );
        List<ShowFormat> formatCycle = List.of(ShowFormat.TWO_D, ShowFormat.IMAX, ShowFormat.THREE_D, ShowFormat.FOUR_DX);

        int showCount = 0;
        List<ShowSeat> allShowSeats = new ArrayList<>();
        List<Movie> activeNowShowing = movies.stream().filter(m -> !m.isComingSoon()).toList();
        for (int dayOffset = 0; dayOffset < 2; dayOffset++) {
            LocalDate date = today.plusDays(dayOffset);
            for (int mIdx = 0; mIdx < activeNowShowing.size(); mIdx++) {
                Movie movie = activeNowShowing.get(mIdx);
                Screen screen = screens.get((mIdx + dayOffset) % screens.size());
                LocalTime slot1 = slots.get((mIdx + dayOffset) % slots.size());
                LocalTime slot2 = slots.get((mIdx + dayOffset + 2) % slots.size());

                allShowSeats.addAll(createShowtime(movie, screen, LocalDateTime.of(date, slot1),
                        BigDecimal.valueOf(280), formatCycle.get(mIdx % formatCycle.size()),
                        mIdx == 0 && dayOffset == 1, seatsByScreen));
                showCount++;

                Screen altScreen = screens.get((mIdx + dayOffset + 2) % screens.size());
                allShowSeats.addAll(createShowtime(movie, altScreen, LocalDateTime.of(date, slot2),
                        BigDecimal.valueOf(340), ShowFormat.TWO_D, false, seatsByScreen));
                showCount++;
            }
        }
        showSeatRepository.saveAll(allShowSeats);

        // Seed F&B Snacks
        snackItemRepository.saveAll(List.of(
                new SnackItem("Salted Popcorn (Large)", "Freshly popped golden buttered popcorn",
                        SnackCategory.POPCORN, BigDecimal.valueOf(240), true, true),
                new SnackItem("Caramel & Cheese Mix", "Signature sweet & cheddar gourmet tub",
                        SnackCategory.POPCORN, BigDecimal.valueOf(290), true, true),
                new SnackItem("Classic Couple Combo", "1 Large Popcorn + 2 Regular Cold Beverages",
                        SnackCategory.COMBO, BigDecimal.valueOf(480), true, true),
                new SnackItem("Loaded Nachos & Salsa", "Crispy tortilla chips with warm jalapeno cheese dip",
                        SnackCategory.SNACK, BigDecimal.valueOf(220), true, true),
                new SnackItem("Iced Cold Coffee", "Chilled Belgian espresso blend (350ml)",
                        SnackCategory.BEVERAGE, BigDecimal.valueOf(180), true, true),
                new SnackItem("Peri-Peri Chicken Tenders", "Crispy spiced tenders with garlic mayo",
                        SnackCategory.SNACK, BigDecimal.valueOf(270), false, true)
        ));

        // Seed Promo Codes
        LocalDateTime now = LocalDateTime.now();
        promoCodeRepository.saveAll(List.of(
                new PromoCode("BMSFIRST", "Welcome Offer: 25% Off",
                        "Get 25% instant discount up to ₹150 on your ticket & snacks order",
                        DiscountType.PERCENTAGE, BigDecimal.valueOf(25), BigDecimal.valueOf(150),
                        BigDecimal.valueOf(200), now.minusDays(1), now.plusMonths(3), 500, true),
                new PromoCode("WEEKEND20", "Weekend Treat: 20% Off",
                        "Save 20% up to ₹120 on orders ₹400 or above",
                        DiscountType.PERCENTAGE, BigDecimal.valueOf(20), BigDecimal.valueOf(120),
                        BigDecimal.valueOf(400), now.minusDays(1), now.plusMonths(2), 500, true),
                new PromoCode("FLAT100", "Flat ₹100 Off",
                        "Flat ₹100 instant discount on group bookings above ₹500",
                        DiscountType.FLAT, BigDecimal.valueOf(100), null,
                        BigDecimal.valueOf(500), now.minusDays(1), now.plusMonths(2), 500, true)
        ));

        // Seed Live Events
        LiveEvent ev1 = new LiveEvent(
                "Arijit & Symphony Live Tour",
                "An unforgettable orchestral evening featuring chart-topping acoustic & symphonic hits under the stars.",
                EventCategory.CONCERT, "Mumbai", "Jio World Garden, BKC", "Arijit Ensemble",
                "Hindi", 150, LocalDateTime.now().plusDays(5).withHour(19).withMinute(30).withSecond(0).withNano(0));
        ev1.addTier(new EventTicketTier("Silver Fan Pit", BigDecimal.valueOf(1499), 250));
        ev1.addTier(new EventTicketTier("Gold Lounge", BigDecimal.valueOf(2999), 120));
        ev1.addTier(new EventTicketTier("VIP Platinum", BigDecimal.valueOf(5999), 40));

        LiveEvent ev2 = new LiveEvent(
                "Midnight Stand-Up Special",
                "90 minutes of brand-new observational comedy and crowd work recorded live.",
                EventCategory.COMEDY, "Bengaluru", "MLR Convention Centre, JP Nagar", "Zakir & Friends",
                "Hindi / English", 90, LocalDateTime.now().plusDays(3).withHour(20).withMinute(0).withSecond(0).withNano(0));
        ev2.addTier(new EventTicketTier("Standard Balcony", BigDecimal.valueOf(699), 150));
        ev2.addTier(new EventTicketTier("Front Row Arena", BigDecimal.valueOf(1299), 60));

        LiveEvent ev3 = new LiveEvent(
                "Premier T20 Night Clash",
                "High-voltage floodlit stadium cricket showdown with fan zone activities.",
                EventCategory.SPORTS, "Delhi NCR", "Arun Jaitley Stadium", "City Titans vs Royals",
                "English", 240, LocalDateTime.now().plusDays(7).withHour(19).withMinute(0).withSecond(0).withNano(0));
        ev3.addTier(new EventTicketTier("East Stand", BigDecimal.valueOf(999), 500));
        ev3.addTier(new EventTicketTier("Club Pavilion", BigDecimal.valueOf(3499), 100));

        LiveEvent ev4 = new LiveEvent(
                "The Glass Playhouse",
                "A critically acclaimed contemporary stage drama performed in intimate round staging.",
                EventCategory.THEATER, "Hyderabad", "Shilpakala Vedika, Madhapur", "Sutra Repertory",
                "English", 110, LocalDateTime.now().plusDays(4).withHour(18).withMinute(30).withSecond(0).withNano(0));
        ev4.addTier(new EventTicketTier("Classic", BigDecimal.valueOf(550), 120));
        ev4.addTier(new EventTicketTier("Royal Circle", BigDecimal.valueOf(1100), 50));

        liveEventRepository.saveAll(List.of(ev1, ev2, ev3, ev4));

        log.info("Seeded BookMyShow data: {} movies, 5 theaters, {} screens, {} showtimes, 4 live events, 6 snacks, 3 promos",
                movies.size(), screens.size(), showCount);
    }

    private Movie createMovie(String title, String description, String genre, String language,
                              int duration, LocalDate releaseDate, double rating, String cert,
                              String formats, String cast, String director, boolean comingSoon) {
        Movie m = new Movie(title, description, genre, language, duration,
                releaseDate, BigDecimal.valueOf(rating), cert, null, true);
        m.setFormats(formats);
        m.setCastMembers(cast);
        m.setDirector(director);
        m.setComingSoon(comingSoon);
        return m;
    }

    private Theater createTheater(String name, String city, String address, String amenities) {
        Theater t = new Theater(name, city, address);
        t.setAmenities(amenities);
        return theaterRepository.save(t);
    }

    private Screen createScreen(Theater theater, String name, int rows, int seatsPerRow,
                                Map<Long, List<Seat>> seatsByScreen) {
        Screen screen = screenRepository.save(new Screen(name, rows * seatsPerRow, theater));
        List<Seat> seats = seatRepository.saveAll(theaterService.buildSeatGrid(screen, rows, seatsPerRow));
        seatsByScreen.put(screen.getId(), seats);
        return screen;
    }

    private List<ShowSeat> createShowtime(Movie movie, Screen screen, LocalDateTime dateTime,
                                        BigDecimal basePrice, ShowFormat format, boolean markSampleBooked,
                                        Map<Long, List<Seat>> seatsByScreen) {
        LocalDateTime effectiveTime = dateTime.isAfter(LocalDateTime.now().plusMinutes(30))
                ? dateTime
                : LocalDateTime.now().plusDays(1).withHour(dateTime.getHour()).withMinute(dateTime.getMinute()).withSecond(0).withNano(0);

        Showtime showtime = new Showtime(movie, screen, effectiveTime, basePrice);
        showtime.setFormat(format);
        showtimeRepository.save(showtime);

        List<Seat> seats = seatsByScreen.get(screen.getId());
        List<ShowSeat> showSeats = new ArrayList<>(seats.size());
        for (Seat seat : seats) {
            BigDecimal price = basePrice.multiply(seat.getSeatType().getPriceMultiplier())
                    .setScale(2, RoundingMode.HALF_UP);
            ShowSeat ss = new ShowSeat(showtime, seat, price);
            if (markSampleBooked && seat.getSeatType() == SeatType.PREMIUM
                    && seat.getSeatNumber() >= 4 && seat.getSeatNumber() <= 6) {
                ss.markBooked();
            }
            showSeats.add(ss);
        }
        return showSeats;
    }
}
