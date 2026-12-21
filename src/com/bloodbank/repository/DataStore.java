package com.bloodbank.repository;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.UnitStatus;
import com.bloodbank.model.*;
import com.bloodbank.service.AuthService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


public class DataStore {

    private static DataStore instance;

    public static DataStore getInstance() {
        if (instance == null) {
            instance = new DataStore();
        }
        return instance;
    }

    private final List<User> users = new ArrayList<>();
    private final List<Hospital> hospitals = new ArrayList<>();
    private final List<BloodBank> bloodBanks = new ArrayList<>();
    private final List<Notification> notifications = new ArrayList<>();
    private final List<AuditLog> auditLogs = new ArrayList<>();
    private final SystemConfig config = new SystemConfig();

    private final List<Appointment> appointments = new ArrayList<>();
    private final List<DonationDrive> donationDrives = new ArrayList<>();
    private final List<Donation> donations = new ArrayList<>();
    private final List<BloodUnit> bloodUnits = new ArrayList<>();
    private final List<BloodRequest> bloodRequests = new ArrayList<>();
    private final List<EmergencyAlert> emergencyAlerts = new ArrayList<>();

    private DataStore() {
    }


    public User findUserByEmail(String email) {
        for (User u : users) {
            if (u.getEmail().equalsIgnoreCase(email)) {
                return u;
            }
        }
        return null;
    }

    public Hospital findHospitalOfStaff(User staff) {
        for (Hospital h : hospitals) {
            if (h.getStaff().contains(staff)) {
                return h;
            }
        }
        return null;
    }

    public void addLog(String actor, String action, String details) {
        auditLogs.add(new AuditLog(actor, action, details));
    }


    public void seedDemoData() {
        Administrator admin = new Administrator("System Admin", "admin@bloodbank.com",
                "01000000001", AuthService.hashPassword("Admin@123"));
        Donor donor = new Donor("Ahmed Ali", "donor@test.com",
                "01012345678", AuthService.hashPassword("Donor@123"));
        BloodBankStaff bankStaff = new BloodBankStaff("Mona Said", "staff@bloodbank.com",
                "01122334455", AuthService.hashPassword("Staff@123"));
        HospitalStaff hospitalStaff = new HospitalStaff("Dr. Omar Hassan", "hospital@test.com",
                "01234567890", AuthService.hashPassword("Hospital@123"));
        HospitalStaff pendingStaff = new HospitalStaff("Dr. Laila Adel", "pending@test.com",
                "123", AuthService.hashPassword("Pending@123"));

        donor.setBloodGroup(BloodGroup.O_NEG);
        donor.updateDetails(donor.getName(), donor.getPhone(), "Male", 75, "Cairo");

        users.add(admin);
        users.add(donor);
        users.add(bankStaff);
        users.add(hospitalStaff);
        users.add(pendingStaff);

        Hospital h1 = new Hospital("Zewail City Hospital", "6th of October, Giza", "LIC-1001");
        h1.verify();
        h1.addStaff(hospitalStaff);
        Hospital h2 = new Hospital("Cairo Care Hospital", "Nasr City, Cairo", "LIC-2002");
        h2.addStaff(pendingStaff);
        Hospital h3 = new Hospital("Nile Medical Center", "Maadi, Cairo", "LIC-3003");
        hospitals.add(h1);
        hospitals.add(h2);
        hospitals.add(h3);

        BloodBank central = new BloodBank("Central Blood Bank", "Downtown, Cairo", "0223456789", "Sun-Thu 8:00-20:00");
        BloodBank giza = new BloodBank("Giza Blood Bank", "Dokki, Giza", "0233445566", "Daily 9:00-17:00");
        bloodBanks.add(central);
        bloodBanks.add(giza);
        bankStaff.setBloodBank(central);
        bankStaff.setPosition("Lab Technician");

        addDemoUnits(central, BloodGroup.A_POS, ComponentType.RED_CELLS, 3);
        addDemoUnits(central, BloodGroup.O_NEG, ComponentType.RED_CELLS, 2);
        addDemoUnits(central, BloodGroup.B_POS, ComponentType.PLATELETS, 2);
        addDemoUnits(giza, BloodGroup.O_POS, ComponentType.RED_CELLS, 4);
        addDemoUnits(giza, BloodGroup.AB_POS, ComponentType.PLASMA, 2);
        // for the inventory screen: one unit expiring soon and one already past its date
        addDemoUnit(central, BloodGroup.A_POS, ComponentType.PLATELETS, LocalDate.now().minusDays(3));
        addDemoUnit(central, BloodGroup.O_POS, ComponentType.RED_CELLS, LocalDate.now().minusDays(45));

        addLog("SYSTEM", "SEED_DATA", "Demo data loaded");
    }

    private void addDemoUnits(BloodBank bank, BloodGroup group, ComponentType component, int count) {
        for (int i = 0; i < count; i++) {
            addDemoUnit(bank, group, component, LocalDate.now().minusDays(i));
        }
    }

    private void addDemoUnit(BloodBank bank, BloodGroup group, ComponentType component, LocalDate collected) {
        int shelfLife = config.getInt("unit.expiryDays." + component);
        BloodUnit unit = new BloodUnit(String.format("BU-%04d", bloodUnits.size() + 1),
                group, component, collected, collected.plusDays(shelfLife));
        unit.setStatus(UnitStatus.AVAILABLE);
        bloodUnits.add(unit);
        bank.addUnit(unit);
    }


    public List<User> getUsers() { return users; }
    public List<Hospital> getHospitals() { return hospitals; }
    public List<BloodBank> getBloodBanks() { return bloodBanks; }
    public List<Notification> getNotifications() { return notifications; }
    public List<AuditLog> getAuditLogs() { return auditLogs; }
    public SystemConfig getConfig() { return config; }

    public List<Appointment> getAppointments() { return appointments; }
    public List<DonationDrive> getDonationDrives() { return donationDrives; }
    public List<Donation> getDonations() { return donations; }
    public List<BloodUnit> getBloodUnits() { return bloodUnits; }
    public List<BloodRequest> getBloodRequests() { return bloodRequests; }
    public List<EmergencyAlert> getEmergencyAlerts() { return emergencyAlerts; }
}
