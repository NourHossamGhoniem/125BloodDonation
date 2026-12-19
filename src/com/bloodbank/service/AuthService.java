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
import java.util.HashMap;
import java.util.Map;

/**
 * AuthService - login, logout, passwords and session timeout.
 * Owner: Nour
 *
 * Requirements covered:
 *  - FR-03  log in / log out with email and password
 *  - FR-04  reset a forgotten password (code sent by email)
 *  - FR-05  edit own profile and password
 *  - NFR-07 passwords stored as salted SHA-256 hashes ("salt:hash"), never plain text
 *  - NFR-10 5 wrong passwords lock the account for 15 minutes
 *  - NFR-11 30 minutes without activity ends the session
 *  - BR-06  staff of a hospital that is not verified cannot log in
 */
public class AuthService {

    /** Thrown when a login is refused; the message is shown to the user. */
    public static class LoginException extends Exception {
        public LoginException(String message) {
            super(message);
        }
    }

    /** A password reset code and when it stops working. */
    private static class ResetCode {
        String code;
        LocalDateTime expiresAt;

        ResetCode(String code, LocalDateTime expiresAt) {
            this.code = code;
            this.expiresAt = expiresAt;
        }
    }

    private static final int RESET_CODE_MINUTES = 15;

    private static AuthService instance;

    public static AuthService getInstance() {
        if (instance == null) {
            instance = new AuthService();
        }
        return instance;
    }

    private final DataStore store = DataStore.getInstance();
    private final Map<String, ResetCode> resetCodes = new HashMap<>();
    private final SecureRandom random = new SecureRandom();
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

    /** Password rule: at least 8 characters with at least one letter and one digit. */
    public static void validatePassword(String password) {
        if (password == null || password.length() < 8
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*[0-9].*")) {
            throw new IllegalArgumentException("Password must be at least 8 characters and contain letters and numbers.");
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
            long minutesLeft = Duration.between(LocalDateTime.now(), user.getLockedUntil()).toMinutes() + 1;
            throw new LoginException("Account is locked. Try again in " + minutesLeft + " minute(s).");
        }
        if (user.getLockedUntil() != null) {
            // the lock time has passed: start counting again
            user.setLockedUntil(null);
            user.setFailedAttempts(0);
        }
        if (!user.isActive()) {
            throw new LoginException("This account has been deactivated. Contact the administrator.");
        }

        int maxAttempts = store.getConfig().getInt("auth.maxFailedAttempts");
        int lockMinutes = store.getConfig().getInt("auth.lockMinutes");

        if (!checkPassword(password, user.getPasswordHash())) {
            user.setFailedAttempts(user.getFailedAttempts() + 1);
            store.addLog(user.getEmail(), "LOGIN_FAILED", "Wrong password (attempt " + user.getFailedAttempts() + ")");

            if (user.getFailedAttempts() >= maxAttempts) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(lockMinutes));
                store.addLog("SYSTEM", "ACCOUNT_LOCKED",
                        user.getEmail() + " locked for " + lockMinutes + " min after " + maxAttempts + " failed attempts");
                throw new LoginException("Account locked for " + lockMinutes + " minutes after "
                        + maxAttempts + " failed attempts.");
            }
            int left = maxAttempts - user.getFailedAttempts();
            throw new LoginException("Invalid email or password. " + left + " attempt(s) left.");
        }

        // BR-06: hospital staff can only work once their hospital is verified by the admin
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

    // ---------- forgotten password (FR-04, UC-02) ----------

    /**
     * Sends a 6-digit reset code to the user's email.
     * For unknown emails nothing is sent, but the caller shows the same message
     * so nobody can find out which emails have accounts.
     */
    public void requestPasswordReset(String email) {
        if (email == null) {
            return;
        }
        User user = store.findUserByEmail(email.trim());
        if (user == null) {
            store.addLog(email.trim(), "PASSWORD_RESET_REQUESTED", "Unknown email, nothing sent");
            return;
        }
        String code = String.format("%06d", random.nextInt(1000000));
        resetCodes.put(user.getEmail().toLowerCase(),
                new ResetCode(code, LocalDateTime.now().plusMinutes(RESET_CODE_MINUTES)));
        NotificationService.getInstance().sendEmail(user,
                "Your password reset code is " + code + ". It expires in " + RESET_CODE_MINUTES + " minutes.");
        store.addLog(user.getEmail(), "PASSWORD_RESET_REQUESTED", "Reset code sent by email");
    }

    public void resetPassword(String email, String code, String newPassword) {
        User user = email == null ? null : store.findUserByEmail(email.trim());
        ResetCode saved = user == null ? null : resetCodes.get(user.getEmail().toLowerCase());
        if (saved == null || code == null || !saved.code.equals(code.trim())) {
            throw new IllegalArgumentException("The reset code is not correct.");
        }
        if (LocalDateTime.now().isAfter(saved.expiresAt)) {
            resetCodes.remove(user.getEmail().toLowerCase());
            throw new IllegalArgumentException("The reset code has expired. Please request a new one.");
        }
        validatePassword(newPassword);

        user.setPasswordHash(hashPassword(newPassword));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        resetCodes.remove(user.getEmail().toLowerCase());
        store.addLog(user.getEmail(), "PASSWORD_RESET", "Password changed with reset code");
    }

    // ---------- own profile (FR-05, UC-03) ----------

    public void updateProfile(String name, String phone) {
        if (currentUser == null) {
            throw new IllegalStateException("Not logged in.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required.");
        }
        if (phone == null || !phone.trim().matches("\\d{11}")) {
            throw new IllegalArgumentException("Phone must be 11 digits.");
        }
        currentUser.updateProfile(name.trim(), phone.trim());
        store.addLog(currentUser.getEmail(), "PROFILE_UPDATED", "Name/phone changed");
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (currentUser == null) {
            throw new IllegalStateException("Not logged in.");
        }
        if (!checkPassword(oldPassword, currentUser.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is not correct.");
        }
        validatePassword(newPassword);
        currentUser.setPasswordHash(hashPassword(newPassword));
        store.addLog(currentUser.getEmail(), "PASSWORD_CHANGED", "User changed own password");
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
