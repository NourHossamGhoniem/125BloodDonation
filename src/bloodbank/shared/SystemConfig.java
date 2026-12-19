package bloodbank.shared;

import java.util.EnumMap;
import java.util.Map;

/**
 * STUB of Nour's SystemConfig (FR-44, UC-35). All rules in one place so they can be
 * changed without code changes (NFR-20). Nour replaces/extends this class; the
 * getter names used by Kareem's code are the contract.
 */
public class SystemConfig {
    private final Map<ComponentType, Integer> shelfLifeDays = new EnumMap<>(ComponentType.class);

    // BR-01 defaults
    private double minWeightKg = 50.0;
    private double minHemoglobin = 12.5;
    private int minDaysBetweenDonations = 90;

    // Screening limits not given in Phase 1 (our assumptions, adjustable by the admin)
    private double maxTemperatureC = 37.5;
    private int minSystolic = 90;
    private int maxSystolic = 180;
    private int minDiastolic = 60;
    private int maxDiastolic = 100;

    // FR-26 / FR-27
    private int minStockPerGroup = 5;
    private int expiryAlertDays = 7;

    public SystemConfig() {
        for (ComponentType c : ComponentType.values()) {
            shelfLifeDays.put(c, c.getDefaultShelfLifeDays());
        }
    }

    public int getShelfLifeDays(ComponentType c) {
        return shelfLifeDays.get(c);
    }

    public void setShelfLifeDays(ComponentType c, int days) {
        if (days <= 0) throw new IllegalArgumentException("Shelf life must be positive");
        shelfLifeDays.put(c, days);
    }

    public double getMinWeightKg() { return minWeightKg; }
    public void setMinWeightKg(double v) { this.minWeightKg = v; }

    public double getMinHemoglobin() { return minHemoglobin; }
    public void setMinHemoglobin(double v) { this.minHemoglobin = v; }

    public int getMinDaysBetweenDonations() { return minDaysBetweenDonations; }
    public void setMinDaysBetweenDonations(int v) { this.minDaysBetweenDonations = v; }

    public double getMaxTemperatureC() { return maxTemperatureC; }
    public int getMinSystolic() { return minSystolic; }
    public int getMaxSystolic() { return maxSystolic; }
    public int getMinDiastolic() { return minDiastolic; }
    public int getMaxDiastolic() { return maxDiastolic; }

    public int getMinStockPerGroup() { return minStockPerGroup; }
    public void setMinStockPerGroup(int v) { this.minStockPerGroup = v; }

    public int getExpiryAlertDays() { return expiryAlertDays; }
    public void setExpiryAlertDays(int v) { this.expiryAlertDays = v; }
}
