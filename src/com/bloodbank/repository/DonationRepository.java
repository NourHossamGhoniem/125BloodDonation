package com.bloodbank.repository;

import com.bloodbank.model.BloodBank;
import com.bloodbank.model.Donation;
import com.bloodbank.model.Donor;
import com.bloodbank.model.HealthScreening;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Stores donations (in the shared DataStore) and failed screenings, called deferrals (FR-17). */
public class DonationRepository implements Repository<Donation, Integer> {

    private static final DonationRepository INSTANCE = new DonationRepository();

    public static DonationRepository getInstance() {
        return INSTANCE;
    }

    private final List<HealthScreening> deferrals = new ArrayList<>();

    private DonationRepository() {
    }

    private List<Donation> donations() {
        return DataStore.getInstance().getDonations();
    }

    public int nextId() {
        int max = 1000;
        for (Donation d : donations()) {
            max = Math.max(max, d.getDonationId());
        }
        return max + 1;
    }

    @Override
    public void save(Donation d) {
        if (!donations().contains(d)) {
            donations().add(d);
        }
    }

    @Override
    public Optional<Donation> findById(Integer id) {
        for (Donation d : donations()) {
            if (d.getDonationId() == id) {
                return Optional.of(d);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Donation> findAll() {
        return new ArrayList<>(donations());
    }

    @Override
    public void delete(Integer id) {
        donations().removeIf(d -> d.getDonationId() == id);
    }

    /** UC-09: full history of one donor. */
    public List<Donation> findByDonor(Donor donor) {
        List<Donation> result = new ArrayList<>();
        for (Donation d : donations()) {
            if (d.getDonor() == donor) {
                result.add(d);
            }
        }
        return result;
    }

    /** Donations of a bank whose lab results were not entered yet. */
    public List<Donation> findAwaitingResults(BloodBank bank) {
        List<Donation> result = new ArrayList<>();
        for (Donation d : donations()) {
            if (d.getBloodBank() == bank && d.getTestResult() == null) {
                result.add(d);
            }
        }
        return result;
    }

    public void saveDeferral(HealthScreening failed) {
        deferrals.add(failed);
    }

    public List<HealthScreening> getDeferrals(Donor donor) {
        List<HealthScreening> result = new ArrayList<>();
        for (HealthScreening s : deferrals) {
            if (s.getDonor() == donor) {
                result.add(s);
            }
        }
        return result;
    }
}
