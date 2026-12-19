package com.bloodbank.model;

import com.bloodbank.controller.DonorController;
import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.UserRole;
import com.bloodbank.repository.DataStore;

import java.time.LocalDate;
import java.time.Period;

/**
 * Donor - a person who gives blood (UC-05, UC-06).
 * Owner: Sama
 *
 * Nour's 4-argument constructor is kept so login and seed data still work. It fills sensible
 * defaults (the demo donor has no registration form data); real donors get their values from
 * DonorController.register(...).
 * bloodGroup == null means the donor chose "Unknown" (staff set it after the first donation).
 */
public class Donor extends User {
    private BloodGroup bloodGroup;
    private LocalDate dateOfBirth = LocalDate.of(1995, 1, 1);
    private String gender = "Male";
    private double weight = 70;
    private String city = "Giza";
    private LocalDate lastDonationDate;
    private boolean isAvailable = true;

    public Donor(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.DONOR);
    }

    public Donor(String name, String email, String phone, String passwordHash, BloodGroup bloodGroup,
                 LocalDate dateOfBirth, String gender, double weight, String city) {
        this(name, email, phone, passwordHash);
        this.bloodGroup = bloodGroup; this.dateOfBirth = dateOfBirth; this.gender = gender;
        this.weight = weight; this.city = city;
    }

    public int getAge(LocalDate today) { return Period.between(dateOfBirth, today).getYears(); }

    private static int cfg(String key) { return DataStore.getInstance().getConfig().getInt(key); }

    /**
     * Applies the eligibility rules from SystemConfig (age range, minimum weight, days since last donation).
     * Kareem's screening can reuse this so both modules follow the same rules.
     */
    public EligibilityResult evaluateEligibility(LocalDate onDate) {
        int minAge = cfg("donor.minAge"), maxAge = cfg("donor.maxAge"), minWeight = cfg("donor.minWeightKg"),
                days = cfg("donor.daysBetweenDonations");
        int age = getAge(onDate);
        if (age < minAge)
            return EligibilityResult.no("You must be at least " + minAge + " years old to donate.", dateOfBirth.plusYears(minAge));
        if (age > maxAge)
            return EligibilityResult.no("Donors must be " + maxAge + " years old or younger.", null);
        if (weight < minWeight)
            return EligibilityResult.no("Your weight must be at least " + minWeight + " kg.", null);
        if (lastDonationDate != null) {
            LocalDate next = lastDonationDate.plusDays(days);
            if (onDate.isBefore(next))
                return EligibilityResult.no("At least " + days + " days must pass since your last donation ("
                        + lastDonationDate + ").", next);
        }
        return EligibilityResult.yes();
    }

    /** UC-06: true when the donor can donate today. */
    public boolean checkEligibility() { return evaluateEligibility(LocalDate.now()).isEligible(); }

    /** The date the donor can donate again, or null if already eligible / cannot become eligible by waiting. */
    public LocalDate getNextEligibleDate() { return evaluateEligibility(LocalDate.now()).getNextEligibleDate(); }

    /** UC-11: hands the answer to the alert module (via DonorController); books an urgent appointment on accept. */
    public void respondToAlert(int alertId, BloodBank bank, boolean accept) {
        DonorController.getInstance().respondToAlert(this, alertId, bank, accept);
    }

    /** Profile edit (FR-05). Email, date of birth and blood group are not changed here. */
    public void updateDetails(String name, String phone, String gender, double weight, String city) {
        updateProfile(name, phone); // User.updateProfile
        this.gender = gender; this.weight = weight; this.city = city;
    }

    public BloodGroup getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(BloodGroup g) { this.bloodGroup = g; }
    public String getBloodGroupText() {
        return bloodGroup == null ? "Unknown" : bloodGroup.toString().replace("_POS", "+").replace("_NEG", "-");
    }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getGender() { return gender; }
    public double getWeight() { return weight; }
    public String getCity() { return city; }
    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public void setLastDonationDate(LocalDate d) { this.lastDonationDate = d; } // Kareem calls this after a donation
    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean available) { this.isAvailable = available; }
}
