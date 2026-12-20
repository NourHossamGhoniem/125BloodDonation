package com.bloodbank.model;

import com.bloodbank.enums.UserRole;


public class Administrator extends User {

    public Administrator(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.ADMIN);
    }
}
