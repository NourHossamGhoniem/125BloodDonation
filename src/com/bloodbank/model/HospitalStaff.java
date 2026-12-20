package com.bloodbank.model;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.RequestStatus;
import com.bloodbank.enums.UrgencyLevel;
import com.bloodbank.enums.UserRole;

import java.time.LocalDateTime;
import java.util.List;

public class HospitalStaff extends User {
    private String jobTitle;
    private Hospital hospital;

    public HospitalStaff(String name, String email, String phone, String passwordHash) {
        super(name, email, phone, passwordHash, UserRole.HOSPITAL_STAFF);
    }

    public HospitalStaff(String name, String email, String phone, String passwordHash,
                         String jobTitle, Hospital hospital) {
        this(name, email, phone, passwordHash);
        this.jobTitle = jobTitle;
        this.hospital = hospital;
    }

    public BloodRequest createRequest(int requestId, BloodBank bank, String patientRef,
                                      UrgencyLevel urgency, LocalDateTime requiredBy) {
        return new BloodRequest(requestId, this, bank, patientRef, urgency, requiredBy);
    }

    public void cancelRequest(BloodRequest request) { request.cancel(); }

    public RequestStatus trackRequest(BloodRequest request) { return request.getStatus(); }

    public int searchStock(List<BloodBank> banks, BloodGroup group, ComponentType component) {
        int count = 0;
        for (BloodBank bank : banks) {
            for (BloodUnit u : bank.getAvailableUnits()) {
                if (u.getBloodGroup() == group && u.getComponent() == component && !u.isExpired()) count++;
            }
        }
        return count;
    }

    public void confirmReceipt(BloodRequest request) { request.markDelivered(); }

    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public Hospital getHospital() { return hospital; }
    public void setHospital(Hospital hospital) { this.hospital = hospital; }
}