package com.bloodbank.model;

import com.bloodbank.enums.AppointmentStatus;

import java.time.LocalDateTime;

/**
 * Appointment - a donor's booked time at a blood bank or a donation drive (UC-07, UC-08).
 * Owner: Sama
 */
public class Appointment {
    private final int appointmentId;
    private LocalDateTime dateTime;
    private AppointmentStatus status = AppointmentStatus.BOOKED;
    private final Donor donor;
    private BloodBank bloodBank;
    private DonationDrive drive;      // null when booked directly at the blood bank
    private final boolean urgent;     // true when created from an accepted emergency alert
    private boolean reminderSent = false;

    public Appointment(int appointmentId, LocalDateTime dateTime, Donor donor, BloodBank bloodBank,
                       DonationDrive drive, boolean urgent) {
        this.appointmentId = appointmentId; this.dateTime = dateTime; this.donor = donor;
        this.bloodBank = bloodBank; this.drive = drive; this.urgent = urgent;
    }

    private void requireBooked(String action) {
        if (status != AppointmentStatus.BOOKED)
            throw new IllegalStateException("Cannot " + action + " an appointment that is " + status + ".");
    }

    /** BOOKED -> CANCELLED */
    public void cancel() { requireBooked("cancel"); status = AppointmentStatus.CANCELLED; }

    /** Moves a BOOKED appointment to a new time (and possibly a new place). */
    public void reschedule(LocalDateTime newTime, BloodBank newBank, DonationDrive newDrive) {
        requireBooked("reschedule");
        this.dateTime = newTime; this.bloodBank = newBank; this.drive = newDrive; this.reminderSent = false;
    }

    /** BOOKED -> COMPLETED or NO_SHOW (blood bank staff / Kareem's donation flow). */
    public void markAttendance(AppointmentStatus result) {
        if (result != AppointmentStatus.COMPLETED && result != AppointmentStatus.NO_SHOW)
            throw new IllegalArgumentException("Attendance must be COMPLETED or NO_SHOW.");
        requireBooked("mark");
        status = result;
    }

    public void markReminderSent() { reminderSent = true; }

    public int getAppointmentId() { return appointmentId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public AppointmentStatus getStatus() { return status; }
    public Donor getDonor() { return donor; }
    public BloodBank getBloodBank() { return bloodBank; }
    public DonationDrive getDrive() { return drive; }
    public boolean isUrgent() { return urgent; }
    public boolean isReminderSent() { return reminderSent; }
    public String getPlaceName() { return drive != null ? drive.getLocation() + " (drive)" : bloodBank.getName(); }
}
