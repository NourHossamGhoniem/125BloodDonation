package com.bloodbank.model;

import com.bloodbank.enums.UserRole;

import java.time.LocalDateTime;

/**
 * User - base class for every account in the system.
 * Owner: Nour (abstract)
 *
 * Login / logout / password checking from the class diagram live in AuthService,
 * so this class only keeps the account data.
 */
public abstract class User {

    private static int nextId = 1;

    protected int userId;
    protected String name;
    protected String email;
    protected String phone;
    protected String passwordHash;
    protected UserRole role;
    protected boolean isActive = true;

    // used by AuthService: 5 failed attempts lock the account for 15 minutes (NFR-10)
    protected int failedAttempts = 0;
    protected LocalDateTime lockedUntil = null;

    public User(String name, String email, String phone, String passwordHash, UserRole role) {
        this.userId = nextId++;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public void updateProfile(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public int getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getPasswordHash() { return passwordHash; }
    public UserRole getRole() { return role; }
    public boolean isActive() { return isActive; }
    public int getFailedAttempts() { return failedAttempts; }
    public LocalDateTime getLockedUntil() { return lockedUntil; }

    /** Locked only while the lock time has not passed yet. */
    public boolean isLocked() {
        return lockedUntil != null && LocalDateTime.now().isBefore(lockedUntil);
    }

    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public void setActive(boolean active) { this.isActive = active; }
    public void setFailedAttempts(int failedAttempts) { this.failedAttempts = failedAttempts; }
    public void setLockedUntil(LocalDateTime lockedUntil) { this.lockedUntil = lockedUntil; }

    @Override
    public String toString() {
        return name + " (" + email + ")";
    }
}
