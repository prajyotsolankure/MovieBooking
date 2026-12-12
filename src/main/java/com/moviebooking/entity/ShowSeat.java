package com.moviebooking.entity;

import com.moviebooking.entity.enums.SeatStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "show_seats",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_showseat_showtime_seat", columnNames = {"showtime_id", "seat_id"})
        },
        indexes = {
                @Index(name = "idx_showseat_status_exp", columnList = "status, lockExpiresAt"),
                @Index(name = "idx_showseat_showtime", columnList = "showtime_id")
        })
public class ShowSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "showtime_id", nullable = false)
    private Showtime showtime;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SeatStatus status = SeatStatus.AVAILABLE;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    private Long lockedByUserId;

    private Instant lockExpiresAt;

    @Version
    private Long version;

    public ShowSeat() {}

    public ShowSeat(Showtime showtime, Seat seat, BigDecimal price) {
        this.showtime = showtime;
        this.seat = seat;
        this.price = price;
        this.status = SeatStatus.AVAILABLE;
    }

    public boolean isAvailableAt(Instant now) {
        if (this.status == SeatStatus.AVAILABLE) {
            return true;
        }
        return this.status == SeatStatus.LOCKED
                && this.lockExpiresAt != null
                && this.lockExpiresAt.isBefore(now);
    }

    public void lockForUser(Long userId, Instant expiresAt) {
        this.status = SeatStatus.LOCKED;
        this.lockedByUserId = userId;
        this.lockExpiresAt = expiresAt;
    }

    public void markBooked() {
        this.status = SeatStatus.BOOKED;
        this.lockExpiresAt = null;
    }

    public void release() {
        this.status = SeatStatus.AVAILABLE;
        this.lockedByUserId = null;
        this.lockExpiresAt = null;
    }

    public Long getId() { return id; }
    public Showtime getShowtime() { return showtime; }
    public void setShowtime(Showtime showtime) { this.showtime = showtime; }
    public Seat getSeat() { return seat; }
    public void setSeat(Seat seat) { this.seat = seat; }
    public SeatStatus getStatus() { return status; }
    public void setStatus(SeatStatus status) { this.status = status; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Long getLockedByUserId() { return lockedByUserId; }
    public void setLockedByUserId(Long lockedByUserId) { this.lockedByUserId = lockedByUserId; }
    public Instant getLockExpiresAt() { return lockExpiresAt; }
    public void setLockExpiresAt(Instant lockExpiresAt) { this.lockExpiresAt = lockExpiresAt; }
    public Long getVersion() { return version; }
}

