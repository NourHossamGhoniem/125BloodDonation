package com.bloodbank.service;

import com.bloodbank.enums.UserRole;
import com.bloodbank.model.Hospital;
import com.bloodbank.model.User;
import com.bloodbank.repository.DataStore;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;

/**
 * AuthService - login, logout, password hashing and session timeout.
 * Owner: Nour
 *
 * Rules (values come from SystemConfig):
 *  - passwords are stored as salted SHA-256 hashes ("salt:hash")
 *  - 5 wrong passwords in a row lock the account (admin must unlock it)
 *  - 30 minutes without activity ends the session
 */
public class AuthService {

    /** Thrown when a login is refused; the message is shown to the user. */
    public static class LoginException extends Exception {
        public LoginException(String message) {
            super(message);
        }
    }

    private static AuthService instance;

    public static AuthService getInstance() {
        if (instance == null) {
            instance = new AuthService();
        }
        return instance;
    }

    private final DataStore store = DataStore.getInstance();
    private User currentUser;
    private LocalDateTime lastActivity;

    private AuthService() {
    }

    // ---------- password hashing ----------

    /** Teammates: use this when creating new accounts (e.g. donor registration). */
    public static String hashPassword(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String saltText = Base64.getEncoder().encodeToString(salt);
        return saltText + ":" + sha256(saltText + password);
    }

    public static boolean checkPassword(String password, String storedHash) {
        if (storedHash == null || !storedHash.contains(":")) {
            return false;
        }
        String[] parts = storedHash.split(":", 2);
        return sha256(parts[0] + password).equals(parts[1]);
    }

    private static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(text.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    // ---------- login / logout ----------

    public User login(String email, String password) throws LoginException {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new LoginException("Please enter your email and password.");
        }

        User user = store.findUserByEmail(email.trim());
        if (user == null) {
            store.addLog(email.trim(), "LOGIN_FAILED", "Unknown email");
            throw new LoginException("Invalid email or password.");
        }
        if (user.isLocked()) {
            throw new LoginException("Account is locked after too many failed attempts. Contact the administrator.");
        }
        if (!user.isActive()) {
            throw new LoginException("This account has been deactivated.");
        }

        int maxAttempts = store.getConfig().getInt("auth.maxFailedAttempts");

        if (!checkPassword(password, user.getPasswordHash())) {
            user.setFailedAttempts(user.getFailedAttempts() + 1);
            store.addLog(user.getEmail(), "LOGIN_FAILED", "Wrong password (attempt " + user.getFailedAttempts() + ")");

            if (user.getFailedAttempts() >= maxAttempts) {
                user.setLocked(true);
                store.addLog("SYSTEM", "ACCOUNT_LOCKED", user.getEmail() + " locked after " + maxAttempts + " failed attempts");
                throw new LoginException("Account locked after " + maxAttempts + " failed attempts. Contact the administrator.");
            }
            int left = maxAttempts - user.getFailedAttempts();
            throw new LoginException("Invalid email or password. " + left + " attempt(s) left.");
        }

        // Hospital staff can only work once their hospital is verified by the admin
        if (user.getRole() == UserRole.HOSPITAL_STAFF) {
            Hospital hospital = store.findHospitalOfStaff(user);
            if (hospital != null && !hospital.isVerified()) {
                throw new LoginException("Your hospital \"" + hospital.getName() + "\" is " + hospital.getStatus()
                        + ". You can log in after the administrator verifies it.");
            }
        }

        user.setFailedAttempts(0);
        currentUser = user;
        lastActivity = LocalDateTime.now();
        store.addLog(user.getEmail(), "LOGIN", "Logged in as " + user.getRole());
        return user;
    }

    public void logout(boolean becauseOfTimeout) {
        if (currentUser != null) {
            store.addLog(currentUser.getEmail(), becauseOfTimeout ? "SESSION_TIMEOUT" : "LOGOUT",
                    becauseOfTimeout ? "Logged out after inactivity" : "User logged out");
        }
        currentUser = null;
        lastActivity = null;
    }

    // ---------- session timeout ----------

    /** Called by the UI on every mouse/keyboard action. */
    public void touch() {
        if (currentUser != null) {
            lastActivity = LocalDateTime.now();
        }
    }

    public boolean isSessionExpired() {
        if (currentUser == null || lastActivity == null) {
            return false;
        }
        int timeout = store.getConfig().getInt("auth.sessionTimeoutMinutes");
        long idleMinutes = Duration.between(lastActivity, LocalDateTime.now()).toMinutes();
        return idleMinutes >= timeout;
    }

    public User getCurrentUser() {
        return currentUser;
    }
}
