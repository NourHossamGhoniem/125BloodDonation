package com.bloodbank.model;

import com.bloodbank.enums.UserRole;

/**
 * BloodBankStaff
 * Owner: Kareem / Nour
 *
 * Nour: account part (constructor, link to the blood bank that employs the staff member).
 * Kareem: add the work methods from the class diagram (screenDonor, recordDonation, ...).
 */
public class BloodBankStaff extends User {

    private String position;
    private BloodBank bloodBank; // "BloodBank employs BloodBankStaff"

    public BloodBankStaff(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.BLOOD_BANK_STAFF);
    }

    public String getPosition() { return position; }
    public BloodBank getBloodBank() { return bloodBank; }

    public void setPosition(String position) { this.position = position; }
    public void setBloodBank(BloodBank bloodBank) { this.bloodBank = bloodBank; }
}
