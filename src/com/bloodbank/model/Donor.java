package com.bloodbank.model;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.UserRole;
import com.bloodbank.repository.DataStore;

import java.time.LocalDate;
import java.time.Period;


public class Donor extends User {

    private BloodGroup bloodGroup;
    private LocalDate dateOfBirth;
    private String gender;
    private double weight;
    private String city;
    private LocalDate lastDonationDate;
    private boolean available = true;

    public Donor(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.DONOR);
    }

    /** Age, weight and days since last donation, using the rules set by the administrator. */
    public boolean checkEligibility() {
        if (dateOfBirth == null || bloodGroup == null) {
            return false;
        }
        SystemConfig config = DataStore.getInstance().getConfig();
        int age = Period.between(dateOfBirth, LocalDate.now()).getYears();
        if (age < config.getInt("donor.minAge") || age > config.getInt("donor.maxAge")) {
            return false;
        }
        if (weight < config.getInt("donor.minWeightKg")) {
            return false;
        }
        return lastDonationDate == null || !LocalDate.now().isBefore(
                lastDonationDate.plusDays(config.getInt("donor.daysBetweenDonations")));
    }

    public BloodGroup getBloodGroup() { return bloodGroup; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getGender() { return gender; }
    public double getWeight() { return weight; }
    public String getCity() { return city; }
    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public boolean isAvailable() { return available; }

    public void setBloodGroup(BloodGroup bloodGroup) { this.bloodGroup = bloodGroup; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public void setGender(String gender) { this.gender = gender; }
    public void setWeight(double weight) { this.weight = weight; }
    public void setCity(String city) { this.city = city; }
    public void setLastDonationDate(LocalDate date) { this.lastDonationDate = date; }
    public void setAvailable(boolean available) { this.available = available; }
}
