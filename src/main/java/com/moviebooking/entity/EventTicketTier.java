package com.moviebooking.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "event_ticket_tiers")
public class EventTicketTier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "live_event_id", nullable = false)
    private LiveEvent liveEvent;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer totalCapacity;

    @Column(nullable = false)
    private Integer availableCapacity;

    @Version
    private Long version;

    public EventTicketTier() {}

    public EventTicketTier(String name, BigDecimal price, Integer totalCapacity) {
        this.name = name;
        this.price = price;
        this.totalCapacity = totalCapacity;
        this.availableCapacity = totalCapacity;
    }

    public Long getId() { return id; }
    public LiveEvent getLiveEvent() { return liveEvent; }
    public void setLiveEvent(LiveEvent liveEvent) { this.liveEvent = liveEvent; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getTotalCapacity() { return totalCapacity; }
    public void setTotalCapacity(Integer totalCapacity) { this.totalCapacity = totalCapacity; }
    public Integer getAvailableCapacity() { return availableCapacity; }
    public void setAvailableCapacity(Integer availableCapacity) { this.availableCapacity = availableCapacity; }
}

