package com.bloodbank.controller;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.UnitStatus;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodUnit;
import com.bloodbank.model.User;
import com.bloodbank.repository.BloodUnitRepository;
import com.bloodbank.repository.DataStore;
import com.bloodbank.service.AuthService;
import com.bloodbank.service.NotificationService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * UC-23 (Manage Blood Inventory), UC-24 (Discard Expired / Unsafe Units) and
 * UC-25 (Low Stock / Expiry Alerts).
 */
public class InventoryController {

    private static final InventoryController INSTANCE = new InventoryController();

    public static InventoryController getInstance() {
        return INSTANCE;
    }

    private final BloodUnitRepository units = BloodUnitRepository.getInstance();

    private InventoryController() {
    }

    /** What the expiry check found, so the screen can show it. */
    public static class ExpiryCheckResult {
        public final List<BloodUnit> newlyExpired;
        public final List<BloodUnit> expiringSoon;
        public final List<BloodGroup> lowStockGroups;

        ExpiryCheckResult(List<BloodUnit> newlyExpired, List<BloodUnit> expiringSoon, List<BloodGroup> lowStockGroups) {
            this.newlyExpired = newlyExpired;
            this.expiringSoon = expiringSoon;
            this.lowStockGroups = lowStockGroups;
        }
    }

    private static String actor() {
        User u = AuthService.getInstance().getCurrentUser();
        return u == null ? "SYSTEM" : u.getEmail();
    }

    public int getMinStockPerGroup() {
        return DataStore.getInstance().getConfig().getInt("stock.lowThreshold");
    }

    public int getExpiryAlertDays() {
        return DataStore.getInstance().getConfig().getInt("unit.expiryWarningDays");
    }

    // ---------- UC-23: view and update stock ----------

    public Map<BloodGroup, Map<ComponentType, Integer>> getStockSummary(BloodBank bank) {
        return bank.getStockSummary();
    }

    public List<BloodGroup> getLowStockGroups(BloodBank bank) {
        return bank.getLowStockGroups(getMinStockPerGroup());
    }

    public List<BloodUnit> getExpiringSoon(BloodBank bank) {
        return bank.getExpiringWithin(getExpiryAlertDays());
    }

    /** All units of a bank, filtered by part of the unit code. Soonest expiry first. */
    public List<BloodUnit> searchUnits(BloodBank bank, String codeFilter) {
        String f = codeFilter == null ? "" : codeFilter.trim().toUpperCase();
        List<BloodUnit> result = new ArrayList<>();
        for (BloodUnit u : bank.getAllUnits()) {
            if (f.isEmpty() || u.getUnitCode().toUpperCase().contains(f)) {
                result.add(u);
            }
        }
        result.sort(Comparator.comparing(BloodUnit::getExpiryDate).thenComparing(BloodUnit::getUnitCode));
        return result;
    }

    public BloodUnit findUnit(String unitCode) {
        return units.findById(unitCode)
                .orElseThrow(() -> new IllegalArgumentException("No unit with code " + unitCode));
    }

    /** UC-23: staff change a unit's status; the state diagram decides what is allowed. */
    public BloodUnit changeStatus(String unitCode, UnitStatus newStatus, String reason) {
        BloodUnit unit = findUnit(unitCode);
        UnitStatus old = unit.getStatus();
        unit.updateStatus(newStatus, LocalDate.now());
        logChange(unit, old, reason);
        if (unit.getBloodBank() != null) {
            alertIfLowStock(unit.getBloodBank());
        }
        return unit;
    }

    /** UC-24: discard an expired or unsafe unit. A reason is required. */
    public BloodUnit discardUnit(String unitCode, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("A reason is required to discard a unit");
        }
        return changeStatus(unitCode, UnitStatus.DISCARDED, reason.trim());
    }

    // ---------- UC-25 / FR-25 / FR-26 / FR-27 ----------

    /** Expires old units, then alerts the staff about units expiring soon and low stock. */
    public ExpiryCheckResult runExpiryCheck(BloodBank bank) {
        NotificationService notifications = NotificationService.getInstance();
        List<BloodUnit> expired = bank.removeExpired();
        for (BloodUnit u : expired) {
            logChange(u, null, "expiry date " + u.getExpiryDate() + " passed");
        }
        if (!expired.isEmpty()) {
            notifications.notifyBankStaff(bank, expired.size() + " unit(s) expired and were removed from stock.");
        }
        List<BloodUnit> soon = getExpiringSoon(bank);
        if (!soon.isEmpty()) {
            notifications.notifyBankStaff(bank, soon.size() + " unit(s) will expire within "
                    + getExpiryAlertDays() + " days, first: " + soon.get(0));
        }
        List<BloodGroup> low = getLowStockGroups(bank);
        if (!low.isEmpty()) {
            notifications.notifyBankStaff(bank, lowStockText(low));
        }
        return new ExpiryCheckResult(expired, soon, low);
    }

    /** Runs the expiry check for every blood bank (called once when the app starts). */
    public void runDailyCheck() {
        for (BloodBank bank : new ArrayList<>(DataStore.getInstance().getBloodBanks())) {
            runExpiryCheck(bank);
        }
    }

    private void alertIfLowStock(BloodBank bank) {
        List<BloodGroup> low = getLowStockGroups(bank);
        if (!low.isEmpty()) {
            NotificationService.getInstance().notifyBankStaff(bank, lowStockText(low));
        }
    }

    private String lowStockText(List<BloodGroup> low) {
        StringBuilder sb = new StringBuilder();
        for (BloodGroup g : low) {
            sb.append(sb.length() == 0 ? "" : ", ").append(g.getLabel());
        }
        return "LOW STOCK for " + sb + " (minimum " + getMinStockPerGroup() + " per group).";
    }

    private void logChange(BloodUnit unit, UnitStatus old, String reason) {
        String from = old == null ? "" : old + " ";
        DataStore.getInstance().addLog(actor(), "UNIT_STATUS_CHANGED", unit.getUnitCode() + " " + from + "-> "
                + unit.getStatus() + (reason == null || reason.isEmpty() ? "" : " (" + reason + ")"));
    }
}
