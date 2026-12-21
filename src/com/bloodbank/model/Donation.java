package com.bloodbank.model;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.UnitStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * UC-21 / UC-22: one time a donor gives blood. It owns its HealthScreening and TestResult
 * and produces one blood unit per component.
 */
public class Donation {

    private final int donationId;
    private final LocalDate donationDate;
    private final int volumeMl;
    private final Donor donor;
    private final BloodBank bloodBank;
    private final HealthScreening screening;
    private TestResult testResult;
    private final List<BloodUnit> units = new ArrayList<>();

    public Donation(int donationId, LocalDate donationDate, int volumeMl,
                    Donor donor, BloodBank bloodBank, HealthScreening screening) {
        if (screening == null || !screening.isPassed()) {
            throw new IllegalStateException("A donation needs a passed health screening (FR-17)");
        }
        if (volumeMl <= 0) {
            throw new IllegalArgumentException("Volume must be positive");
        }
        this.donationId = donationId;
        this.donationDate = donationDate;
        this.volumeMl = volumeMl;
        this.donor = donor;
        this.bloodBank = bloodBank;
        this.screening = screening;
    }

    /** FR-18 / FR-19 / FR-21: one QUARANTINED unit per component, expiry = collection date + shelf life. */
    public List<BloodUnit> createUnits(BloodGroup group, List<ComponentType> components,
                                       SystemConfig cfg, Supplier<String> codeSupplier) {
        if (!units.isEmpty()) {
            throw new IllegalStateException("Units were already created for this donation");
        }
        if (components == null || components.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one component");
        }
        for (ComponentType c : components) {
            LocalDate expiry = donationDate.plusDays(cfg.getInt("unit.expiryDays." + c));
            BloodUnit unit = new BloodUnit(codeSupplier.get(), group, c, donationDate, expiry);
            unit.setDonationId(donationId);
            units.add(unit);
        }
        return getUnits();
    }

    /** FR-20: safe results make the units AVAILABLE, unsafe results discard them. Only once. */
    public void applyTestResult(TestResult result) {
        if (testResult != null) {
            throw new IllegalStateException("Test results were already entered for donation " + donationId);
        }
        if (units.isEmpty()) {
            throw new IllegalStateException("This donation has no units");
        }
        testResult = result;
        LocalDate today = result.getTestDate();
        for (BloodUnit u : units) {
            if (u.getStatus() != UnitStatus.QUARANTINED) {
                continue;
            }
            if (!result.isSafe()) {
                u.updateStatus(UnitStatus.DISCARDED, today);
            } else if (u.isExpired(today)) {
                u.updateStatus(UnitStatus.EXPIRED, today);
            } else {
                u.updateStatus(UnitStatus.AVAILABLE, today);
            }
        }
    }

    public int getDonationId() { return donationId; }
    public LocalDate getDonationDate() { return donationDate; }
    public int getVolumeMl() { return volumeMl; }
    public Donor getDonor() { return donor; }
    public BloodBank getBloodBank() { return bloodBank; }
    public HealthScreening getScreening() { return screening; }
    public TestResult getTestResult() { return testResult; }
    public List<BloodUnit> getUnits() { return Collections.unmodifiableList(units); }

    @Override
    public String toString() {
        return "Donation #" + donationId + " - " + donor.getName() + " (" + donationDate + ", " + units.size() + " unit(s))";
    }
}
