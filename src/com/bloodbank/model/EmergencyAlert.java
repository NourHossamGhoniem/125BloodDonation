package com.bloodbank.model;

import com.bloodbank.enums.BloodGroup;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Call for donors when an EMERGENCY request cannot be covered from stock. (Sara) */
public class EmergencyAlert {
    private final int alertId;
    private final BloodRequest request;
    private final BloodGroup bloodGroup;
    private final int radiusKm;
    private LocalDateTime sentAt;
    private boolean open = true;
    private final List<Donor> recipients = new ArrayList<>();
    private final List<AlertResponse> responses = new ArrayList<>();

    public EmergencyAlert(int alertId, BloodRequest request, BloodGroup bloodGroup, int radiusKm) {
        this.alertId = alertId;
        this.request = request;
        this.bloodGroup = bloodGroup;
        this.radiusKm = radiusKm;
    }

    /** Records who received the alert (the messages themselves are sent by AlertController). */
    public void sendToDonors(List<Donor> donors) {
        recipients.addAll(donors);
        sentAt = LocalDateTime.now();
    }

    public void close() { open = false; }

    public void addResponse(AlertResponse r) { responses.add(r); }

    public boolean hasResponded(Donor d) {
        for (AlertResponse r : responses) if (r.getDonor() == d) return true;
        return false;
    }

    public int acceptedCount() {
        int c = 0;
        for (AlertResponse r : responses) if (r.isAccepted()) c++;
        return c;
    }

    public int declinedCount() { return responses.size() - acceptedCount(); }

    public int getAlertId() { return alertId; }
    public BloodRequest getRequest() { return request; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public int getRadiusKm() { return radiusKm; }
    public LocalDateTime getSentAt() { return sentAt; }
    public boolean isOpen() { return open; }
    public List<Donor> getRecipients() { return Collections.unmodifiableList(recipients); }
    public List<AlertResponse> getResponses() { return Collections.unmodifiableList(responses); }
}
