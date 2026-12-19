package com.bloodbank.controller;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.RequestStatus;
import com.bloodbank.enums.UnitStatus;
import com.bloodbank.enums.UrgencyLevel;
import com.bloodbank.model.*;
import com.bloodbank.repository.BloodRequestRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Business logic for hospital requests and blood-bank processing (UC-12..18, UC-26..28, UC-30). (Sara) */
public class RequestController {
    private final BloodRequestRepository repo;
    private final Notifier notifier;

    public RequestController(BloodRequestRepository repo, Notifier notifier) {
        this.repo = repo;
        this.notifier = notifier;
    }

    /** One row of the stock-search result table. */
    public static class StockRow {
        public final String bankName;
        public final BloodGroup group;
        public final ComponentType component;
        public final int count;
        public final LocalDate earliestExpiry;

        StockRow(String bankName, BloodGroup g, ComponentType c, int count, LocalDate earliest) {
            this.bankName = bankName; this.group = g; this.component = c;
            this.count = count; this.earliestExpiry = earliest;
        }
    }

    // ================= Hospital side =================

    /** FR-28: search available stock. Pass null group/component for "any", blank city for "any city". */
    public List<StockRow> searchStock(List<BloodBank> banks, BloodGroup group, ComponentType component, String city) {
        List<StockRow> rows = new ArrayList<>();
        for (BloodBank bank : banks) {
            if (city != null && !city.trim().isEmpty()
                    && !bank.getAddress().toLowerCase().contains(city.trim().toLowerCase())) continue;
            for (BloodGroup g : BloodGroup.values()) {
                if (group != null && g != group) continue;
                for (ComponentType c : ComponentType.values()) {
                    if (component != null && c != component) continue;
                    int count = 0;
                    LocalDate earliest = null;
                    for (BloodUnit u : bank.getAvailableUnits()) {
                        if (u.getBloodGroup() == g && u.getComponent() == c && !u.isExpired()) {
                            count++;
                            if (earliest == null || u.getExpiryDate().isBefore(earliest)) earliest = u.getExpiryDate();
                        }
                    }
                    if (count > 0) rows.add(new StockRow(bank.getName(), g, c, count, earliest));
                }
            }
        }
        return rows;
    }

    /** FR-29 / UC-14 / UC-15. Throws IllegalArgumentException or IllegalStateException with a user-friendly message. */
    public BloodRequest submitRequest(HospitalStaff staff, BloodBank bank, String patientRef,
                                      UrgencyLevel urgency, LocalDateTime requiredBy,
                                      List<RequestItem> items, String emergencyReason) {
        Hospital hospital = staff.getHospital();
        if (hospital == null || !hospital.isVerified())
            throw new IllegalStateException("Your hospital is not verified yet. Requests are blocked until the administrator verifies it.");
        if (bank == null) throw new IllegalArgumentException("Please choose a blood bank.");
        if (patientRef == null || patientRef.trim().isEmpty()) throw new IllegalArgumentException("Patient reference is required.");
        if (urgency == null) throw new IllegalArgumentException("Please choose an urgency level.");
        if (items == null || items.isEmpty()) throw new IllegalArgumentException("Add at least one blood item.");
        for (RequestItem i : items)
            if (i.getQuantity() <= 0) throw new IllegalArgumentException("Quantity must be greater than zero.");
        if (requiredBy == null || !requiredBy.isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Required-by time must be in the future.");
        if (urgency == UrgencyLevel.EMERGENCY && (emergencyReason == null || emergencyReason.trim().isEmpty()))
            throw new IllegalArgumentException("An emergency request needs a short reason.");

        BloodRequest req = staff.createRequest(repo.nextId(), bank, patientRef.trim(), urgency, requiredBy);
        for (RequestItem i : items) req.addItem(i);
        if (urgency == UrgencyLevel.EMERGENCY) req.setEmergencyReason(emergencyReason.trim());
        repo.save(req);

        String prefix = (urgency == UrgencyLevel.EMERGENCY) ? "EMERGENCY request" : "New request";
        notifier.send("BANK_STAFF:" + bank.getBankId(),
                prefix + " #" + req.getRequestId() + " from " + hospital.getName() + " (patient " + req.getPatientRef() + ")");
        return req;
    }

    /** FR-30: cancel before dispatch. */
    public void cancelRequest(BloodRequest req) {
        req.cancel();
        notifier.send("BANK_STAFF:" + req.getBloodBank().getBankId(), statusText(req));
    }

    /** FR-38: hospital confirms the units arrived. */
    public void confirmReceipt(BloodRequest req) {
        req.getRequestedBy().confirmReceipt(req);
        notifier.send("BANK_STAFF:" + req.getBloodBank().getBankId(), statusText(req));
    }

    public List<BloodRequest> getRequestsOfHospital(Hospital h) {
        List<BloodRequest> list = repo.findByHospital(h);
        list.sort(Comparator.comparingInt(BloodRequest::getRequestId).reversed());
        return list;
    }

    // ================= Blood bank side =================

    /** FR-31 / BR-05: open requests, EMERGENCY first, then URGENT, then ROUTINE (earliest deadline first). */
    public List<BloodRequest> getQueue(BloodBank bank) {
        List<BloodRequest> queue = new ArrayList<>();
        for (BloodRequest r : repo.findByBank(bank)) {
            RequestStatus s = r.getStatus();
            if (s == RequestStatus.PENDING || s == RequestStatus.APPROVED || s == RequestStatus.PARTIALLY_FULFILLED)
                queue.add(r);
        }
        queue.sort(Comparator.<BloodRequest>comparingInt(r -> -r.getUrgency().ordinal())
                .thenComparing(BloodRequest::getRequiredBy));
        return queue;
    }

    /** FR-32 / BR-03 / BR-04: compatible AVAILABLE units, first-expire-first-out. */
    public List<BloodUnit> getCompatibleUnits(BloodRequest req, List<BloodUnit> stock) {
        List<BloodUnit> out = new ArrayList<>();
        for (BloodUnit u : stock) {
            if (u.getStatus() != UnitStatus.AVAILABLE || u.isExpired()) continue;
            for (RequestItem item : req.getItems()) {
                if (u.getComponent() == item.getComponent() && u.isCompatible(item.getBloodGroup())) {
                    out.add(u);
                    break;
                }
            }
        }
        out.sort(Comparator.comparing(BloodUnit::getExpiryDate));
        return out;
    }

    /** FR-33 / FR-34: reserve the chosen units, then approve (all covered) or partially approve. */
    public void approveRequest(BloodRequest req, List<BloodUnit> chosenUnits) {
        if (chosenUnits == null || chosenUnits.isEmpty())
            throw new IllegalArgumentException("Select at least one unit.");
        req.allocate(chosenUnits);
        if (req.isFulfilled()) req.approve(); else req.partiallyApprove();
        notifyHospital(req);
    }

    /** FR-33: reject with a reason. */
    public void rejectRequest(BloodRequest req, String reason) {
        req.reject(reason);
        notifier.send("HOSPITAL:" + req.getHospital().getHospitalId(),
                statusText(req) + " Reason: " + req.getRejectReason());
    }

    /** FR-37: dispatch the reserved units. */
    public Delivery dispatch(BloodRequest req) {
        Delivery d = req.dispatchUnits();
        notifyHospital(req);
        return d;
    }

    // ================= helpers =================
    private void notifyHospital(BloodRequest req) {
        notifier.send("HOSPITAL:" + req.getHospital().getHospitalId(), statusText(req));
    }

    private String statusText(BloodRequest req) {
        return "Request #" + req.getRequestId() + " is now " + req.getStatus() + ".";
    }
}
