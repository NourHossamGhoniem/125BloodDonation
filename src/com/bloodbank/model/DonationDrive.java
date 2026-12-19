package com.bloodbank.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * DonationDrive - a temporary collection event organised by a blood bank (UC-19).
 * Owner: Sama
 */
public class DonationDrive {
    private final int driveId;
    private final BloodBank bloodBank;
    private String location;
    private String city;
    private LocalDate date;
    private int capacity; // total donors the drive can take
    private final List<TimeSlot> slots = new ArrayList<>();

    public DonationDrive(int driveId, BloodBank bloodBank, String location, String city, LocalDate date, int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Drive capacity must be above zero.");
        this.driveId = driveId; this.bloodBank = bloodBank; this.location = location;
        this.city = city; this.date = date; this.capacity = capacity;
    }

    /** Adds a time slot on the drive's date. */
    public void addSlot(LocalTime time, int slotCapacity) {
        LocalDateTime dt = LocalDateTime.of(date, time);
        for (TimeSlot s : slots) if (s.getDateTime().equals(dt)) throw new IllegalArgumentException("Slot already exists.");
        slots.add(new TimeSlot(bloodBank.getBankId(), dt, slotCapacity));
    }

    public int getDriveId() { return driveId; }
    public BloodBank getBloodBank() { return bloodBank; }
    public String getLocation() { return location; }
    public String getCity() { return city; }
    public LocalDate getDate() { return date; }
    public int getCapacity() { return capacity; }
    public List<TimeSlot> getSlots() { return Collections.unmodifiableList(slots); }

    @Override public String toString() { return "Drive: " + location + " (" + city + ") on " + date; }
}
