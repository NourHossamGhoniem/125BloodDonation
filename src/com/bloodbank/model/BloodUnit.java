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

    public BloodUnit(String unitCode, BloodGroup bloodGroup, ComponentType component,
                     LocalDate collectionDate, LocalDate expiryDate) {
        this.unitCode = unitCode;
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.collectionDate = collectionDate;
        this.expiryDate = expiryDate;
    }

    public boolean isExpired() {
        return LocalDate.now().isAfter(expiryDate);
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

    public String getUnitCode() { return unitCode; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public ComponentType getComponent() { return component; }
    public LocalDate getCollectionDate() { return collectionDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public UnitStatus getStatus() { return status; }

    public void setStatus(UnitStatus status) { this.status = status; }
}
