package com.foodfinda.models;

public enum OrderStatus {
    PLACED, CONFIRMED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED;

    public OrderStatus next() {
        return switch (this) {
            case PLACED -> CONFIRMED;
            case CONFIRMED -> OUT_FOR_DELIVERY;
            case OUT_FOR_DELIVERY -> DELIVERED;
            case DELIVERED, CANCELLED -> this;
        };
    }
}
