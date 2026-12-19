package com.bloodbank.repository;

import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.EmergencyAlert;

import java.util.ArrayList;
import java.util.List;

/** In-memory storage for emergency alerts. (Sara) */
public class EmergencyAlertRepository {
    private final List<EmergencyAlert> alerts = new ArrayList<>();
    private int nextId = 1;

    public int nextId() { return nextId++; }

    public void save(EmergencyAlert a) { if (!alerts.contains(a)) alerts.add(a); }

    public EmergencyAlert findById(int id) {
        for (EmergencyAlert a : alerts) if (a.getAlertId() == id) return a;
        return null;
    }

    /** The open alert of a request, or null. */
    public EmergencyAlert findOpenByRequest(BloodRequest r) {
        for (EmergencyAlert a : alerts) if (a.getRequest() == r && a.isOpen()) return a;
        return null;
    }

    public List<EmergencyAlert> findAll() { return new ArrayList<>(alerts); }
}
