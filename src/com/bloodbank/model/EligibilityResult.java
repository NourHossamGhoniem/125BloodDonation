package com.bloodbank.model;

import java.time.LocalDate;

/**
 * EligibilityResult - answer of an eligibility check (UC-06): eligible, or the reason and the next eligible date.
 * Owner: Sama
 */
public class EligibilityResult {
    private final boolean eligible;
    private final String reason;
    private final LocalDate nextEligibleDate; // null when eligible, or when waiting cannot make the donor eligible

    private EligibilityResult(boolean eligible, String reason, LocalDate next) {
        this.eligible = eligible; this.reason = reason; this.nextEligibleDate = next;
    }
    public static EligibilityResult yes() { return new EligibilityResult(true, "You are eligible to donate.", null); }
    public static EligibilityResult no(String reason, LocalDate next) { return new EligibilityResult(false, reason, next); }

    public boolean isEligible() { return eligible; }
    public String getReason() { return reason; }
    public LocalDate getNextEligibleDate() { return nextEligibleDate; }

    @Override public String toString() {
        return eligible ? reason : reason + (nextEligibleDate != null ? " Next eligible date: " + nextEligibleDate + "." : "");
    }
}
