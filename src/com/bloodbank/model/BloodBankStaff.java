package com.bloodbank.model;

import com.bloodbank.enums.UserRole;

/**
 * BloodBankStaff
 * Owner: Kareem / Nour
 *
 * Nour added only the constructor so login and seed data work.
 * Kareem / Nour: add the fields and methods from the class diagram here.
 */
public class BloodBankStaff extends User {

    public BloodBankStaff(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.BLOOD_BANK_STAFF);
    }
}
