package com.bloodbank.model;

import java.time.LocalDateTime;


public class AuditLog {

    private static int nextId = 1;

    private int logId;
    private LocalDateTime timestamp;
    private String actor;     
    private String action;   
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
