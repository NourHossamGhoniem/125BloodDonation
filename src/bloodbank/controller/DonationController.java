package bloodbank.controller;

import bloodbank.integration.AppointmentHook;
import bloodbank.integration.AuditLog;
import bloodbank.integration.Donor;
import bloodbank.integration.NotificationService;
import bloodbank.model.*;
import bloodbank.repo.BloodBankRepository;
import bloodbank.repo.BloodUnitRepository;
import bloodbank.repo.DonationRepository;
import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;
import bloodbank.shared.SystemConfig;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Use cases UC-20 (Screen Donor), UC-21 (Record Donation), UC-22 (Record Test Results). */
public class DonationController {
    private final DonationRepository donations;
    private final BloodUnitRepository units;
    private final BloodBankRepository banks;
    private final SystemConfig config;
    private final AuditLog audit;
    private final NotificationService notifications;
    private final AppointmentHook appointmentHook; // Sama's side, may be null

    public DonationController(DonationRepository donations, BloodUnitRepository units, BloodBankRepository banks,
                              SystemConfig config, AuditLog audit, NotificationService notifications,
                              AppointmentHook appointmentHook) {
        this.donations = donations;
        this.units = units;
        this.banks = banks;
        this.config = config;
        this.audit = audit;
        this.notifications = notifications;
        this.appointmentHook = appointmentHook;
    }

    /** UC-20: record the health check. A failed screening stores the deferral reason and blocks donation (FR-17). */
    public HealthScreening screenDonor(String staffId, Donor donor, double weight, double hemoglobin,
                                       String bloodPressure, double temperature) {
        HealthScreening screening = new HealthScreening(weight, hemoglobin, bloodPressure, temperature);
        boolean passed = screening.evaluate(config);
        if (passed) {
            audit.record(staffId, "SCREENING_PASSED", "donor=" + donor.getDonorId());
        } else {
            donations.saveDeferral(donor.getDonorId(), screening);
            audit.record(staffId, "SCREENING_FAILED",
                    "donor=" + donor.getDonorId() + " reason=" + screening.getDeferralReason());
        }
        return screening;
    }

    /**
     * UC-21: record a donation after a PASSED screening and create its units (all QUARANTINED).
     *
     * @param groupIfUnknown only needed when the donor registered with blood group "Unknown"
     * @param appointmentId  null for walk-in donors
     */
    public Donation recordDonation(String staffId, Donor donor, BloodBank bank, HealthScreening screening,
                                   int volumeMl, List<ComponentType> components,
                                   BloodGroup groupIfUnknown, Integer appointmentId) {
        Objects.requireNonNull(donor, "donor");
        Objects.requireNonNull(bank, "bank");
        LocalDate today = LocalDate.now();

        if (screening == null || !screening.isPassed()) {
            String why = screening == null ? "no screening recorded" : screening.getDeferralReason();
            throw new IllegalStateException("Donation blocked, screening not passed: " + why);
        }
        if (!donor.checkEligibility(config, today)) {
            throw new IllegalStateException("Donor is not eligible yet. Next eligible date: "
                    + donor.getNextEligibleDate(config));
        }
        if (volumeMl <= 0) throw new IllegalArgumentException("Collected volume must be positive");
        if (components == null || components.isEmpty()) throw new IllegalArgumentException("Choose at least one component");

        BloodGroup group = donor.getBloodGroup();
        if (group == null) {
            if (groupIfUnknown == null) {
                throw new IllegalArgumentException("Donor's blood group is unknown: staff must enter it");
            }
            group = groupIfUnknown;
            donor.setBloodGroup(group);
            audit.record(staffId, "DONOR_BLOOD_GROUP_SET", "donor=" + donor.getDonorId() + " group=" + group);
        }

        Donation donation = new Donation(donations.nextId(), today, volumeMl, donor.getDonorId(),
                bank.getBankId(), screening);
        List<BloodUnit> created = donation.createUnits(group, components, config,
                () -> units.nextUnitCode(bank.getBankId(), today));
        for (BloodUnit u : created) {
            units.save(u);
            bank.addUnit(u);
            audit.record(staffId, "UNIT_CREATED", u.getUnitCode() + " " + u.getBloodGroup() + " "
                    + u.getComponent() + " status=" + u.getStatus() + " expires=" + u.getExpiryDate());
        }
        donations.save(donation);

        donor.setLastDonationDate(today); // FR-22
        if (appointmentId != null && appointmentHook != null) {
            appointmentHook.markCompleted(appointmentId);
        }
        audit.record(staffId, "DONATION_RECORDED", "donation=" + donation.getDonationId()
                + " donor=" + donor.getDonorId() + " units=" + created.size());
        return donation;
    }

    /** UC-22 / FR-20: safe results release the units (AVAILABLE), unsafe results discard them. */
    public Donation recordTestResult(String staffId, int donationId, String resultText, boolean isSafe) {
        Donation donation = donations.findById(donationId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown donation " + donationId));
        LocalDate today = LocalDate.now();
        donation.applyTestResult(new TestResult(today, resultText, isSafe), today);

        for (BloodUnit u : donation.getUnits()) {
            audit.record(staffId, "UNIT_STATUS_CHANGED", u.getUnitCode() + " QUARANTINED -> " + u.getStatus()
                    + " (lab result: " + (isSafe ? "safe" : "UNSAFE") + ")");
        }
        if (!isSafe) {
            banks.findById(donation.getBankId()).ifPresent(b -> notifications.notifyBankStaff(b,
                    "Donation #" + donationId + " tested UNSAFE: " + donation.getUnits().size()
                            + " unit(s) discarded. Inform donor " + donation.getDonorId() + "."));
        }
        return donation;
    }

    public List<Donation> getDonationsAwaitingResults(int bankId) {
        return donations.findAwaitingResults(bankId);
    }

    /** UC-09 helper for Sama's donor history screen. */
    public List<Donation> getDonationHistory(int donorId) {
        return donations.findByDonor(donorId);
    }
}
