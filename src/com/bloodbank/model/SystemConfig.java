package com.bloodbank.model;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class SystemConfig {

    private static final List<String> DECIMAL_KEYS = Arrays.asList("donor.minHemoglobin", "screening.maxTemperatureC", "sms.failRate");

    private final Map<String, String> values = new LinkedHashMap<>();
    private final Map<String, String> descriptions = new LinkedHashMap<>();

    public SystemConfig() {
        add("donor.minAge", "18", "Minimum donor age (years)");
        add("donor.maxAge", "60", "Maximum donor age (years)");
        add("donor.minWeightKg", "50", "Minimum donor weight (kg)");
        add("donor.daysBetweenDonations", "90", "Days since last whole blood donation");
        add("donor.minHemoglobin", "12.5", "Minimum hemoglobin at screening (g/dL)");
        add("screening.maxTemperatureC", "37.5", "Maximum body temperature at screening (C)");
        add("screening.minSystolic", "90", "Lowest accepted systolic blood pressure");
        add("screening.maxSystolic", "180", "Highest accepted systolic blood pressure");
        add("screening.minDiastolic", "60", "Lowest accepted diastolic blood pressure");
        add("screening.maxDiastolic", "100", "Highest accepted diastolic blood pressure");
        add("appointment.cancelHoursBefore", "24", "Latest time to cancel/reschedule (hours before)");
        add("unit.expiryDays.WHOLE_BLOOD", "35", "Shelf life of whole blood (days)");
        add("unit.expiryDays.RED_CELLS", "42", "Shelf life of red cells (days)");
        add("unit.expiryDays.PLATELETS", "5", "Shelf life of platelets (days)");
        add("unit.expiryDays.PLASMA", "365", "Shelf life of frozen plasma (days)");
        add("stock.lowThreshold", "5", "Minimum units per blood group before LOW STOCK alert");
        add("unit.expiryWarningDays", "3", "Warn about units expiring within this many days");
        add("alert.radiusKm", "10", "Radius for emergency donor alerts (km)");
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

    public Map<String, String> getAll() {
        return new LinkedHashMap<>(values);
    }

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
            if (key.equals("screening.minSystolic") && number >= getInt("screening.maxSystolic")
                    || key.equals("screening.maxSystolic") && number <= getInt("screening.minSystolic")
                    || key.equals("screening.minDiastolic") && number >= getInt("screening.maxDiastolic")
                    || key.equals("screening.maxDiastolic") && number <= getInt("screening.minDiastolic")) {
                throw new IllegalArgumentException("The lowest blood pressure must be less than the highest");
            }
        }
        values.put(key, value);
    }
}
