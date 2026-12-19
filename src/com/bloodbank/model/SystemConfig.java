package com.bloodbank.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SystemConfig - business rules the admin can change.
 * Owner: Nour (read by Sama & Kareem)
 *
 * How teammates read a rule:
 *   SystemConfig config = DataStore.getInstance().getConfig();
 *   int minAge = config.getInt("donor.minAge");
 */
public class SystemConfig {

    private final Map<String, String> values = new LinkedHashMap<>();
    private final Map<String, String> descriptions = new LinkedHashMap<>();

    public SystemConfig() {
        // Donor eligibility (Sama)
        add("donor.minAge", "18", "Minimum donor age (years)");
        add("donor.maxAge", "65", "Maximum donor age (years)");
        add("donor.minWeightKg", "50", "Minimum donor weight (kg)");
        add("donor.daysBetweenDonations", "56", "Days a donor must wait between donations");
        // Blood units (Kareem)
        add("unit.expiryDays.WHOLE_BLOOD", "35", "Shelf life of whole blood (days)");
        add("unit.expiryDays.RED_CELLS", "42", "Shelf life of red cells (days)");
        add("unit.expiryDays.PLATELETS", "5", "Shelf life of platelets (days)");
        add("unit.expiryDays.PLASMA", "365", "Shelf life of plasma (days)");
        add("stock.lowThreshold", "5", "Units per blood group below which stock is LOW");
        // Emergency alerts (Sara)
        add("alert.radiusKm", "10", "Radius for emergency donor alerts (km)");
        // Security & notifications (Nour)
        add("auth.maxFailedAttempts", "5", "Failed logins before the account is locked");
        add("auth.sessionTimeoutMinutes", "30", "Minutes of inactivity before auto logout");
        add("sms.maxAttempts", "3", "SMS send attempts before falling back to in-app");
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

        if (key.equals("sms.failRate")) {
            double rate;
            try {
                rate = Double.parseDouble(value);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(key + " must be a number");
            }
            if (rate < 0 || rate > 1) {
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
