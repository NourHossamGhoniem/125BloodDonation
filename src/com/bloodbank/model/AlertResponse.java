package com.bloodbank.model;

import java.time.LocalDateTime;

public class AlertResponse {
    private final Donor donor;
    private final LocalDateTime responseTime;
    private final boolean accepted;

    public AlertResponse(Donor donor, boolean accepted) {
        this.donor = donor;
        this.accepted = accepted;
        this.responseTime = LocalDateTime.now();
    }

    public Donor getDonor() { return donor; }
    public LocalDateTime getResponseTime() { return responseTime; }
    public boolean isAccepted() { return accepted; }
}
