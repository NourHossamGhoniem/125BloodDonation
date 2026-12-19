package com.bloodbank.controller;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.RequestStatus;
import com.bloodbank.enums.UrgencyLevel;
import com.bloodbank.model.*;
import com.bloodbank.repository.EmergencyAlertRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Business logic for emergency alerts to donors (UC-29, UC-11 alert side). (Sara) */
public class AlertController {
    private final EmergencyAlertRepository repo;
    private final Notifier notifier;
    private BiConsumer<Donor, BloodRequest> urgentBooker; // optional hook to Sama's AppointmentController

    public AlertController(EmergencyAlertRepository repo, Notifier notifier) {
        this.repo = repo;
        this.notifier = notifier;
    }

    /** Connect Sama's "book urgent appointment" here (FR-36). Optional. */
    public void setUrgentBooker(BiConsumer<Donor, BloodRequest> booker) { this.urgentBooker = booker; }

    /** Blood-group rule: can a donor of group d give red cells to a patient of group p? */
    public static boolean canDonateTo(BloodGroup donor, BloodGroup patient) {
        String dn = donor.name(), pn = patient.name();
        String dAnt = dn.substring(0, dn.indexOf('_')), pAnt = pn.substring(0, pn.indexOf('_'));
        boolean dPos = dn.endsWith("POS"), pPos = pn.endsWith("POS");
        return (!dAnt.contains("A") || pAnt.contains("A"))
            && (!dAnt.contains("B") || pAnt.contains("B"))
            && (!dPos || pPos);
    }

    /** FR-35: donors that are available, eligible, compatible and in the blood bank's city. */
    public List<Donor> findTargetDonors(BloodRequest req, List<Donor> allDonors) {
        String bankAddress = req.getBloodBank().getAddress().toLowerCase();
        List<Donor> found = new ArrayList<>();
        for (Donor d : allDonors) {
            if (!d.isAvailable() || !d.checkEligibility()) continue;
            String city = d.getCity();
            if (city == null || city.trim().isEmpty() || !bankAddress.contains(city.trim().toLowerCase())) continue;
            for (RequestItem item : req.getItems()) {
                if (canDonateTo(d.getBloodGroup(), item.getBloodGroup())) { found.add(d); break; }
            }
        }
        return found;
    }

    public String previewMessage(BloodRequest req) {
        StringBuilder groups = new StringBuilder();
        for (RequestItem i : req.getItems()) {
            if (groups.length() > 0) groups.append(", ");
            groups.append(i.getBloodGroup());
        }
        return "URGENT: " + groups + " blood is needed at " + req.getBloodBank().getName()
                + " (" + req.getBloodBank().getAddress() + ") before "
                + req.getRequiredBy().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + ". Open the app to accept or decline.";
    }

    /** Sends the alert after staff confirmed (UC-29 step 4-5). */
    public EmergencyAlert sendAlert(BloodRequest req, List<Donor> donors, int radiusKm) {
        if (req.getUrgency() != UrgencyLevel.EMERGENCY)
            throw new IllegalStateException("Alerts can only be sent for EMERGENCY requests.");
        RequestStatus s = req.getStatus();
        if (s != RequestStatus.PENDING && s != RequestStatus.APPROVED && s != RequestStatus.PARTIALLY_FULFILLED)
            throw new IllegalStateException("This request is " + s + " - no alert needed.");
        if (donors == null || donors.isEmpty())
            throw new IllegalStateException("No donors found. Try a bigger distance or contact other blood banks.");
        if (repo.findOpenByRequest(req) != null)
            throw new IllegalStateException("An alert is already open for this request.");

        BloodGroup group = req.getItems().get(0).getBloodGroup();
        EmergencyAlert alert = new EmergencyAlert(repo.nextId(), req, group, radiusKm);
        alert.sendToDonors(donors);
        repo.save(alert);

        String msg = previewMessage(req);
        for (Donor d : donors) notifier.send("DONOR:" + d.getUserId(), msg);
        return alert;
    }

    /** UC-11: donor answers. Returns the text to show to the donor. */
    public String respond(EmergencyAlert alert, Donor donor, boolean accept) {
        if (!alert.isOpen()) return "Thank you - the need has already been covered.";
        if (alert.hasResponded(donor)) return "You already answered this alert.";
        if (accept && !donor.checkEligibility()) return "Thank you - you are no longer eligible to donate right now.";
        alert.addResponse(new AlertResponse(donor, accept));
        if (accept) {
            if (urgentBooker != null) urgentBooker.accept(donor, alert.getRequest());
            return "Thank you! An urgent appointment was booked at " + alert.getRequest().getBloodBank().getName() + ".";
        }
        return "Your answer was saved.";
    }

    public int acceptedCount(EmergencyAlert alert) { return alert.acceptedCount(); }

    public void closeAlert(EmergencyAlert alert) { alert.close(); }

    /** Closes the alert automatically once the request is fully covered. */
    public boolean closeIfCovered(EmergencyAlert alert) {
        if (alert.isOpen() && alert.getRequest().isFulfilled()) { alert.close(); return true; }
        return false;
    }

    public EmergencyAlert findOpenAlert(BloodRequest req) { return repo.findOpenByRequest(req); }
}
