package com.moviebooking.entity;

import com.moviebooking.entity.enums.NotificationChannel;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notification_logs", indexes = {
        @Index(name = "idx_notif_user_dt", columnList = "user_id, sentAt")
})
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(length = 40)
    private String bookingReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(nullable = false, length = 150)
    private String subject;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false, updatable = false)
    private Instant sentAt;

    public NotificationLog() {}

    public NotificationLog(User user, String bookingReference, NotificationChannel channel,
                           String subject, String message) {
        this.user = user;
        this.bookingReference = bookingReference;
        this.channel = channel;
        this.subject = subject;
        this.message = message;
    }

    @PrePersist
    void onCreate() {
        if (sentAt == null) sentAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getBookingReference() { return bookingReference; }
    public NotificationChannel getChannel() { return channel; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public Instant getSentAt() { return sentAt; }
}

