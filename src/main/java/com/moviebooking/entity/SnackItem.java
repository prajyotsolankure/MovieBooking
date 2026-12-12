package com.moviebooking.entity;

import com.moviebooking.entity.enums.SnackCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "snack_items")
public class SnackItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 250)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SnackCategory category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private boolean vegetarian = true;

    @Column(nullable = false)
    private boolean available = true;

    public SnackItem() {}

    public SnackItem(String name, String description, SnackCategory category,
                     BigDecimal price, boolean vegetarian, boolean available) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.price = price;
        this.vegetarian = vegetarian;
        this.available = available;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public SnackCategory getCategory() { return category; }
    public void setCategory(SnackCategory category) { this.category = category; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public boolean isVegetarian() { return vegetarian; }
    public void setVegetarian(boolean vegetarian) { this.vegetarian = vegetarian; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}

