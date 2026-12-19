package com.bloodbank.model;

import com.bloodbank.enums.UserRole;

/**
 * Administrator
 * Owner: Nour
 *
 * The admin operations from the class diagram (verifyHospital, manageUser,
 * configureRule, generateReport) are implemented in AdminController.
 */
public class Administrator extends User {

    public Administrator(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.ADMIN);
    }
}
