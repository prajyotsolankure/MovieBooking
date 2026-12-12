package com.moviebooking.entity;

import com.moviebooking.entity.enums.EventCategory;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "live_events", indexes = {
        @Index(name = "idx_event_city_dt", columnList = "city, eventDateTime")
})
public class LiveEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventCategory category;

    @Column(nullable = false, length = 60)
    private String city;

    @Column(nullable = false, length = 150)
    private String venue;

    @Column(nullable = false, length = 80)
    private String artistOrHost;

    @Column(nullable = false, length = 40)
    private String language;

    @Column(nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false)
    private LocalDateTime eventDateTime;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "liveEvent", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EventTicketTier> tiers = new ArrayList<>();

    public LiveEvent() {}

    public LiveEvent(String title, String description, EventCategory category, String city,
                     String venue, String artistOrHost, String language,
                     Integer durationMinutes, LocalDateTime eventDateTime) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.city = city;
        this.venue = venue;
        this.artistOrHost = artistOrHost;
        this.language = language;
        this.durationMinutes = durationMinutes;
        this.eventDateTime = eventDateTime;
        this.active = true;
    }

    public void addTier(EventTicketTier tier) {
        tiers.add(tier);
        tier.setLiveEvent(this);
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public EventCategory getCategory() { return category; }
    public void setCategory(EventCategory category) { this.category = category; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }
    public String getArtistOrHost() { return artistOrHost; }
    public void setArtistOrHost(String artistOrHost) { this.artistOrHost = artistOrHost; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public LocalDateTime getEventDateTime() { return eventDateTime; }
    public void setEventDateTime(LocalDateTime eventDateTime) { this.eventDateTime = eventDateTime; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public List<EventTicketTier> getTiers() { return tiers; }
}

