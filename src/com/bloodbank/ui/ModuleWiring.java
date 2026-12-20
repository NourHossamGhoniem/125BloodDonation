package com.bloodbank.ui;

import com.bloodbank.controller.AlertController;
import com.bloodbank.controller.RequestController;
import com.bloodbank.model.BloodBankStaff;
import com.bloodbank.model.Donor;
import com.bloodbank.model.Hospital;
import com.bloodbank.model.User;
import com.bloodbank.repository.BloodRequestRepository;
import com.bloodbank.repository.DataStore;
import com.bloodbank.repository.EmergencyAlertRepository;
import com.bloodbank.service.AuthService;
import com.bloodbank.service.NotificationService;

import java.util.ArrayList;
import java.util.List;

/**
 * Connects the request and alert controllers to the shared data store and notifications.
 * The controllers are shared, so a request stays visible after switching accounts.
 */
final class ModuleWiring {

    static final RequestController REQUESTS =
            new RequestController(new BloodRequestRepository(), ModuleWiring::send);
    static final AlertController ALERTS =
            new AlertController(new EmergencyAlertRepository(), ModuleWiring::send);

    private ModuleWiring() {
    }

    /** audience is BANK_STAFF:bankId, HOSPITAL:hospitalId or DONOR:userId. */
    private static void send(String audience, String message) {
        DataStore store = DataStore.getInstance();
        String[] parts = audience.split(":");
        int id = Integer.parseInt(parts[1]);
        for (User u : new ArrayList<>(store.getUsers())) {
            if (isInAudience(u, parts[0], id)) {
                NotificationService.getInstance().notifyUser(u, message);
            }
        }
        User actor = AuthService.getInstance().getCurrentUser();
        store.addLog(actor == null ? "SYSTEM" : actor.getEmail(),
                parts[0].equals("DONOR") ? "DONOR_ALERTED" : "REQUEST_UPDATED", message);
    }

    private static boolean isInAudience(User u, String type, int id) {
        switch (type) {
            case "BANK_STAFF":
                return u instanceof BloodBankStaff && ((BloodBankStaff) u).getBloodBank() != null
                        && ((BloodBankStaff) u).getBloodBank().getBankId() == id;
            case "HOSPITAL":
                Hospital h = DataStore.getInstance().findHospitalOfStaff(u);
                return h != null && h.getHospitalId() == id;
            case "DONOR":
                return u.getUserId() == id;
            default:
                return false;
        }
    }

    static List<Donor> donors() {
        List<Donor> result = new ArrayList<>();
        for (User u : DataStore.getInstance().getUsers()) {
            if (u instanceof Donor) {
                result.add((Donor) u);
            }
        }
        return result;
    }

    static String registerHospital(String name, String address, String license) {
        DataStore store = DataStore.getInstance();
        for (Hospital h : store.getHospitals()) {
            if (h.getLicenseNumber().equalsIgnoreCase(license)) {
                throw new IllegalArgumentException("A hospital with this license number is already registered.");
            }
        }
        store.getHospitals().add(new Hospital(name, address, license));
        store.addLog(AuthService.getInstance().getCurrentUser().getEmail(), "HOSPITAL_REGISTERED", name + " (" + license + ")");
        return name + " was registered and is waiting for the administrator to verify it.";
    }
}
