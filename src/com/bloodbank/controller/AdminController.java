package com.bloodbank.controller;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.HospitalStatus;
import com.bloodbank.enums.NotificationChannel;
import com.bloodbank.enums.UnitStatus;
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


public class AdminController {

    public static final String REPORT_OVERVIEW = "System Overview";
    public static final String REPORT_USERS = "User Accounts";
    public static final String REPORT_HOSPITALS = "Hospital Verification";
    public static final String REPORT_AUDIT = "Audit Activity";
    public static final String REPORT_NOTIFICATIONS = "Notification Delivery";
    public static final String REPORT_STOCK = "Blood Stock";
    public static final String REPORT_REQUESTS = "Blood Requests";
    public static final String REPORT_WASTED = "Expired and Discarded Units";
    public static final String[] REPORT_TYPES = {
            REPORT_OVERVIEW, REPORT_USERS, REPORT_HOSPITALS, REPORT_AUDIT, REPORT_NOTIFICATIONS,
            REPORT_STOCK, REPORT_REQUESTS, REPORT_WASTED
    };

    public static final UserRole[] CREATABLE_ROLES = {UserRole.BLOOD_BANK_STAFF, UserRole.ADMIN};

    private final DataStore store = DataStore.getInstance();
    private final NotificationService notifier = NotificationService.getInstance();
    private final AuthService auth = AuthService.getInstance();

    private String actor() {
        User u = auth.getCurrentUser();
        return u == null ? "SYSTEM" : u.getEmail();
    }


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

    public User createAccount(String name, String email, String phone, String password, UserRole role, BloodBank bank) {
        validateNameAndPhone(name, phone);
        if (email == null || !email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Please enter a valid email.");
        }
        if (store.findUserByEmail(email.trim()) != null) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        AuthService.validatePassword(password);

        String hash = AuthService.hashPassword(password);
        User user;
        if (role == UserRole.BLOOD_BANK_STAFF) {
            if (bank == null) {
                throw new IllegalArgumentException("Please choose the blood bank this staff member works at.");
            }
            BloodBankStaff staff = new BloodBankStaff(name.trim(), email.trim(), phone.trim(), hash);
            staff.setBloodBank(bank);
            user = staff;
        } else if (role == UserRole.ADMIN) {
            user = new Administrator(name.trim(), email.trim(), phone.trim(), hash);
        } else {
            throw new IllegalArgumentException("Donors and hospital staff register themselves.");
        }

        store.getUsers().add(user);
        store.addLog(actor(), "ACCOUNT_CREATED", user.getEmail() + " as " + role);
        notifier.notifyUser(user, "An account was created for you. Log in with your email.");
        return user;
    }

    public void editAccount(User user, String name, String phone) {
        validateNameAndPhone(name, phone);
        user.updateProfile(name.trim(), phone.trim());
        store.addLog(actor(), "ACCOUNT_EDITED", user.getEmail());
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
        user.setLockedUntil(null);
        user.setFailedAttempts(0);
        store.addLog(actor(), "USER_UNLOCKED", user.getEmail());
        notifier.notifyUser(user, "Your account has been unlocked by the administrator.");
    }

    private void validateNameAndPhone(String name, String phone) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required.");
        }
        if (phone == null || !phone.trim().matches("\\d{11}")) {
            throw new IllegalArgumentException("Phone must be 11 digits.");
        }
    }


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
        for (User u : store.getUsers()) {
            if (u instanceof BloodBankStaff && ((BloodBankStaff) u).getBloodBank() == bank) {
                throw new IllegalArgumentException("Cannot delete: staff accounts still work at " + bank.getName() + ".");
            }
        }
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


    public SystemConfig getConfig() {
        return store.getConfig();
    }

    public void updateConfig(String key, String value) {
        String old = store.getConfig().get(key);
        store.getConfig().set(key, value); // validates, throws on bad value
        store.addLog(actor(), "CONFIG_CHANGED", key + ": " + old + " -> " + value.trim());
    }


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



    public Report generateReport(String type, LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'From' date must be before 'To' date.");
        }
        Report report;
        if (type.equals(REPORT_OVERVIEW)) {
            report = new Report(type, from, to, actor(), "Item", "Count");
            buildOverviewReport(report);
        } else if (type.equals(REPORT_USERS)) {
            report = new Report(type, from, to, actor(), "Role", "Total", "Active", "Locked");
            buildUserReport(report);
        } else if (type.equals(REPORT_HOSPITALS)) {
            report = new Report(type, from, to, actor(), "Hospital", "License", "Status", "Registered");
            buildHospitalReport(report, from, to);
        } else if (type.equals(REPORT_AUDIT)) {
            report = new Report(type, from, to, actor(), "Action", "Count");
            buildAuditReport(report, from, to);
        } else if (type.equals(REPORT_NOTIFICATIONS)) {
            report = new Report(type, from, to, actor(), "Channel", "Messages", "SMS attempts");
            buildNotificationReport(report, from, to);
        } else if (type.equals(REPORT_STOCK)) {
            report = new Report(type, from, to, actor(), "Blood bank", "Blood group", "Available", "Quarantined", "Reserved", "Low stock");
            buildStockReport(report);
        } else if (type.equals(REPORT_REQUESTS)) {
            report = new Report(type, from, to, actor(), "Request", "Date", "Hospital", "Blood bank", "Urgency", "Status", "Units");
            buildRequestReport(report, from, to);
        } else if (type.equals(REPORT_WASTED)) {
            report = new Report(type, from, to, actor(), "Unit", "Blood group", "Component", "Blood bank", "Expiry", "Status");
            buildWastedReport(report, from, to);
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

    private void buildOverviewReport(Report report) {
        report.addRow("Users", store.getUsers().size());
        report.addRow("Hospitals", store.getHospitals().size());
        report.addRow("Hospitals waiting for verification", getHospitals(HospitalStatus.PENDING_VERIFICATION).size());
        report.addRow("Blood banks", store.getBloodBanks().size());
        report.addRow("Appointments", store.getAppointments().size());
        report.addRow("Donations", store.getDonations().size());
        report.addRow("Blood units", store.getBloodUnits().size());
        report.addRow("Blood requests", store.getBloodRequests().size());
        report.addRow("Emergency alerts", store.getEmergencyAlerts().size());
    }

    /** Current stock of every blood bank, one row per blood group (FR-45). */
    private void buildStockReport(Report report) {
        int min = store.getConfig().getInt("stock.lowThreshold");
        for (BloodBank bank : store.getBloodBanks()) {
            for (BloodGroup group : BloodGroup.values()) {
                int quarantined = 0, reserved = 0;
                for (BloodUnit u : bank.getAllUnits()) {
                    if (u.getBloodGroup() == group && !u.isExpired()) {
                        if (u.getStatus() == UnitStatus.QUARANTINED) quarantined++;
                        if (u.getStatus() == UnitStatus.RESERVED) reserved++;
                    }
                }
                int available = bank.getGroupTotal(group);
                report.addRow(bank.getName(), group.getLabel(), available, quarantined, reserved, available < min ? "YES" : "");
            }
        }
    }

    private void buildRequestReport(Report report, LocalDate from, LocalDate to) {
        for (BloodRequest r : store.getBloodRequests()) {
            if (inRange(r.getRequestDate(), from, to)) {
                Hospital h = r.getHospital();
                report.addRow("#" + r.getRequestId(), r.getRequestDate().toLocalDate(), h == null ? "-" : h.getName(),
                        r.getBloodBank().getName(), r.getUrgency(), r.getStatus(), r.totalAllocated() + "/" + r.totalRequested());
            }
        }
    }

    /** Units that were wasted: expired (expiry date in the period) or discarded. */
    private void buildWastedReport(Report report, LocalDate from, LocalDate to) {
        for (BloodBank bank : store.getBloodBanks()) {
            for (BloodUnit u : bank.getAllUnits()) {
                boolean expired = u.getStatus() == UnitStatus.EXPIRED
                        && !u.getExpiryDate().isBefore(from) && !u.getExpiryDate().isAfter(to);
                if (expired || u.getStatus() == UnitStatus.DISCARDED) {
                    report.addRow(u.getUnitCode(), u.getBloodGroup().getLabel(), u.getComponent(), bank.getName(),
                            u.getExpiryDate(), u.getStatus());
                }
            }
        }
    }

    private void buildUserReport(Report report) {
        for (UserRole role : UserRole.values()) {
            int total = 0, active = 0, locked = 0;
            for (User u : store.getUsers()) {
                if (u.getRole() == role) {
                    total++;
                    if (u.isActive()) active++;
                    if (u.isLocked()) locked++;
                }
            }
            report.addRow(role, total, active, locked);
        }
    }

    private void buildHospitalReport(Report report, LocalDate from, LocalDate to) {
        for (Hospital h : store.getHospitals()) {
            if (inRange(h.getRegisteredAt(), from, to)) {
                report.addRow(h.getName(), h.getLicenseNumber(), h.getStatus(), h.getRegisteredAt().toLocalDate());
            }
        }
    }

    private void buildAuditReport(Report report, LocalDate from, LocalDate to) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (AuditLog log : store.getAuditLogs()) {
            if (inRange(log.getTimestamp(), from, to)) {
                Integer c = counts.get(log.getAction());
                counts.put(log.getAction(), c == null ? 1 : c + 1);
            }
        }
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            report.addRow(e.getKey(), e.getValue());
        }
    }

    private void buildNotificationReport(Report report, LocalDate from, LocalDate to) {
        for (NotificationChannel channel : NotificationChannel.values()) {
            int count = 0, attempts = 0;
            for (Notification n : store.getNotifications()) {
                if (n.getChannel() == channel && inRange(n.getSentAt(), from, to)) {
                    count++;
                    attempts += n.getSmsAttempts();
                }
            }
            report.addRow(channel, count, attempts);
        }
    }
}
