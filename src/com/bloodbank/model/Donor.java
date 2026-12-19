package com.bloodbank.model;

import com.bloodbank.enums.UserRole;

/**
 * Donor
 * Owner: Sama
 *
 * Nour added only the constructor so login and seed data work.
 * Sama: add the fields and methods from the class diagram here.
 */
public class Donor extends User {

    public Donor(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.DONOR);
    }
}
