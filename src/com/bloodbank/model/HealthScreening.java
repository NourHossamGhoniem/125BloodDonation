package com.bloodbank.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** UC-20 / FR-16 / FR-17: the health check done before a donation. */
public class HealthScreening {

    private final Donor donor;
    private final LocalDate date;
    private final double weight;
    private final double hemoglobin;
    private final String bloodPressure; // "systolic/diastolic", e.g. "120/80"
    private final double temperature;
    private boolean passed;
    private String deferralReason;

    public HealthScreening(Donor donor, double weight, double hemoglobin, String bloodPressure, double temperature) {
        this.donor = donor;
        this.date = LocalDate.now();
        this.weight = weight;
        this.hemoglobin = hemoglobin;
        this.bloodPressure = bloodPressure;
        this.temperature = temperature;
    }

    /** Checks the values against the limits in SystemConfig. Sets passed and the deferral reason. */
    public boolean evaluate(SystemConfig cfg) {
        List<String> reasons = new ArrayList<>();
        double minWeight = cfg.getDouble("donor.minWeightKg");
        double minHb = cfg.getDouble("donor.minHemoglobin");
        double maxTemp = cfg.getDouble("screening.maxTemperatureC");
        if (weight < minWeight) {
            reasons.add(String.format(Locale.ROOT, "weight %.1f kg is below %.1f kg", weight, minWeight));
        }
        if (hemoglobin < minHb) {
            reasons.add(String.format(Locale.ROOT, "hemoglobin %.1f g/dL is below %.1f g/dL", hemoglobin, minHb));
        }
        if (temperature > maxTemp) {
            reasons.add(String.format(Locale.ROOT, "temperature %.1f C is above %.1f C", temperature, maxTemp));
        }
        int[] bp = parseBloodPressure(bloodPressure);
        if (bp == null) {
            reasons.add("blood pressure must be written like 120/80");
        } else if (bp[0] < cfg.getInt("screening.minSystolic") || bp[0] > cfg.getInt("screening.maxSystolic")
                || bp[1] < cfg.getInt("screening.minDiastolic") || bp[1] > cfg.getInt("screening.maxDiastolic")) {
            reasons.add("blood pressure " + bloodPressure + " is outside the accepted range");
        }
        passed = reasons.isEmpty();
        deferralReason = passed ? null : String.join("; ", reasons);
        return passed;
    }

    private static int[] parseBloodPressure(String bp) {
        if (bp == null) {
            return null;
        }
        String[] parts = bp.trim().split("/");
        if (parts.length != 2) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public Donor getDonor() { return donor; }
    public LocalDate getDate() { return date; }
    public double getWeight() { return weight; }
    public double getHemoglobin() { return hemoglobin; }
    public String getBloodPressure() { return bloodPressure; }
    public double getTemperature() { return temperature; }
    /** False until evaluate() was called and every value was accepted. */
    public boolean isPassed() { return passed; }
    public String getDeferralReason() { return deferralReason; }
}
