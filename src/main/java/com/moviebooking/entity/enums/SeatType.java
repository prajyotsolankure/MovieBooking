package com.moviebooking.entity.enums;

import java.math.BigDecimal;

public enum SeatType {
    REGULAR(BigDecimal.valueOf(1.0)),
    PREMIUM(BigDecimal.valueOf(1.35)),
    RECLINER(BigDecimal.valueOf(1.8));

    private final BigDecimal priceMultiplier;

    SeatType(BigDecimal priceMultiplier) {
        this.priceMultiplier = priceMultiplier;
    }

    public BigDecimal getPriceMultiplier() {
        return priceMultiplier;
    }
}

