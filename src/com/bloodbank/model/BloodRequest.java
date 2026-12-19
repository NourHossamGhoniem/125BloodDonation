package com.bloodbank.model;

import com.bloodbank.enums.RequestStatus;
import com.bloodbank.enums.UnitStatus;
import com.bloodbank.enums.UrgencyLevel;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A request for blood for one patient. (Sara)
 * Lifecycle: PENDING -> APPROVED | PARTIALLY_FULFILLED | REJECTED | CANCELLED,
 *            APPROVED/PARTIALLY_FULFILLED -> DISPATCHED (or CANCELLED), DISPATCHED -> DELIVERED.
 */
public class BloodRequest {
    private final int requestId;
    private final LocalDateTime requestDate;
    private final String patientRef;
    private final UrgencyLevel urgency;
    private final LocalDateTime requiredBy;
    private RequestStatus status;

    private final HospitalStaff requestedBy;
    private final BloodBank bloodBank;
    private final List<RequestItem> items = new ArrayList<>();
    private final List<BloodUnit> allocatedUnits = new ArrayList<>();
    private Delivery delivery;
    private String emergencyReason;
    private String rejectReason;

    public BloodRequest(int requestId, HospitalStaff requestedBy, BloodBank bloodBank,
                        String patientRef, UrgencyLevel urgency, LocalDateTime requiredBy) {
        this.requestId = requestId;
        this.requestedBy = requestedBy;
        this.bloodBank = bloodBank;
        this.patientRef = patientRef;
        this.urgency = urgency;
        this.requiredBy = requiredBy;
        this.requestDate = LocalDateTime.now();
        this.status = RequestStatus.PENDING;
    }

    // ---------- items ----------
    public void addItem(RequestItem item) {
        requireStatus("add items", RequestStatus.PENDING);
        items.add(item);
    }

    public int totalRequested() {
        int t = 0;
        for (RequestItem i : items) t += i.getQuantity();
        return t;
    }

    public int totalAllocated() { return allocatedUnits.size(); }

    public boolean isFulfilled() { return totalAllocated() >= totalRequested(); }

    // ---------- allocation (BR-03, NFR-16) ----------
    /** Reserves the units for this request. All-or-nothing. */
    public void allocate(List<BloodUnit> units) {
        requireStatus("allocate units", RequestStatus.PENDING);
        for (BloodUnit u : units) {
            if (u.getStatus() != UnitStatus.AVAILABLE || u.isExpired())
                throw new IllegalStateException("Unit " + u.getUnitCode() + " is not available (already reserved, expired or unsafe).");
        }
        for (BloodUnit u : units) {
            setUnitStatus(u, UnitStatus.RESERVED);
            allocatedUnits.add(u);
        }
    }

    // ---------- status changes ----------
    public void approve() {
        requireStatus("approve", RequestStatus.PENDING);
        if (!isFulfilled()) throw new IllegalStateException("Not enough units allocated - use partial approval.");
        status = RequestStatus.APPROVED;
    }

    public void partiallyApprove() {
        requireStatus("partially approve", RequestStatus.PENDING);
        if (allocatedUnits.isEmpty()) throw new IllegalStateException("No units allocated.");
        status = RequestStatus.PARTIALLY_FULFILLED;
    }

    public void reject(String reason) {
        requireStatus("reject", RequestStatus.PENDING);
        if (reason == null || reason.trim().isEmpty()) throw new IllegalArgumentException("A rejection reason is required.");
        rejectReason = reason.trim();
        status = RequestStatus.REJECTED;
    }

    /** Only allowed before dispatch. Reserved units go back to stock. */
    public void cancel() {
        if (status == RequestStatus.DISPATCHED || status == RequestStatus.DELIVERED
                || status == RequestStatus.REJECTED || status == RequestStatus.CANCELLED)
            throw new IllegalStateException("Request is " + status + " and can no longer be cancelled.");
        for (BloodUnit u : allocatedUnits) setUnitStatus(u, UnitStatus.AVAILABLE);
        allocatedUnits.clear();
        status = RequestStatus.CANCELLED;
    }

    public Delivery dispatchUnits() {
        requireStatus("dispatch", RequestStatus.APPROVED, RequestStatus.PARTIALLY_FULFILLED);
        for (BloodUnit u : allocatedUnits) setUnitStatus(u, UnitStatus.DISPATCHED);
        delivery = new Delivery();
        status = RequestStatus.DISPATCHED;
        return delivery;
    }

    public void markDelivered() {
        requireStatus("confirm receipt", RequestStatus.DISPATCHED);
        delivery.markDelivered();
        status = RequestStatus.DELIVERED;
    }

    // ---------- helpers ----------
    private void requireStatus(String action, RequestStatus... allowed) {
        for (RequestStatus s : allowed) if (status == s) return;
        throw new IllegalStateException("Cannot " + action + " a request that is " + status + ".");
    }

    /** The ONLY place that changes a unit's status (adjust here if Kareem's method name differs). */
    private static void setUnitStatus(BloodUnit unit, UnitStatus s) { unit.setStatus(s); }

    // ---------- getters ----------
    public int getRequestId() { return requestId; }
    public LocalDateTime getRequestDate() { return requestDate; }
    public String getPatientRef() { return patientRef; }
    public UrgencyLevel getUrgency() { return urgency; }
    public LocalDateTime getRequiredBy() { return requiredBy; }
    public RequestStatus getStatus() { return status; }
    public HospitalStaff getRequestedBy() { return requestedBy; }
    public Hospital getHospital() { return requestedBy.getHospital(); }
    public BloodBank getBloodBank() { return bloodBank; }
    public List<RequestItem> getItems() { return Collections.unmodifiableList(items); }
    public List<BloodUnit> getAllocatedUnits() { return Collections.unmodifiableList(allocatedUnits); }
    public Delivery getDelivery() { return delivery; }
    public String getEmergencyReason() { return emergencyReason; }
    public void setEmergencyReason(String r) { this.emergencyReason = r; }
    public String getRejectReason() { return rejectReason; }

    @Override
    public String toString() { return "#" + requestId + " " + urgency + " " + patientRef; }
}
