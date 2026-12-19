package bloodbank.model;

import bloodbank.shared.SystemConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** UC-20 / FR-16 / FR-17. The health check done before a donation. */
public class HealthScreening {
    private final double weight;
    private final double hemoglobin;
    private final String bloodPressure; // "systolic/diastolic", e.g. "120/80"
    private final double temperature;
    private boolean passed;
    private String deferralReason;

    public HealthScreening(double weight, double hemoglobin, String bloodPressure, double temperature) {
        this.weight = weight;
        this.hemoglobin = hemoglobin;
        this.bloodPressure = bloodPressure;
        this.temperature = temperature;
    }

    /** Checks the values against the rules. Sets passed and (if failed) the deferral reason. */
    public boolean evaluate(SystemConfig cfg) {
        List<String> reasons = new ArrayList<>();
        if (weight < cfg.getMinWeightKg()) {
            reasons.add(String.format(Locale.ROOT, "weight %.1f kg is below %.1f kg", weight, cfg.getMinWeightKg()));
        }
        if (hemoglobin < cfg.getMinHemoglobin()) {
            reasons.add(String.format(Locale.ROOT, "hemoglobin %.1f g/dL is below %.1f g/dL", hemoglobin, cfg.getMinHemoglobin()));
        }
        if (temperature > cfg.getMaxTemperatureC()) {
            reasons.add(String.format(Locale.ROOT, "temperature %.1f C is above %.1f C", temperature, cfg.getMaxTemperatureC()));
        }
        int[] bp = parseBloodPressure(bloodPressure);
        if (bp == null) {
            reasons.add("blood pressure must be written like 120/80");
        } else if (bp[0] < cfg.getMinSystolic() || bp[0] > cfg.getMaxSystolic()
                || bp[1] < cfg.getMinDiastolic() || bp[1] > cfg.getMaxDiastolic()) {
            reasons.add("blood pressure " + bloodPressure + " is outside the accepted range");
        }
        passed = reasons.isEmpty();
        deferralReason = passed ? null : String.join("; ", reasons);
        return passed;
    }

    private static int[] parseBloodPressure(String bp) {
        if (bp == null) return null;
        String[] parts = bp.trim().split("/");
        if (parts.length != 2) return null;
        try {
            return new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public double getWeight() { return weight; }
    public double getHemoglobin() { return hemoglobin; }
    public String getBloodPressure() { return bloodPressure; }
    public double getTemperature() { return temperature; }
    /** False until evaluate() has been called and all values were accepted. */
    public boolean isPassed() { return passed; }
    public String getDeferralReason() { return deferralReason; }
}
