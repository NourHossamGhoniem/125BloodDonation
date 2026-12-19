package com.bloodbank.model;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SystemConfig - business rules the admin can change (FR-44, NFR-20).
 * Owner: Nour (read by Sama & Kareem)
 *
 * Default values come from the Phase 1 business rules (BR-01, BR-02).
 *
 * How teammates read a rule:
 *   SystemConfig config = DataStore.getInstance().getConfig();
 *   int minAge = config.getInt("donor.minAge");
 *   double minHb = config.getDouble("donor.minHemoglobin");
 */
public class SystemConfig {

    /** Settings that hold decimal numbers; all the others are whole numbers. */
    private static final List<String> DECIMAL_KEYS = Arrays.asList("donor.minHemoglobin", "sms.failRate");

    private final Map<String, String> values = new LinkedHashMap<>();
    private final Map<String, String> descriptions = new LinkedHashMap<>();

    public SystemConfig() {
        // Donor eligibility - BR-01 (Sama, Kareem)
        add("donor.minAge", "18", "Minimum donor age (years)");
        add("donor.maxAge", "60", "Maximum donor age (years)");
        add("donor.minWeightKg", "50", "Minimum donor weight (kg)");
        add("donor.daysBetweenDonations", "90", "Days since last whole blood donation");
        add("donor.minHemoglobin", "12.5", "Minimum hemoglobin at screening (g/dL)");
        // Appointments - FR-10 (Sama)
        add("appointment.cancelHoursBefore", "24", "Latest time to cancel/reschedule (hours before)");
        // Shelf life - BR-02 (Kareem)
        add("unit.expiryDays.WHOLE_BLOOD", "35", "Shelf life of whole blood (days)");
        add("unit.expiryDays.RED_CELLS", "42", "Shelf life of red cells (days)");
        add("unit.expiryDays.PLATELETS", "5", "Shelf life of platelets (days)");
        add("unit.expiryDays.PLASMA", "365", "Shelf life of frozen plasma (days)");
        // Stock alerts - FR-26, FR-27 (Kareem)
        add("stock.lowThreshold", "5", "Minimum units per blood group before LOW STOCK alert");
        add("unit.expiryWarningDays", "3", "Warn about units expiring within this many days");
        // Emergency alerts - FR-35 (Sara)
        add("alert.radiusKm", "10", "Radius for emergency donor alerts (km)");
        // Security & notifications - NFR-06, NFR-10, NFR-11 (Nour)
        add("auth.maxFailedAttempts", "5", "Failed logins before the account is locked");
        add("auth.lockMinutes", "15", "How long a locked account stays locked (minutes)");
        add("auth.sessionTimeoutMinutes", "30", "Minutes of inactivity before auto logout");
        add("sms.maxAttempts", "3", "SMS send attempts before giving up (in-app is always kept)");
        add("sms.failRate", "0.2", "Simulated SMS failure rate (0 to 1) for the demo");
    }

    private void add(String key, String value, String description) {
        values.put(key, value);
        descriptions.put(key, description);
    }

    public String get(String key) {
        return values.get(key);
    }

    public int getInt(String key) {
        return Integer.parseInt(values.get(key));
    }

    public double getDouble(String key) {
        return Double.parseDouble(values.get(key));
    }

    public String getDescription(String key) {
        return descriptions.get(key);
    }

    /** Returns a copy so callers cannot change rules without validation. */
    public Map<String, String> getAll() {
        return new LinkedHashMap<>(values);
    }

    /** Changes a rule after checking the value makes sense. */
    public void set(String key, String value) {
        if (!values.containsKey(key)) {
            throw new IllegalArgumentException("Unknown setting: " + key);
        }
        value = value.trim();

        if (DECIMAL_KEYS.contains(key)) {
            double number;
            try {
                number = Double.parseDouble(value);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(key + " must be a number");
            }
            if (number < 0) {
                throw new IllegalArgumentException(key + " cannot be negative");
            }
            if (key.equals("sms.failRate") && number > 1) {
                throw new IllegalArgumentException(key + " must be between 0 and 1");
            }
        } else {
            int number;
            try {
                number = Integer.parseInt(value);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(key + " must be a whole number");
            }
            if (number <= 0) {
                throw new IllegalArgumentException(key + " must be greater than 0");
            }
            if (key.equals("donor.minAge") && number >= getInt("donor.maxAge")) {
                throw new IllegalArgumentException("Minimum age must be less than maximum age");
            }
            if (key.equals("donor.maxAge") && number <= getInt("donor.minAge")) {
                throw new IllegalArgumentException("Maximum age must be greater than minimum age");
            }
        }
        values.put(key, value);
    }
}
