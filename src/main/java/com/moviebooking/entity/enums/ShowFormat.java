package com.moviebooking.entity.enums;

public enum ShowFormat {
    TWO_D("2D"),
    THREE_D("3D"),
    IMAX("IMAX 2D"),
    FOUR_DX("4DX");

    private final String label;

    ShowFormat(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

