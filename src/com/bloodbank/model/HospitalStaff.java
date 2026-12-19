package com.bloodbank.model;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.RequestStatus;
import com.bloodbank.enums.UrgencyLevel;

import java.time.LocalDateTime;
import java.util.List;

/** Doctor / nurse / lab employee of a hospital who requests blood. (Sara) */
public class HospitalStaff extends User {
    private String jobTitle;
    private Hospital hospital;

    public HospitalStaff(int userId, String name, String email, String phone,
                         String password, String jobTitle, Hospital hospital) {
        super(userId, name, email, phone, password);
        this.jobTitle = jobTitle;
        this.hospital = hospital;
    }

    /** Builds a new PENDING request. Validation is done by RequestController. */
    public BloodRequest createRequest(int requestId, BloodBank bank, String patientRef,
                                      UrgencyLevel urgency, LocalDateTime requiredBy) {
        return new BloodRequest(requestId, this, bank, patientRef, urgency, requiredBy);
    }

    public void cancelRequest(BloodRequest request) { request.cancel(); }

    public RequestStatus trackRequest(BloodRequest request) { return request.getStatus(); }

    /** How many AVAILABLE, non-expired units match across the given banks. */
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
    public Hospital getHospital() { return hospital; }
}
