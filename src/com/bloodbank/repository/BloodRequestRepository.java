package com.bloodbank.repository;

import com.bloodbank.model.BloodBank;
import com.bloodbank.model.BloodRequest;
import com.bloodbank.model.Hospital;

import java.util.ArrayList;
import java.util.List;

/** In-memory storage for blood requests. (Sara) */
public class BloodRequestRepository {
    private final List<BloodRequest> requests = new ArrayList<>();
    private int nextId = 1;

    public int nextId() { return nextId++; }

    public void save(BloodRequest r) { if (!requests.contains(r)) requests.add(r); }

    public BloodRequest findById(int id) {
        for (BloodRequest r : requests) if (r.getRequestId() == id) return r;
        return null;
    }

    public List<BloodRequest> findAll() { return new ArrayList<>(requests); }

    public List<BloodRequest> findByHospital(Hospital h) {
        List<BloodRequest> out = new ArrayList<>();
        for (BloodRequest r : requests)
            if (r.getHospital().getHospitalId() == h.getHospitalId()) out.add(r);
        return out;
    }

    public List<BloodRequest> findByBank(BloodBank b) {
        List<BloodRequest> out = new ArrayList<>();
        for (BloodRequest r : requests)
            if (r.getBloodBank().getBankId() == b.getBankId()) out.add(r);
        return out;
    }
}
