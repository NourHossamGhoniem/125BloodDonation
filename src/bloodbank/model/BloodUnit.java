package bloodbank.model;

import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;
import bloodbank.shared.UnitStatus;

import java.time.LocalDate;
import java.util.Objects;

/**
 * One bag of one blood component (domain model: BloodUnit).
 * All status changes go through this class, so the state diagram cannot be bypassed.
 */
public class BloodUnit {
    private final String unitCode;
    private final BloodGroup bloodGroup;
    private final ComponentType component;
    private final LocalDate collectionDate;
    private final LocalDate expiryDate;
    private final int bankId;
    private final int donationId; // 0 for seeded/demo units
    private UnitStatus status;
    private Integer reservedForRequestId;

    public BloodUnit(String unitCode, BloodGroup bloodGroup, ComponentType component,
                     LocalDate collectionDate, LocalDate expiryDate,
                     UnitStatus initialStatus, int bankId, int donationId) {
        this.unitCode = Objects.requireNonNull(unitCode);
        this.bloodGroup = Objects.requireNonNull(bloodGroup);
        this.component = Objects.requireNonNull(component);
        this.collectionDate = Objects.requireNonNull(collectionDate);
        this.expiryDate = Objects.requireNonNull(expiryDate);
        this.status = Objects.requireNonNull(initialStatus);
        if (expiryDate.isBefore(collectionDate)) {
            throw new IllegalArgumentException("Expiry date cannot be before collection date");
        }
        this.bankId = bankId;
        this.donationId = donationId;
    }

    // ---------- Phase 1 methods ----------

    public boolean isExpired() {
        return isExpired(LocalDate.now());
    }

    /** A unit is usable through its expiry date and expired the day after. */
    public boolean isExpired(LocalDate today) {
        return today.isAfter(expiryDate);
    }

    /**
     * UC-27 / BR-03: can this unit be given to a patient of {@code patientGroup}?
     * Red cells follow the Phase 1 table; plasma and platelets use the reversed ABO rule;
     * whole blood must be the identical group (our safe assumption).
     */
    public boolean isCompatible(BloodGroup patientGroup) {
        switch (component) {
            case RED_CELLS:
                return patientGroup.canReceiveRedCellsFrom(bloodGroup);
            case PLASMA:
            case PLATELETS:
                return patientGroup.canReceivePlasmaFrom(bloodGroup);
            case WHOLE_BLOOD:
                return patientGroup == bloodGroup;
            default:
                return false;
        }
    }

    public void updateStatus(UnitStatus target) {
        updateStatus(target, LocalDate.now());
    }

    /** Moves the unit to a new status if the state diagram allows it. */
    public void updateStatus(UnitStatus target, LocalDate today) {
        if (target == status) {
            throw new IllegalStateException("Unit " + unitCode + " is already " + status);
        }
        if (!status.canMoveTo(target)) {
            throw new IllegalStateException("Invalid status change for " + unitCode + ": " + status + " -> " + target);
        }
        if (status == UnitStatus.RESERVED && target == UnitStatus.AVAILABLE) {
            throw new IllegalStateException("A reserved unit can only be freed by cancelling its request (use release())");
        }
        if (target == UnitStatus.RESERVED) {
            throw new IllegalStateException("Use reserve(requestId) to reserve a unit");
        }
        boolean needsValidUnit = target == UnitStatus.AVAILABLE || target == UnitStatus.DISPATCHED;
        if (needsValidUnit && isExpired(today)) {
            throw new IllegalStateException("Unit " + unitCode + " is expired and cannot become " + target);
        }
        status = target;
        if (target != UnitStatus.DISPATCHED && target != UnitStatus.USED) {
            reservedForRequestId = null;
        }
    }

    // ---------- Added in Phase 2 (needed by Sara's request module) ----------

    public void reserve(int requestId) {
        reserve(requestId, LocalDate.now());
    }

    /** FR-34 / NFR-16: only an AVAILABLE, unexpired unit can be reserved, and only for one request. */
    public void reserve(int requestId, LocalDate today) {
        if (status != UnitStatus.AVAILABLE) {
            throw new IllegalStateException("Unit " + unitCode + " is " + status + " and cannot be reserved");
        }
        if (isExpired(today)) {
            throw new IllegalStateException("Unit " + unitCode + " is expired and cannot be reserved");
        }
        status = UnitStatus.RESERVED;
        reservedForRequestId = requestId;
    }

    public void release() {
        release(LocalDate.now());
    }

    /** Request cancelled or rejected: the unit returns to stock (or EXPIRED if it expired meanwhile). */
    public void release(LocalDate today) {
        if (status != UnitStatus.RESERVED) {
            throw new IllegalStateException("Unit " + unitCode + " is " + status + ", not RESERVED");
        }
        status = isExpired(today) ? UnitStatus.EXPIRED : UnitStatus.AVAILABLE;
        reservedForRequestId = null;
    }

    public String getUnitCode() { return unitCode; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public ComponentType getComponent() { return component; }
    public LocalDate getCollectionDate() { return collectionDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public UnitStatus getStatus() { return status; }
    public int getBankId() { return bankId; }
    public int getDonationId() { return donationId; }
    public Integer getReservedForRequestId() { return reservedForRequestId; }

    @Override
    public String toString() {
        return unitCode + " [" + bloodGroup + " " + component + ", exp " + expiryDate + ", " + status + "]";
    }
}
