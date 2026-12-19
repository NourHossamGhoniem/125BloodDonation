package com.bloodbank.model;

import java.time.LocalDateTime;

/**
 * AuditLog - one entry in the audit trail (who did what and when).
 * Owner: Nour
 */
public class AuditLog {

    private static int nextId = 1;

    private int logId;
    private LocalDateTime timestamp;
    private String actor;     // email of the user, or "SYSTEM"
    private String action;    // e.g. LOGIN, HOSPITAL_VERIFIED, CONFIG_CHANGED
    private String details;

    public AuditLog(String actor, String action, String details) {
        this.logId = nextId++;
        this.timestamp = LocalDateTime.now();
        this.actor = actor;
        this.action = action;
        this.details = details;
    }

    public int getLogId() { return logId; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getDetails() { return details; }
}
