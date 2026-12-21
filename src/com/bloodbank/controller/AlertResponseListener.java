package com.bloodbank.controller;

import com.bloodbank.model.Appointment;
import com.bloodbank.model.BloodBank;
import com.bloodbank.model.Donor;

import java.util.ArrayList;
import java.util.List;

/**
 * AlertResponseListener - the hook between Sama's donor module and Sara's alert module.
 * Owner: Sama
 *
 * Sara's AlertController implements this and registers it once:
 *   DonorController.getInstance().setAlertResponseListener(alertController);
 */
public interface AlertResponseListener {

    /** One open alert as shown to a donor in the "Emergency Alerts" screen. */
    class AlertInfo {
        private final int alertId; private final BloodBank bank; private final String text;
        public AlertInfo(int alertId, BloodBank bank, String text) { this.alertId = alertId; this.bank = bank; this.text = text; }
        public int getAlertId() { return alertId; }
        public BloodBank getBank() { return bank; }
        public String getText() { return text; }
        @Override public String toString() { return text + " - " + bank.getName(); }
    }

    /** Return false if the alert is already closed (the donor is told the need has been covered). */
    boolean isAlertOpen(int alertId);

    /** Called after the donor answers. urgentAppointment is null when declined. Sara stores her AlertResponse here. */
    void onDonorResponse(int alertId, Donor donor, boolean accepted, Appointment urgentAppointment);

    /** Open alerts that were sent to this donor. Optional: Sara overrides it so the donor screen can list them. */
    default List<AlertInfo> openAlertsFor(Donor donor) { return new ArrayList<>(); }
}
