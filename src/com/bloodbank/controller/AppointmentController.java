package com.bloodbank.controller;

import com.bloodbank.enums.AppointmentStatus;
import com.bloodbank.model.*;
import com.bloodbank.repository.AppointmentRepository;
import com.bloodbank.repository.DataStore;
import com.bloodbank.service.NotificationService;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * AppointmentController - slots, drives, booking rules, cancel/reschedule and reminders.
 * Owner: Sama (UC-07, UC-08, UC-19, FR-09 to FR-11)
 */
public class AppointmentController {
    private static final AppointmentController INSTANCE = new AppointmentController();
    public static AppointmentController getInstance() { return INSTANCE; }

    // Default schedule used when staff have not opened any slot for a blood bank on a day.
    private static final int DEFAULT_FIRST_HOUR = 9, DEFAULT_LAST_HOUR = 15, DEFAULT_CAPACITY = 2;

    private final AppointmentRepository repo = AppointmentRepository.getInstance();
    private Clock clock = Clock.systemDefaultZone();
    private ScheduledExecutorService scheduler;

    public void setClock(Clock clock) { this.clock = clock; }   // used by tests
    private LocalDateTime now() { return LocalDateTime.now(clock); }

    // ------------------------------------------------------------ slots and drives (blood bank staff side, UC-19)
    /** Opens a slot. Once staff open a slot on a day, only the opened slots exist for that day. */
    public void openSlot(BloodBank bank, LocalDateTime time, int capacity) {
        if (time.isBefore(now())) throw new IllegalArgumentException("A slot cannot be in the past.");
        for (TimeSlot s : repo.findBankSlots(bank.getBankId(), time.toLocalDate()))
            if (s.getDateTime().equals(time)) throw new IllegalArgumentException("This slot is already open.");
        repo.addBankSlot(new TimeSlot(bank.getBankId(), time, capacity));
    }

    public DonationDrive createDrive(BloodBank bank, String location, String city, LocalDate date, int capacity) {
        if (location == null || location.trim().isEmpty() || city == null || city.trim().isEmpty())
            throw new IllegalArgumentException("Location and city are required.");
        if (date.isBefore(now().toLocalDate())) throw new IllegalArgumentException("A drive cannot be in the past.");
        DonationDrive d = new DonationDrive(repo.nextDriveId(), bank, location.trim(), city.trim(), date, capacity);
        repo.saveDrive(d);
        return d;
    }

    // ------------------------------------------------------------ free slots
    private List<TimeSlot> slotsFor(BloodBank bank, LocalDate date) {
        List<TimeSlot> opened = repo.findBankSlots(bank.getBankId(), date);
        if (!opened.isEmpty()) return opened;
        List<TimeSlot> defaults = new ArrayList<>();
        for (int h = DEFAULT_FIRST_HOUR; h <= DEFAULT_LAST_HOUR; h++)
            defaults.add(new TimeSlot(bank.getBankId(), date.atTime(h, 0), DEFAULT_CAPACITY));
        return defaults;
    }
    public List<TimeSlot> getFreeSlots(BloodBank bank, LocalDate date) {
        List<TimeSlot> free = new ArrayList<>();
        for (TimeSlot s : slotsFor(bank, date)) if (isFree(s, bank, null)) free.add(s);
        return free;
    }
    public List<TimeSlot> getFreeDriveSlots(DonationDrive drive) {
        List<TimeSlot> free = new ArrayList<>();
        for (TimeSlot s : drive.getSlots()) if (isFree(s, drive.getBloodBank(), drive)) free.add(s);
        return free;
    }
    private boolean isFree(TimeSlot s, BloodBank bank, DonationDrive drive) {
        if (!s.getDateTime().isAfter(now())) return false;
        if (repo.countBooked(bank.getBankId(), drive, s.getDateTime()) >= s.getCapacity()) return false;
        return drive == null || repo.countBookedAtDrive(drive) < drive.getCapacity();
    }
    private boolean slotExistsAndFree(BloodBank bank, DonationDrive drive, LocalDateTime time) {
        List<TimeSlot> candidates = drive != null ? drive.getSlots() : slotsFor(bank, time.toLocalDate());
        for (TimeSlot s : candidates) if (s.getDateTime().equals(time)) return isFree(s, bank, drive);
        return false;
    }

    // ------------------------------------------------------------ UC-07 book
    /** drive may be null (booking directly at the blood bank). */
    public Appointment book(Donor donor, BloodBank bank, DonationDrive drive, LocalDateTime slotTime) {
        BloodBank place = drive != null ? drive.getBloodBank() : bank;
        EligibilityResult e = donor.evaluateEligibility(slotTime.toLocalDate()); // eligible on the appointment day
        if (!e.isEligible()) throw new IllegalStateException("Not eligible: " + e);
        if (repo.findActiveByDonor(donor.getUserId()).isPresent())
            throw new IllegalStateException("You already have a booked appointment. Cancel or reschedule it first.");
        if (!slotExistsAndFree(place, drive, slotTime))
            throw new IllegalStateException("That slot is not available any more. Please pick another one.");
        Appointment a = new Appointment(repo.nextAppointmentId(), slotTime, donor, place, drive, false);
        repo.save(a);
        String msg = "Appointment #" + a.getAppointmentId() + " confirmed at " + a.getPlaceName() + " on "
                + slotTime.toLocalDate() + " " + slotTime.toLocalTime() + ".";
        notifyDonor(donor, msg);
        NotificationService.getInstance().sendEmail(donor, msg);
        DataStore.getInstance().addLog(donor.getEmail(), "APPOINTMENT_BOOKED", msg);
        return a;
    }

    /** Booked when a donor accepts an emergency alert: next full hour, bypasses slots, replaces any normal booking. */
    public Appointment bookUrgent(Donor donor, BloodBank bank) {
        repo.findActiveByDonor(donor.getUserId()).ifPresent(old -> {
            old.cancel();
            notifyDonor(donor, "Your earlier appointment #" + old.getAppointmentId()
                    + " was cancelled because you accepted an urgent request.");
        });
        LocalDateTime when = now().plusHours(1).withMinute(0).withSecond(0).withNano(0);
        Appointment a = new Appointment(repo.nextAppointmentId(), when, donor, bank, null, true);
        repo.save(a);
        notifyDonor(donor, "URGENT appointment #" + a.getAppointmentId() + " at " + bank.getName() + " (" + bank.getAddress()
                + ") at " + when.toLocalTime() + ". Thank you!");
        DataStore.getInstance().addLog(donor.getEmail(), "URGENT_APPOINTMENT", "Urgent appointment #" + a.getAppointmentId());
        return a;
    }

    // ------------------------------------------------------------ UC-08 cancel / reschedule
    public void cancel(Donor donor, int appointmentId) {
        Appointment a = owned(donor, appointmentId);
        requireBeforeCutoff(a);
        a.cancel();
        notifyDonor(donor, "Appointment #" + a.getAppointmentId() + " was cancelled.");
        DataStore.getInstance().addLog(donor.getEmail(), "APPOINTMENT_CANCELLED", "Appointment #" + a.getAppointmentId());
    }

    public void reschedule(Donor donor, int appointmentId, BloodBank bank, DonationDrive drive, LocalDateTime newTime) {
        Appointment a = owned(donor, appointmentId);
        requireBeforeCutoff(a);
        BloodBank place = drive != null ? drive.getBloodBank() : bank;
        EligibilityResult e = donor.evaluateEligibility(newTime.toLocalDate());
        if (!e.isEligible()) throw new IllegalStateException("Not eligible on the new date: " + e);
        if (!slotExistsAndFree(place, drive, newTime))
            throw new IllegalStateException("That slot is not available. Please pick another one.");
        a.reschedule(newTime, place, drive);
        notifyDonor(donor, "Appointment #" + a.getAppointmentId() + " moved to " + a.getPlaceName() + " on "
                + newTime.toLocalDate() + " " + newTime.toLocalTime() + ".");
        DataStore.getInstance().addLog(donor.getEmail(), "APPOINTMENT_RESCHEDULED", "Appointment #" + a.getAppointmentId());
    }

    private Appointment owned(Donor donor, int id) {
        Appointment a = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Appointment not found."));
        if (a.getDonor().getUserId() != donor.getUserId()) throw new IllegalStateException("This is not your appointment.");
        if (a.getStatus() != AppointmentStatus.BOOKED) throw new IllegalStateException("Appointment is already " + a.getStatus() + ".");
        return a;
    }
    private void requireBeforeCutoff(Appointment a) {
        int hours = DataStore.getInstance().getConfig().getInt("appointment.cancelHoursBefore");
        if (now().isAfter(a.getDateTime().minusHours(hours)))
            throw new IllegalStateException("Changes are allowed only up to " + hours + " hours before the appointment.");
    }

    public List<Appointment> getAppointmentsOf(Donor donor) { return repo.findByDonor(donor.getUserId()); }

    // ------------------------------------------------------------ attendance (blood bank staff, UC-19)
    public void markAttendance(int appointmentId, AppointmentStatus result) {
        Appointment a = repo.findById(appointmentId).orElseThrow(() -> new IllegalArgumentException("Appointment not found."));
        a.markAttendance(result);
    }
    /** Kareem calls this after a successful donation (UC-21 step 6). */
    public void markCompleted(int appointmentId) { markAttendance(appointmentId, AppointmentStatus.COMPLETED); }

    // ------------------------------------------------------------ FR-11 reminders
    /** Sends a reminder for every BOOKED appointment starting within the next 24 hours. Returns how many were sent. */
    public int sendDueReminders() {
        int sent = 0;
        LocalDateTime n = now();
        for (Appointment a : repo.findByStatus(AppointmentStatus.BOOKED)) {
            if (!a.isReminderSent() && a.getDateTime().isAfter(n) && !a.getDateTime().isAfter(n.plusHours(24))) {
                notifyDonor(a.getDonor(), "Reminder: your donation appointment is at " + a.getPlaceName()
                        + " on " + a.getDateTime().toLocalDate() + " " + a.getDateTime().toLocalTime() + ".");
                a.markReminderSent();
                sent++;
            }
        }
        return sent;
    }
    /** Starts a background check for due reminders every 15 minutes (daemon thread). Call once from Main. */
    public synchronized void startReminderScheduler() {
        if (scheduler != null) return;
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> { Thread t = new Thread(r, "reminders"); t.setDaemon(true); return t; });
        scheduler.scheduleAtFixedRate(this::sendDueReminders, 0, 15, TimeUnit.MINUTES);
    }

    private void notifyDonor(User u, String msg) { NotificationService.getInstance().notifyUser(u, msg); }
}
