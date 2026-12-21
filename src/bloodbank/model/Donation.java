package bloodbank.model;

import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;
import bloodbank.shared.SystemConfig;
import bloodbank.shared.UnitStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * UC-21 / UC-22. One time a donor gives blood. It owns its HealthScreening and TestResult
 * (composition in the class diagram) and produces 1..* blood units.
 */
public class Donation {
    private final int donationId;
    private final LocalDate donationDate;
    private final int volumeMl;
    private final int donorId;
    private final int bankId;
    private final HealthScreening screening;
    private TestResult testResult;
    private final List<BloodUnit> units = new ArrayList<>();

    public Donation(int donationId, LocalDate donationDate, int volumeMl,
                    int donorId, int bankId, HealthScreening screening) {
        if (screening == null || !screening.isPassed()) {
            throw new IllegalStateException("A donation needs a passed health screening (FR-17)");
        }
        if (volumeMl <= 0) throw new IllegalArgumentException("Volume must be positive");
        this.donationId = donationId;
        this.donationDate = donationDate;
        this.volumeMl = volumeMl;
        this.donorId = donorId;
        this.bankId = bankId;
        this.screening = screening;
    }

    /**
     * FR-18 / FR-19 / FR-21: one unit per component, each with a unique code,
     * expiry = collection date + shelf life, status QUARANTINED.
     */
    public List<BloodUnit> createUnits(BloodGroup group, List<ComponentType> components,
                                       SystemConfig cfg, Supplier<String> codeSupplier) {
        if (!units.isEmpty()) throw new IllegalStateException("Units were already created for this donation");
        if (components == null || components.isEmpty()) throw new IllegalArgumentException("Choose at least one component");
        for (ComponentType c : components) {
            LocalDate expiry = donationDate.plusDays(cfg.getShelfLifeDays(c));
            units.add(new BloodUnit(codeSupplier.get(), group, c, donationDate, expiry,
                    UnitStatus.QUARANTINED, bankId, donationId));
        }
        return getUnits();
    }

    /** FR-20: safe -> AVAILABLE, unsafe -> DISCARDED. Can only be done once. */
    public void applyTestResult(TestResult result, LocalDate today) {
        if (testResult != null) throw new IllegalStateException("Test results were already entered for donation " + donationId);
        if (units.isEmpty()) throw new IllegalStateException("This donation has no units");
        testResult = result;
        for (BloodUnit u : units) {
            if (u.getStatus() != UnitStatus.QUARANTINED) continue;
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
    public int getDonorId() { return donorId; }
    public int getBankId() { return bankId; }
    public HealthScreening getScreening() { return screening; }
    public TestResult getTestResult() { return testResult; }
    public List<BloodUnit> getUnits() { return Collections.unmodifiableList(units); }

    @Override
    public String toString() {
        return "Donation #" + donationId + " (" + donationDate + ", donor " + donorId + ")";
    }
}
