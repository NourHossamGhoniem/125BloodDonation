package com.bloodbank.model;

import com.bloodbank.enums.UserRole;

/**
 * HospitalStaff
 * Owner: Sara
 *
 * Nour added only the constructor so login and seed data work.
 * Sara: add the fields and methods from the class diagram here.
 */
public class HospitalStaff extends User {

    public HospitalStaff(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.HOSPITAL_STAFF);
    }
}
