package com.bloodbank.model;

import com.bloodbank.enums.UserRole;


public class Donor extends User {

    public Donor(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.DONOR);
    }
}
