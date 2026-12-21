package com.bloodbank.controller;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.model.*;
import com.bloodbank.repository.BloodUnitRepository;
import com.bloodbank.repository.DataStore;
import com.bloodbank.repository.DonationRepository;
import com.bloodbank.service.AuthService;
import com.bloodbank.service.NotificationService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Use cases UC-20 (Screen Donor), UC-21 (Record Donation) and UC-22 (Record Test Results). */
public class DonationController {

    private static final DonationController INSTANCE = new DonationController();

    public static DonationController getInstance() {
        return INSTANCE;
    }

    private final DonationRepository donations = DonationRepository.getInstance();
    private final BloodUnitRepository units = BloodUnitRepository.getInstance();
    /** The last passed screening of each donor; it is used by the next donation on the same day. */
    private final Map<Donor, HealthScreening> passedScreenings = new HashMap<>();

    private DonationController() {
    }

    private static String actor() {
        User u = AuthService.getInstance().getCurrentUser();
        return u == null ? "SYSTEM" : u.getEmail();
    }

    private static SystemConfig config() {
        return DataStore.getInstance().getConfig();
    }

    /** UC-20: record the health check. A failed screening stores the deferral reason (FR-17). */
    public HealthScreening screenDonor(Donor donor, double weight, double hemoglobin,
                                       String bloodPressure, double temperature) {
        if (donor == null) {
            throw new IllegalArgumentException("Choose a donor");
        }
        HealthScreening screening = new HealthScreening(donor, weight, hemoglobin, bloodPressure, temperature);
        DataStore store = DataStore.getInstance();
        if (screening.evaluate(config())) {
            passedScreenings.put(donor, screening);
            store.addLog(actor(), "SCREENING_PASSED", donor.getName());
        } else {
            passedScreenings.remove(donor);
            donations.saveDeferral(screening);
            store.addLog(actor(), "SCREENING_FAILED", donor.getName() + ": " + screening.getDeferralReason());
        }
        return screening;
    }

    /** The donor's passed screening from today, or null if there is none. */
    public HealthScreening getPassedScreening(Donor donor) {
        HealthScreening s = passedScreenings.get(donor);
        return s != null && s.getDate().equals(LocalDate.now()) ? s : null;
    }

    public List<HealthScreening> getDeferrals(Donor donor) {
        return donations.getDeferrals(donor);
    }

    /**
     * UC-21: record a donation after a passed screening. Its units start QUARANTINED.
     *
     * @param groupIfUnknown only needed when the donor's blood group is unknown
     * @param appointmentId  null for walk-in donors
     */
    public Donation recordDonation(Donor donor, BloodBank bank, int volumeMl, List<ComponentType> components,
                                   BloodGroup groupIfUnknown, Integer appointmentId) {
        if (donor == null || bank == null) {
            throw new IllegalArgumentException("Choose a donor and a blood bank");
        }
        HealthScreening screening = getPassedScreening(donor);
        if (screening == null) {
            throw new IllegalStateException("Donation blocked: " + donor.getName() + " has no passed screening today");
        }
        EligibilityResult eligibility = donor.evaluateEligibility(LocalDate.now());
        if (!eligibility.isEligible()) {
            throw new IllegalStateException("Donor is not eligible: " + eligibility.getReason());
        }
        if (volumeMl <= 0) {
            throw new IllegalArgumentException("Collected volume must be positive");
        }
        if (components == null || components.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one component");
        }
        DataStore store = DataStore.getInstance();
        BloodGroup group = donor.getBloodGroup();
        if (group == null) {
            if (groupIfUnknown == null) {
                throw new IllegalArgumentException("The donor's blood group is unknown: please choose it");
            }
            group = groupIfUnknown;
            donor.setBloodGroup(group);
            store.addLog(actor(), "DONOR_BLOOD_GROUP_SET", donor.getName() + " is " + group.getLabel());
        }

        LocalDate today = LocalDate.now();
        Donation donation = new Donation(donations.nextId(), today, volumeMl, donor, bank, screening);
        List<BloodUnit> created = donation.createUnits(group, components, config(),
                () -> units.nextUnitCode(bank.getBankId(), today));
        for (BloodUnit u : created) {
            units.save(u);
            bank.addUnit(u);
            store.addLog(actor(), "UNIT_CREATED", u.getUnitCode() + " " + u.getBloodGroup().getLabel() + " "
                    + u.getComponent() + " expires " + u.getExpiryDate());
        }
        donations.save(donation);
        passedScreenings.remove(donor);

        donor.setLastDonationDate(today); // FR-22
        if (appointmentId != null) {
            AppointmentController.getInstance().markCompleted(appointmentId);
        }
        store.addLog(actor(), "DONATION_RECORDED", "Donation #" + donation.getDonationId() + " from "
                + donor.getName() + ", " + created.size() + " unit(s)");
        NotificationService.getInstance().notifyUser(donor, "Thank you for donating at " + bank.getName()
                + " today! Your next donation is possible from " + donor.getNextEligibleDate() + ".");
        return donation;
    }

    /** UC-22 / FR-20: safe results release the units, unsafe results discard them. */
    public Donation recordTestResult(int donationId, String resultText, boolean isSafe) {
        Donation donation = donations.findById(donationId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown donation " + donationId));
        donation.applyTestResult(new TestResult(LocalDate.now(), resultText, isSafe));
        DataStore store = DataStore.getInstance();
        for (BloodUnit u : donation.getUnits()) {
            store.addLog(actor(), "UNIT_STATUS_CHANGED", u.getUnitCode() + " QUARANTINED -> " + u.getStatus()
                    + " (lab result: " + (isSafe ? "safe" : "UNSAFE") + ")");
        }
        if (!isSafe) {
            NotificationService.getInstance().notifyBankStaff(donation.getBloodBank(), "Donation #" + donationId
                    + " tested UNSAFE: " + donation.getUnits().size() + " unit(s) discarded. Please contact donor "
                    + donation.getDonor().getName() + ".");
        }
        return donation;
    }

    public List<Donation> getDonationsAwaitingResults(BloodBank bank) {
        return donations.findAwaitingResults(bank);
    }

    public List<Donation> getDonationHistory(Donor donor) {
        return donations.findByDonor(donor);
    }

    /** Feeds Sama's "Donation History" screen (DonorController.setHistoryProvider). */
    public List<DonorController.HistoryEntry> historyFor(Donor donor) {
        List<DonorController.HistoryEntry> result = new ArrayList<>();
        for (Donation d : donations.findByDonor(donor)) {
            result.add(new DonorController.HistoryEntry(d.getDonationDate(), d.getBloodBank().getName(), d.getUnits().size()));
        }
        return result;
    }
}
