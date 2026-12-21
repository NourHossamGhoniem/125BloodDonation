package com.bloodbank.model;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.UnitStatus;

import java.time.LocalDate;


public class BloodUnit {

    private final String unitCode;
    private final BloodGroup bloodGroup;
    private final ComponentType component;
    private final LocalDate collectionDate;
    private final LocalDate expiryDate;
    private UnitStatus status = UnitStatus.QUARANTINED;
    private BloodBank bloodBank;
    private int donationId; // 0 for demo units

    public BloodUnit(String unitCode, BloodGroup bloodGroup, ComponentType component,
                     LocalDate collectionDate, LocalDate expiryDate) {
        if (expiryDate.isBefore(collectionDate)) {
            throw new IllegalArgumentException("Expiry date cannot be before collection date");
        }
        this.unitCode = unitCode;
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.collectionDate = collectionDate;
        this.expiryDate = expiryDate;
    }

    public boolean isExpired() {
        return isExpired(LocalDate.now());
    }

    /** A unit can be used through its expiry date and is expired the day after. */
    public boolean isExpired(LocalDate today) {
        return today.isAfter(expiryDate);
    }

    /** Can this unit be given to a patient with this blood group? Plasma uses the reversed ABO rule. */
    public boolean isCompatible(BloodGroup patientGroup) {
        String unit = bloodGroup.name().split("_")[0];
        String patient = patientGroup.name().split("_")[0];
        if (component == ComponentType.PLASMA) {
            return (!patient.contains("A") || unit.contains("A"))
                    && (!patient.contains("B") || unit.contains("B"));
        }
        boolean unitPositive = bloodGroup.name().endsWith("POS");
        boolean patientPositive = patientGroup.name().endsWith("POS");
        return (!unit.contains("A") || patient.contains("A"))
                && (!unit.contains("B") || patient.contains("B"))
                && (!unitPositive || patientPositive);
    }

    /** Moves the unit to a new status if the state diagram allows it (used by the inventory screens). */
    public void updateStatus(UnitStatus target, LocalDate today) {
        if (target == status) {
            throw new IllegalStateException("Unit " + unitCode + " is already " + status);
        }
        if (!status.canMoveTo(target)) {
            throw new IllegalStateException("Invalid status change for " + unitCode + ": " + status + " -> " + target);
        }
        if (status == UnitStatus.RESERVED && target == UnitStatus.AVAILABLE) {
            throw new IllegalStateException("A reserved unit is freed by cancelling its request");
        }
        if (target == UnitStatus.RESERVED) {
            throw new IllegalStateException("Units are reserved by a blood request, not by hand");
        }
        if ((target == UnitStatus.AVAILABLE || target == UnitStatus.DISPATCHED) && isExpired(today)) {
            throw new IllegalStateException("Unit " + unitCode + " is expired and cannot become " + target);
        }
        status = target;
    }

    public String getUnitCode() { return unitCode; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public ComponentType getComponent() { return component; }
    public LocalDate getCollectionDate() { return collectionDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public UnitStatus getStatus() { return status; }
    public BloodBank getBloodBank() { return bloodBank; }
    public int getDonationId() { return donationId; }

    /** Used by the request module (reserve / dispatch / cancel). */
    public void setStatus(UnitStatus status) { this.status = status; }
    void setBloodBank(BloodBank bloodBank) { this.bloodBank = bloodBank; }
    void setDonationId(int donationId) { this.donationId = donationId; }

    @Override
    public String toString() {
        return unitCode + " [" + bloodGroup.getLabel() + " " + component + ", exp " + expiryDate + ", " + status + "]";
    }
}
