package bloodbank.integration;

import bloodbank.shared.BloodGroup;
import bloodbank.shared.SystemConfig;

import java.time.LocalDate;

/**
 * STUB of Sama's Donor class. Kareem's code only needs these members:
 * donorId, name, bloodGroup (may be null = "Unknown"), lastDonationDate, and the
 * eligibility check. Sama replaces this file with the real class (extends User)
 * and keeps these method names.
 */
public class Donor {
    private final int donorId;
    private final String name;
    private BloodGroup bloodGroup; // null = unknown until the first donation (UC-05 alt flow 3a)
    private LocalDate lastDonationDate;

    public Donor(int donorId, String name, BloodGroup bloodGroup, LocalDate lastDonationDate) {
        this.donorId = donorId;
        this.name = name;
        this.bloodGroup = bloodGroup;
        this.lastDonationDate = lastDonationDate;
    }

    /** Stub: only the "days since last donation" rule (BR-01). Sama adds age and weight. */
    public boolean checkEligibility(SystemConfig cfg, LocalDate today) {
        LocalDate next = getNextEligibleDate(cfg);
        return next == null || !today.isBefore(next);
    }

    public LocalDate getNextEligibleDate(SystemConfig cfg) {
        return lastDonationDate == null ? null : lastDonationDate.plusDays(cfg.getMinDaysBetweenDonations());
    }

    public int getDonorId() { return donorId; }
    public String getName() { return name; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(BloodGroup bloodGroup) { this.bloodGroup = bloodGroup; }
    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public void setLastDonationDate(LocalDate d) { this.lastDonationDate = d; }

    @Override
    public String toString() {
        return name + " (" + (bloodGroup == null ? "group unknown" : bloodGroup) + ")";
    }
}
