package com.bloodbank.model;

import java.time.LocalDateTime;

/**
 * TimeSlot - a bookable time at a blood bank or inside a donation drive.
 * Owner: Sama
 */
public class TimeSlot {
    private final int bankId;
    private final LocalDateTime dateTime;
    private final int capacity;

    public TimeSlot(int bankId, LocalDateTime dateTime, int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Slot capacity must be above zero.");
        this.bankId = bankId; this.dateTime = dateTime; this.capacity = capacity;
    }
    public int getBankId() { return bankId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public int getCapacity() { return capacity; }
    @Override public String toString() { return dateTime.toLocalTime() + " (capacity " + capacity + ")"; }
}
