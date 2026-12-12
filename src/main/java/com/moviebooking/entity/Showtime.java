package com.moviebooking.entity;

import com.moviebooking.entity.enums.ShowFormat;
import com.moviebooking.entity.enums.ShowtimeStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "showtimes", indexes = {
        @Index(name = "idx_showtime_movie_dt", columnList = "movie_id, showDateTime"),
        @Index(name = "idx_showtime_screen_dt", columnList = "screen_id, showDateTime")
})
public class Showtime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "screen_id", nullable = false)
    private Screen screen;

    @Column(nullable = false)
    private LocalDateTime showDateTime;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShowFormat format = ShowFormat.TWO_D;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShowtimeStatus status = ShowtimeStatus.SCHEDULED;

    @Version
    private Long version;

    public Showtime() {}

    public Showtime(Movie movie, Screen screen, LocalDateTime showDateTime, BigDecimal basePrice) {
        this.movie = movie;
        this.screen = screen;
        this.showDateTime = showDateTime;
        this.basePrice = basePrice;
        this.status = ShowtimeStatus.SCHEDULED;
    }

    public Long getId() { return id; }
    public Movie getMovie() { return movie; }
    public void setMovie(Movie movie) { this.movie = movie; }
    public Screen getScreen() { return screen; }
    public void setScreen(Screen screen) { this.screen = screen; }
    public LocalDateTime getShowDateTime() { return showDateTime; }
    public void setShowDateTime(LocalDateTime showDateTime) { this.showDateTime = showDateTime; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public ShowFormat getFormat() { return format; }
    public void setFormat(ShowFormat format) { this.format = format; }
    public ShowtimeStatus getStatus() { return status; }
    public void setStatus(ShowtimeStatus status) { this.status = status; }
    public Long getVersion() { return version; }
}

