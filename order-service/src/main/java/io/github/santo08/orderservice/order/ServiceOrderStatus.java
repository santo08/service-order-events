package io.github.santo08.orderservice.order;

public enum ServiceOrderStatus {
    REQUESTED, COMPLETED, CANCELLED;

    public boolean isOpen() {
        return this == REQUESTED;
    }
}
