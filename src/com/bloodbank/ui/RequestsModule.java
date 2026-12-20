package com.bloodbank.ui;

import com.bloodbank.controller.AlertController;
import com.bloodbank.controller.Notifier;
import com.bloodbank.controller.RequestController;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodUnit;
import com.bloodbank.model.Donor;
import com.bloodbank.model.HospitalStaff;
import com.bloodbank.repository.BloodRequestRepository;
import com.bloodbank.repository.EmergencyAlertRepository;
import com.bloodbank.ui.hospital.HospitalRegisterPanel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class RequestsModule {
    private static final Notifier NOTIFIER = Notifier.CONSOLE;
    private static final RequestController REQUESTS =
            new RequestController(new BloodRequestRepository(), NOTIFIER);
    private static final AlertController ALERTS =
            new AlertController(new EmergencyAlertRepository(), NOTIFIER);

    private static Supplier<List<BloodBank>> bankSource = ArrayList::new;
    private static Supplier<List<BloodUnit>> unitSource = null;
    private static Supplier<List<Donor>> donorSource = ArrayList::new;
    private static HospitalStaff currentStaff = null;
    private static BloodBank currentBank = null;
    private static HospitalRegisterPanel.RegistrationHandler registrationHandler =
            (name, address, license) -> "Registration received for " + name
                    + ". (Demo only: hospital storage is not connected yet.)";

    private RequestsModule() {}

    public static RequestController requests() { return REQUESTS; }
    public static AlertController alerts() { return ALERTS; }

    public static void setBankSource(Supplier<List<BloodBank>> s) { bankSource = s; }
    public static void setUnitSource(Supplier<List<BloodUnit>> s) { unitSource = s; }
    public static void setDonorSource(Supplier<List<Donor>> s) { donorSource = s; }
    public static void setCurrentStaff(HospitalStaff s) { currentStaff = s; }
    public static void setCurrentBank(BloodBank b) { currentBank = b; }
    public static void setRegistrationHandler(HospitalRegisterPanel.RegistrationHandler h) { registrationHandler = h; }

    public static List<BloodBank> getBanks() { return bankSource.get(); }

    public static List<Donor> getDonors() { return donorSource.get(); }

    public static HospitalStaff getCurrentStaff() { return currentStaff; }

    public static BloodBank getCurrentBank() {
        if (currentBank != null) return currentBank;
        List<BloodBank> banks = getBanks();
        return banks.isEmpty() ? null : banks.get(0);
    }

    public static List<BloodUnit> getUnits() {
        if (unitSource != null) return unitSource.get();
        BloodBank b = getCurrentBank();
        return b == null ? new ArrayList<>() : new ArrayList<>(b.getAvailableUnits());
    }

    public static HospitalRegisterPanel.RegistrationHandler getRegistrationHandler() { return registrationHandler; }
}
