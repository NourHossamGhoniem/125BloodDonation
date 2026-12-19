package com.bloodbank.repository;

import com.bloodbank.enums.AppointmentStatus;
import com.bloodbank.model.Appointment;
import com.bloodbank.model.DonationDrive;
import com.bloodbank.model.TimeSlot;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * AppointmentRepository - appointments and drives are stored in DataStore; opened blood bank slots are kept here.
 * Owner: Sama
 */
public class AppointmentRepository implements Repository<Appointment, Integer> {
    private static final AppointmentRepository INSTANCE = new AppointmentRepository();
    public static AppointmentRepository getInstance() { return INSTANCE; }

    private final List<TimeSlot> bankSlots = new ArrayList<>();

    private List<Appointment> appts() { return DataStore.getInstance().getAppointments(); }
    private List<DonationDrive> drives() { return DataStore.getInstance().getDonationDrives(); }

    public int nextAppointmentId() { return appts().stream().mapToInt(Appointment::getAppointmentId).max().orElse(0) + 1; }
    public int nextDriveId() { return drives().stream().mapToInt(DonationDrive::getDriveId).max().orElse(0) + 1; }

    // ---- appointments ----
    @Override public void save(Appointment a) { if (!appts().contains(a)) appts().add(a); }
    @Override public Optional<Appointment> findById(Integer id) { return appts().stream().filter(a -> a.getAppointmentId() == id).findFirst(); }
    @Override public List<Appointment> findAll() { return new ArrayList<>(appts()); }
    @Override public void delete(Integer id) { appts().removeIf(a -> a.getAppointmentId() == id); }

    public List<Appointment> findByDonor(int donorId) {
        List<Appointment> r = new ArrayList<>();
        for (Appointment a : appts()) if (a.getDonor().getUserId() == donorId) r.add(a);
        return r;
    }
    /** The donor's BOOKED appointment, if any (business rule: one active appointment per donor). */
    public Optional<Appointment> findActiveByDonor(int donorId) {
        return appts().stream().filter(a -> a.getDonor().getUserId() == donorId
                && a.getStatus() == AppointmentStatus.BOOKED).findFirst();
    }
    public List<Appointment> findByStatus(AppointmentStatus s) {
        List<Appointment> r = new ArrayList<>();
        for (Appointment a : appts()) if (a.getStatus() == s) r.add(a);
        return r;
    }
    /** BOOKED appointments at the same place and time (drive == null means the blood bank itself). */
    public int countBooked(int bankId, DonationDrive drive, LocalDateTime time) {
        int n = 0;
        for (Appointment a : appts())
            if (a.getStatus() == AppointmentStatus.BOOKED && a.getBloodBank().getBankId() == bankId
                    && a.getDrive() == drive && a.getDateTime().equals(time)) n++;
        return n;
    }
    public int countBookedAtDrive(DonationDrive drive) {
        int n = 0;
        for (Appointment a : appts()) if (a.getStatus() == AppointmentStatus.BOOKED && a.getDrive() == drive) n++;
        return n;
    }

    // ---- drives ----
    public void saveDrive(DonationDrive d) { if (!drives().contains(d)) drives().add(d); }
    public List<DonationDrive> findAllDrives() { return new ArrayList<>(drives()); }
    public List<DonationDrive> findDrivesByCity(String city) {
        List<DonationDrive> r = new ArrayList<>();
        for (DonationDrive d : drives()) if (d.getCity().equalsIgnoreCase(city)) r.add(d);
        return r;
    }

    // ---- slots opened by blood bank staff ----
    public void addBankSlot(TimeSlot s) { bankSlots.add(s); }
    public List<TimeSlot> findBankSlots(int bankId, LocalDate date) {
        List<TimeSlot> r = new ArrayList<>();
        for (TimeSlot s : bankSlots)
            if (s.getBankId() == bankId && s.getDateTime().toLocalDate().equals(date)) r.add(s);
        r.sort((x, y) -> x.getDateTime().compareTo(y.getDateTime()));
        return r;
    }
}
