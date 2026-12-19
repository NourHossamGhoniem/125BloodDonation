package com.bloodbank.controller;

import com.bloodbank.enums.HospitalStatus;
import com.bloodbank.enums.NotificationChannel;
import com.bloodbank.enums.UserRole;
import com.bloodbank.model.*;
import com.bloodbank.repository.DataStore;
import com.bloodbank.service.AuthService;
import com.bloodbank.service.NotificationService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AdminController - business logic for the administrator screens.
 * Owner: Nour
 *
 * Implements the Administrator operations from the class diagram:
 * verifyHospital, manageUser, configureRule, generateReport.
 * Every change is written to the audit log.
 */
public class AdminController {

    public static final String REPORT_USERS = "User Summary";
    public static final String REPORT_HOSPITALS = "Hospital Verification";
    public static final String REPORT_AUDIT = "Audit Activity";
    public static final String REPORT_NOTIFICATIONS = "Notification Delivery";
    public static final String[] REPORT_TYPES = {REPORT_USERS, REPORT_HOSPITALS, REPORT_AUDIT, REPORT_NOTIFICATIONS};

    private final DataStore store = DataStore.getInstance();
    private final NotificationService notifier = NotificationService.getInstance();
    private final AuthService auth = AuthService.getInstance();

    private String actor() {
        User u = auth.getCurrentUser();
        return u == null ? "SYSTEM" : u.getEmail();
    }

    // ================= Hospitals =================

    /** filter = null means all hospitals. */
    public List<Hospital> getHospitals(HospitalStatus filter) {
        List<Hospital> result = new ArrayList<>();
        for (Hospital h : store.getHospitals()) {
            if (filter == null || h.getStatus() == filter) {
                result.add(h);
            }
        }
        return result;
    }

    public void verifyHospital(Hospital hospital) {
        hospital.verify(); // throws if not pending
        store.addLog(actor(), "HOSPITAL_VERIFIED", hospital.getName() + " (" + hospital.getLicenseNumber() + ")");
        for (HospitalStaff staff : hospital.getStaff()) {
            notifier.notifyUser(staff, "Your hospital " + hospital.getName() + " has been verified. You can now log in.");
        }
    }

    public void rejectHospital(Hospital hospital, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("A rejection reason is required.");
        }
        hospital.reject(reason.trim()); // throws if not pending
        store.addLog(actor(), "HOSPITAL_REJECTED", hospital.getName() + ": " + reason.trim());
        for (HospitalStaff staff : hospital.getStaff()) {
            notifier.notifyUser(staff, "Your hospital " + hospital.getName() + " was rejected. Reason: " + reason.trim());
        }
    }

    // ================= Users =================

    public List<User> searchUsers(String text) {
        List<User> result = new ArrayList<>();
        String t = text == null ? "" : text.trim().toLowerCase();
        for (User u : store.getUsers()) {
            if (t.isEmpty() || u.getName().toLowerCase().contains(t) || u.getEmail().toLowerCase().contains(t)) {
                result.add(u);
            }
        }
        return result;
    }

    public void setUserActive(User user, boolean active) {
        if (!active && user == auth.getCurrentUser()) {
            throw new IllegalArgumentException("You cannot deactivate your own account.");
        }
        user.setActive(active);
        store.addLog(actor(), active ? "USER_ACTIVATED" : "USER_DEACTIVATED", user.getEmail());
    }

    public void unlockUser(User user) {
        if (!user.isLocked()) {
            throw new IllegalArgumentException("This account is not locked.");
        }
        user.setLocked(false);
        user.setFailedAttempts(0);
        store.addLog(actor(), "USER_UNLOCKED", user.getEmail());
        notifier.notifyUser(user, "Your account has been unlocked by the administrator.");
    }

    // ================= Blood banks =================

    public List<BloodBank> getBloodBanks() {
        return store.getBloodBanks();
    }

    public BloodBank addBloodBank(String name, String address, String phone, String hours) {
        validateBloodBank(name, address, phone);
        BloodBank bank = new BloodBank(name.trim(), address.trim(), phone.trim(), hours.trim());
        store.getBloodBanks().add(bank);
        store.addLog(actor(), "BLOOD_BANK_ADDED", bank.getName());
        return bank;
    }

    public void updateBloodBank(BloodBank bank, String name, String address, String phone, String hours) {
        validateBloodBank(name, address, phone);
        bank.setName(name.trim());
        bank.setAddress(address.trim());
        bank.setPhone(phone.trim());
        bank.setWorkingHours(hours.trim());
        store.addLog(actor(), "BLOOD_BANK_UPDATED", bank.getName());
    }

    public void removeBloodBank(BloodBank bank) {
        store.getBloodBanks().remove(bank);
        store.addLog(actor(), "BLOOD_BANK_REMOVED", bank.getName());
    }

    private void validateBloodBank(String name, String address, String phone) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required.");
        }
        if (address == null || address.trim().isEmpty()) {
            throw new IllegalArgumentException("Address is required.");
        }
        if (phone == null || !phone.trim().matches("\\d{8,11}")) {
            throw new IllegalArgumentException("Phone must be 8 to 11 digits.");
        }
    }

    // ================= System config =================

    public SystemConfig getConfig() {
        return store.getConfig();
    }

    public void updateConfig(String key, String value) {
        String old = store.getConfig().get(key);
        store.getConfig().set(key, value); // validates, throws on bad value
        store.addLog(actor(), "CONFIG_CHANGED", key + ": " + old + " -> " + value.trim());
    }

    // ================= Audit log =================

    /** Newest first, filtered by actor / action / details text. */
    public List<AuditLog> searchAuditLogs(String text) {
        List<AuditLog> result = new ArrayList<>();
        String t = text == null ? "" : text.trim().toLowerCase();
        for (AuditLog log : store.getAuditLogs()) {
            if (t.isEmpty()
                    || log.getActor().toLowerCase().contains(t)
                    || log.getAction().toLowerCase().contains(t)
                    || log.getDetails().toLowerCase().contains(t)) {
                result.add(0, log);
            }
        }
        return result;
    }

    // ================= Reports =================

    public Report generateReport(String type, LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'From' date must be before 'To' date.");
        }
        Report report = new Report(type, from, to, actor());

        if (type.equals(REPORT_USERS)) {
            buildUserReport(report);
        } else if (type.equals(REPORT_HOSPITALS)) {
            buildHospitalReport(report, from, to);
        } else if (type.equals(REPORT_AUDIT)) {
            buildAuditReport(report, from, to);
        } else if (type.equals(REPORT_NOTIFICATIONS)) {
            buildNotificationReport(report, from, to);
        } else {
            throw new IllegalArgumentException("Unknown report type: " + type);
        }

        store.addLog(actor(), "REPORT_GENERATED", type + " (" + from + " to " + to + ")");
        return report;
    }

    private boolean inRange(LocalDateTime time, LocalDate from, LocalDate to) {
        LocalDate d = time.toLocalDate();
        return !d.isBefore(from) && !d.isAfter(to);
    }

    private void buildUserReport(Report report) {
        report.addLine("Current accounts (date range not used):");
        for (UserRole role : UserRole.values()) {
            int total = 0, active = 0, locked = 0;
            for (User u : store.getUsers()) {
                if (u.getRole() == role) {
                    total++;
                    if (u.isActive()) active++;
                    if (u.isLocked()) locked++;
                }
            }
            report.addLine(String.format("  %-18s total: %3d   active: %3d   locked: %3d", role, total, active, locked));
        }
        report.addLine("");
        report.addLine("Total users: " + store.getUsers().size());
    }

    private void buildHospitalReport(Report report, LocalDate from, LocalDate to) {
        Map<HospitalStatus, Integer> counts = new LinkedHashMap<>();
        for (HospitalStatus s : HospitalStatus.values()) {
            counts.put(s, 0);
        }
        List<String> pending = new ArrayList<>();
        for (Hospital h : store.getHospitals()) {
            if (inRange(h.getRegisteredAt(), from, to)) {
                counts.put(h.getStatus(), counts.get(h.getStatus()) + 1);
                if (h.getStatus() == HospitalStatus.PENDING_VERIFICATION) {
                    pending.add("  - " + h.getName() + " (" + h.getLicenseNumber() + ")");
                }
            }
        }
        report.addLine("Hospitals registered in this period, by status:");
        for (Map.Entry<HospitalStatus, Integer> e : counts.entrySet()) {
            report.addLine(String.format("  %-22s %3d", e.getKey(), e.getValue()));
        }
        report.addLine("");
        report.addLine("Still waiting for verification:");
        if (pending.isEmpty()) {
            report.addLine("  (none)");
        }
        for (String line : pending) {
            report.addLine(line);
        }
    }

    private void buildAuditReport(Report report, LocalDate from, LocalDate to) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        int total = 0;
        for (AuditLog log : store.getAuditLogs()) {
            if (inRange(log.getTimestamp(), from, to)) {
                Integer c = counts.get(log.getAction());
                counts.put(log.getAction(), c == null ? 1 : c + 1);
                total++;
            }
        }
        report.addLine("Actions in this period:");
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            report.addLine(String.format("  %-22s %3d", e.getKey(), e.getValue()));
        }
        report.addLine("");
        report.addLine("Total actions: " + total);
    }

    private void buildNotificationReport(Report report, LocalDate from, LocalDate to) {
        int total = 0, bySms = 0, inApp = 0, attempts = 0;
        for (Notification n : store.getNotifications()) {
            if (inRange(n.getSentAt(), from, to)) {
                total++;
                attempts += n.getSmsAttempts();
                if (n.getChannel() == NotificationChannel.SMS) {
                    bySms++;
                } else {
                    inApp++;
                }
            }
        }
        report.addLine("Notifications sent:          " + total);
        report.addLine("Delivered by SMS:            " + bySms);
        report.addLine("Fell back to in-app:         " + inApp);
        if (total > 0) {
            report.addLine(String.format("Average SMS attempts:        %.2f", (double) attempts / total));
        }
    }
}
