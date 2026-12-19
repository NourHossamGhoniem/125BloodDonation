package com.bloodbank.model;

import com.bloodbank.enums.HospitalStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Hospital
 * Owner: Nour
 *
 * State machine (see docs/diagrams/state_hospital.puml):
 *   PENDING_VERIFICATION --verify()--> VERIFIED
 *   PENDING_VERIFICATION --reject()--> REJECTED
 *   REJECTED --resubmit()--> PENDING_VERIFICATION
 */
public class Hospital {

    private static int nextId = 1;

    private int hospitalId;
    private String name;
    private String address;
    private String licenseNumber;
    private HospitalStatus status;
    private String rejectionReason;
    private LocalDateTime registeredAt;
    private List<HospitalStaff> staff = new ArrayList<>();

    public Hospital(String name, String address, String licenseNumber) {
        this.hospitalId = nextId++;
        this.name = name;
        this.address = address;
        this.licenseNumber = licenseNumber;
        this.status = HospitalStatus.PENDING_VERIFICATION;
        this.registeredAt = LocalDateTime.now();
    }

    public void verify() {
        if (status != HospitalStatus.PENDING_VERIFICATION) {
            throw new IllegalStateException("Only pending hospitals can be verified (current status: " + status + ")");
        }
        status = HospitalStatus.VERIFIED;
        rejectionReason = null;
    }

    public void reject(String reason) {
        if (status != HospitalStatus.PENDING_VERIFICATION) {
            throw new IllegalStateException("Only pending hospitals can be rejected (current status: " + status + ")");
        }
        status = HospitalStatus.REJECTED;
        rejectionReason = reason;
    }

    /** Called when a rejected hospital fixes its data and applies again. */
    public void resubmit() {
        if (status != HospitalStatus.REJECTED) {
            throw new IllegalStateException("Only rejected hospitals can be resubmitted");
        }
        status = HospitalStatus.PENDING_VERIFICATION;
    }

    public boolean isVerified() {
        return status == HospitalStatus.VERIFIED;
    }

    public void addStaff(HospitalStaff member) {
        staff.add(member);
    }

    public List<HospitalStaff> getStaff() { return staff; }
    public int getHospitalId() { return hospitalId; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getLicenseNumber() { return licenseNumber; }
    public HospitalStatus getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
    public LocalDateTime getRegisteredAt() { return registeredAt; }

    @Override
    public String toString() {
        return name;
    }
}
