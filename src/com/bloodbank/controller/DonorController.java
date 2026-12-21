package com.bloodbank.controller;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.model.*;
import com.bloodbank.repository.AppointmentRepository;
import com.bloodbank.repository.DataStore;
import com.bloodbank.repository.DonorRepository;
import com.bloodbank.service.AuthService;
import com.bloodbank.service.NotificationService;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * DonorController - business logic for donor accounts, eligibility, history, search and alert answers.
 * Owner: Sama (UC-05, UC-06, UC-09, UC-10, UC-11, FR-14)
 */
public class DonorController {
    private static final DonorController INSTANCE = new DonorController();
    public static DonorController getInstance() { return INSTANCE; }

    /** Result of answering an emergency alert. */
    public enum AlertReply { DECLINED, ACCEPTED_AND_BOOKED, NOT_ELIGIBLE, ALERT_CLOSED }

    /** One row of the donation history screen. */
    public static class HistoryEntry {
        private final LocalDate date; private final String place; private final int units;
        public HistoryEntry(LocalDate date, String place, int units) { this.date = date; this.place = place; this.units = units; }
        public LocalDate getDate() { return date; }
        public String getPlace() { return place; }
        public int getUnits() { return units; }
    }

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^\\d{11}$"); // same rule as the SMS simulation

    private final DonorRepository donors = DonorRepository.getInstance();
    private Clock clock = Clock.systemDefaultZone();
    private AlertResponseListener alertListener;
    // Kareem's DonationController.historyFor is plugged in here at startup (ModuleWiring.connect).
    private Function<Donor, List<HistoryEntry>> historyProvider = d -> new ArrayList<>();

    public void setClock(Clock clock) { this.clock = clock; }                       // used by tests
    public void setAlertResponseListener(AlertResponseListener l) { this.alertListener = l; }
    public AlertResponseListener getAlertResponseListener() { return alertListener; }
    public void setHistoryProvider(Function<Donor, List<HistoryEntry>> p) { this.historyProvider = p; }
    private LocalDate today() { return LocalDate.now(clock); }

    // ------------------------------------------------------------ UC-05 register
    /** bloodGroup == null means "Unknown". */
    public Donor register(String name, String email, String phone, String password, LocalDate dob,
                          String gender, double weight, String city, BloodGroup bloodGroup) {
        List<String> errors = new ArrayList<>();
        if (isBlank(name)) errors.add("Name is required.");
        if (isBlank(email) || !EMAIL.matcher(email.trim()).matches()) errors.add("Email is not valid.");
        if (isBlank(phone) || !PHONE.matcher(phone.trim()).matches()) errors.add("Phone must be 11 digits.");
        try { AuthService.validatePassword(password); } catch (IllegalArgumentException e) { errors.add(e.getMessage()); }
        if (dob == null || !dob.isBefore(today()) || dob.isBefore(today().minusYears(100))) errors.add("Date of birth is not valid.");
        if (isBlank(gender)) errors.add("Gender is required.");
        if (weight < 20 || weight > 300) errors.add("Weight must be between 20 and 300 kg.");
        if (isBlank(city)) errors.add("City is required.");
        if (!errors.isEmpty()) throw new IllegalArgumentException(String.join("\n", errors));

        if (DataStore.getInstance().findUserByEmail(email.trim()) != null)
            throw new IllegalArgumentException("This email is already registered. Log in or reset your password.");
        if (donors.findUserByPhone(phone.trim()).isPresent())
            throw new IllegalArgumentException("This phone number is already registered. Log in or reset your password.");

        Donor d = new Donor(name.trim(), email.trim(), phone.trim(), AuthService.hashPassword(password),
                bloodGroup, dob, gender, weight, city.trim());
        donors.save(d);
        DataStore.getInstance().addLog(d.getEmail(), "DONOR_REGISTERED", "Donor account created: " + d.getName());
        NotificationService.getInstance().sendEmail(d, "Welcome to the Blood Bank System, " + d.getName() + "! Your account is ready.");
        return d;
    }

    // ------------------------------------------------------------ profile (FR-05) and availability (FR-14)
    public void updateProfile(Donor donor, String name, String phone, String gender, double weight, String city) {
        List<String> errors = new ArrayList<>();
        if (isBlank(name)) errors.add("Name is required.");
        if (isBlank(phone) || !PHONE.matcher(phone.trim()).matches()) errors.add("Phone must be 11 digits.");
        if (isBlank(gender)) errors.add("Gender is required.");
        if (weight < 20 || weight > 300) errors.add("Weight must be between 20 and 300 kg.");
        if (isBlank(city)) errors.add("City is required.");
        if (!errors.isEmpty()) throw new IllegalArgumentException(String.join("\n", errors));
        donors.findUserByPhone(phone.trim()).ifPresent(other -> {
            if (other != donor) throw new IllegalArgumentException("This phone number belongs to another account.");
        });
        donor.updateDetails(name.trim(), phone.trim(), gender, weight, city.trim());
        DataStore.getInstance().addLog(donor.getEmail(), "DONOR_PROFILE_UPDATED", "Profile of " + donor.getName() + " updated");
    }

    public void setAvailability(Donor donor, boolean available) {
        donor.setAvailable(available);
        DataStore.getInstance().addLog(donor.getEmail(), "DONOR_AVAILABILITY", "Emergency availability set to " + available);
    }

    // ------------------------------------------------------------ UC-06 eligibility
    public EligibilityResult checkEligibility(Donor donor) { return donor.evaluateEligibility(today()); }

    // ------------------------------------------------------------ UC-09 history (donations recorded by Kareem)
    public List<HistoryEntry> viewHistory(Donor donor) { return historyProvider.apply(donor); }

    // ------------------------------------------------------------ UC-10 find blood banks / drives by city
    public List<BloodBank> findBloodBanksByCity(String city) {
        List<BloodBank> r = new ArrayList<>();
        if (isBlank(city)) return r;
        String c = city.trim().toLowerCase();
        for (BloodBank b : DataStore.getInstance().getBloodBanks())
            if (b.getAddress() != null && b.getAddress().toLowerCase().contains(c)) r.add(b);
        return r;
    }
    public List<DonationDrive> findDrivesByCity(String city) {
        List<DonationDrive> r = new ArrayList<>();
        if (isBlank(city)) return r;
        for (DonationDrive d : AppointmentRepository.getInstance().findDrivesByCity(city.trim()))
            if (!d.getDate().isBefore(today())) r.add(d); // upcoming only
        return r;
    }

    // ------------------------------------------------------------ UC-11 respond to emergency alert
    public AlertReply respondToAlert(Donor donor, int alertId, BloodBank bank, boolean accept) {
        if (alertListener != null && !alertListener.isAlertOpen(alertId)) {
            NotificationService.getInstance().notifyUser(donor, "Thank you - the need for this alert has already been covered.");
            return AlertReply.ALERT_CLOSED;
        }
        if (!accept) {
            if (alertListener != null) alertListener.onDonorResponse(alertId, donor, false, null);
            return AlertReply.DECLINED;
        }
        EligibilityResult e = checkEligibility(donor); // re-check eligibility
        if (!e.isEligible()) {
            NotificationService.getInstance().notifyUser(donor, "Thank you for offering to help. You are not eligible right now: " + e.getReason());
            return AlertReply.NOT_ELIGIBLE;
        }
        Appointment urgent = AppointmentController.getInstance().bookUrgent(donor, bank);
        if (alertListener != null) alertListener.onDonorResponse(alertId, donor, true, urgent);
        return AlertReply.ACCEPTED_AND_BOOKED;
    }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}
