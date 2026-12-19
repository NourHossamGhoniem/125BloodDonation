package com.bloodbank.model;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/** Sending the reserved units from the blood bank to the hospital. (Sara) */
public class Delivery {
    private static final AtomicInteger COUNTER = new AtomicInteger(1);

    private final int deliveryId;
    private final LocalDateTime dispatchTime;
    private LocalDateTime deliveryTime;
    private String status;

    public Delivery() {
        this.deliveryId = COUNTER.getAndIncrement();
        this.dispatchTime = LocalDateTime.now();
        this.status = "DISPATCHED";
    }

    public void markDelivered() {
        this.deliveryTime = LocalDateTime.now();
        this.status = "DELIVERED";
    }

    public int getDeliveryId() { return deliveryId; }
    public LocalDateTime getDispatchTime() { return dispatchTime; }
    public LocalDateTime getDeliveryTime() { return deliveryTime; }
    public String getStatus() { return status; }
}
