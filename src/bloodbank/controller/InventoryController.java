package bloodbank.controller;

import bloodbank.integration.AuditLog;
import bloodbank.integration.NotificationService;
import bloodbank.model.BloodBank;
import bloodbank.model.BloodUnit;
import bloodbank.repo.BloodBankRepository;
import bloodbank.repo.BloodUnitRepository;
import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;
import bloodbank.shared.SystemConfig;
import bloodbank.shared.UnitStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * UC-23 (Manage Blood Inventory), UC-24 (Discard Expired / Unsafe Units), UC-25 (Low Stock / Expiry Alerts).
 * Also the ONLY entry point Sara's request module uses to touch units:
 * findCompatibleUnits, reserveUnit, releaseUnit, markDispatched, markUsed.
 */
public class InventoryController {
    private final BloodUnitRepository units;
    private final BloodBankRepository banks;
    private final SystemConfig config;
    private final AuditLog audit;
    private final NotificationService notifications;

    public InventoryController(BloodUnitRepository units, BloodBankRepository banks, SystemConfig config,
                               AuditLog audit, NotificationService notifications) {
        this.units = units;
        this.banks = banks;
        this.config = config;
        this.audit = audit;
        this.notifications = notifications;
    }

    /** Result of the daily check, so the UI can show what happened. */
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

    // ---------------- UC-23: view and update stock ----------------

    public Map<BloodGroup, Map<ComponentType, Integer>> getStockSummary(BloodBank bank) {
        return bank.getStockSummary(LocalDate.now());
    }

    public List<BloodGroup> getLowStockGroups(BloodBank bank) {
        return bank.getLowStockGroups(config.getMinStockPerGroup(), LocalDate.now());
    }

    public int getMinStockPerGroup() {
        return config.getMinStockPerGroup();
    }

    public int getExpiryAlertDays() {
        return config.getExpiryAlertDays();
    }

    public List<BloodUnit> getExpiringSoon(BloodBank bank) {
        return bank.getExpiringWithin(config.getExpiryAlertDays(), LocalDate.now());
    }

    /** All units of a bank, optionally filtered by (part of) the unit code. Soonest expiry first. */
    public List<BloodUnit> searchUnits(BloodBank bank, String codeFilter) {
        String f = codeFilter == null ? "" : codeFilter.trim().toUpperCase();
        return bank.getAllUnits().stream()
                .filter(u -> f.isEmpty() || u.getUnitCode().toUpperCase().contains(f))
                .sorted(Comparator.comparing(BloodUnit::getExpiryDate).thenComparing(BloodUnit::getUnitCode))
                .collect(Collectors.toList());
    }

    public BloodUnit findUnit(String unitCode) {
        return units.findByCode(unitCode)
                .orElseThrow(() -> new IllegalArgumentException("No unit with code " + unitCode));
    }

    /** UC-23 step 4: staff change a unit's status (the state diagram decides what is allowed). */
    public BloodUnit changeStatus(String staffId, String unitCode, UnitStatus newStatus, String reason) {
        if (newStatus == UnitStatus.RESERVED) {
            throw new IllegalStateException("Units are reserved by a blood request, not by hand");
        }
        BloodUnit unit = findUnit(unitCode);
        UnitStatus old = unit.getStatus();
        unit.updateStatus(newStatus, LocalDate.now());
        logChange(staffId, unit, old, reason);
        alertIfLowStock(unit.getBankId());
        return unit;
    }

    /** UC-24: discard an expired or unsafe unit. A reason is mandatory. */
    public BloodUnit discardUnit(String staffId, String unitCode, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("A reason is required to discard a unit");
        }
        return changeStatus(staffId, unitCode, UnitStatus.DISCARDED, reason.trim());
    }

    // ---------------- UC-25 / FR-25 / FR-26 / FR-27: automatic checks ----------------

    /** Run daily (and from the inventory screen): expire old units, then alert about expiry and low stock. */
    public ExpiryCheckResult runExpiryCheck(String actor, BloodBank bank) {
        LocalDate today = LocalDate.now();
        List<BloodUnit> expired = bank.removeExpired(today);
        for (BloodUnit u : expired) {
            logChange(actor, u, null, "expiry date " + u.getExpiryDate() + " passed");
        }
        if (!expired.isEmpty()) {
            notifications.notifyBankStaff(bank, expired.size() + " unit(s) expired and were removed from stock.");
        }
        List<BloodUnit> soon = bank.getExpiringWithin(config.getExpiryAlertDays(), today);
        if (!soon.isEmpty()) {
            notifications.notifyBankStaff(bank, soon.size() + " unit(s) will expire within "
                    + config.getExpiryAlertDays() + " days, first: " + soon.get(0));
        }
        List<BloodGroup> low = bank.getLowStockGroups(config.getMinStockPerGroup(), today);
        if (!low.isEmpty()) {
            notifications.notifyBankStaff(bank, "LOW STOCK for " + low + " (minimum " + config.getMinStockPerGroup() + ").");
        }
        return new ExpiryCheckResult(expired, soon, low);
    }

    private void alertIfLowStock(int bankId) {
        banks.findById(bankId).ifPresent(bank -> {
            List<BloodGroup> low = bank.getLowStockGroups(config.getMinStockPerGroup(), LocalDate.now());
            if (!low.isEmpty()) {
                notifications.notifyBankStaff(bank, "LOW STOCK for " + low + " (minimum " + config.getMinStockPerGroup() + ").");
            }
        });
    }

    // ---------------- API for Sara's request module (UC-26 to UC-30) ----------------

    /**
     * UC-27 Check Blood Compatibility + FR-32 / BR-04: AVAILABLE, unexpired, compatible units of the
     * requested component, with the units that expire FIRST at the top (first-expire, first-out).
     */
    public List<BloodUnit> findCompatibleUnits(BloodBank bank, BloodGroup patientGroup, ComponentType component) {
        LocalDate today = LocalDate.now();
        List<BloodUnit> result = new ArrayList<>();
        for (BloodUnit u : bank.getAvailableUnits(today)) {
            if (u.getComponent() == component && u.isCompatible(patientGroup)) result.add(u);
        }
        result.sort(Comparator.comparing(BloodUnit::getExpiryDate).thenComparing(BloodUnit::getUnitCode));
        return result;
    }

    /** UC-28 Allocate Blood Units / FR-34: one unit can be reserved for only one request (NFR-16). */
    public BloodUnit reserveUnit(String staffId, String unitCode, int requestId) {
        BloodUnit unit = findUnit(unitCode);
        unit.reserve(requestId, LocalDate.now());
        audit.record(staffId, "UNIT_STATUS_CHANGED", unit.getUnitCode() + " AVAILABLE -> RESERVED (request " + requestId + ")");
        return unit;
    }

    /** Request cancelled or rejected: put the unit back in stock. */
    public BloodUnit releaseUnit(String staffId, String unitCode) {
        BloodUnit unit = findUnit(unitCode);
        Integer requestId = unit.getReservedForRequestId();
        unit.release(LocalDate.now());
        audit.record(staffId, "UNIT_STATUS_CHANGED", unit.getUnitCode() + " RESERVED -> " + unit.getStatus()
                + " (request " + requestId + " released it)");
        alertIfLowStock(unit.getBankId());
        return unit;
    }

    /** UC-30: units leave the blood bank. */
    public BloodUnit markDispatched(String staffId, String unitCode) {
        return moveAndLog(staffId, unitCode, UnitStatus.DISPATCHED, "dispatched to hospital");
    }

    /** UC-18: the hospital confirmed receipt/transfusion, so the unit is used. */
    public BloodUnit markUsed(String staffId, String unitCode) {
        return moveAndLog(staffId, unitCode, UnitStatus.USED, "used by hospital");
    }

    private BloodUnit moveAndLog(String staffId, String unitCode, UnitStatus target, String reason) {
        BloodUnit unit = findUnit(unitCode);
        UnitStatus old = unit.getStatus();
        unit.updateStatus(target, LocalDate.now());
        logChange(staffId, unit, old, reason);
        return unit;
    }

    private void logChange(String actor, BloodUnit unit, UnitStatus old, String reason) {
        String from = old == null ? "" : old + " ";
        audit.record(actor, "UNIT_STATUS_CHANGED", unit.getUnitCode() + " " + from + "-> " + unit.getStatus()
                + (reason == null || reason.isEmpty() ? "" : " (" + reason + ")"));
    }
}
