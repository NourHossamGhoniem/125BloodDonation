package com.bloodbank.repository;

import com.bloodbank.model.Donor;
import com.bloodbank.model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DonorRepository - donors live in DataStore's user list (so login finds them).
 * Owner: Sama
 */
public class DonorRepository implements Repository<Donor, Integer> {
    private static final DonorRepository INSTANCE = new DonorRepository();
    public static DonorRepository getInstance() { return INSTANCE; }

    private List<User> users() { return DataStore.getInstance().getUsers(); }

    @Override public void save(Donor d) { if (!users().contains(d)) users().add(d); }
    @Override public Optional<Donor> findById(Integer id) { return findAll().stream().filter(d -> d.getUserId() == id).findFirst(); }
    @Override public List<Donor> findAll() {
        List<Donor> r = new ArrayList<>();
        for (User u : users()) if (u instanceof Donor) r.add((Donor) u);
        return r;
    }
    @Override public void delete(Integer id) { users().removeIf(u -> u instanceof Donor && u.getUserId() == id); }

    /** Phone numbers must be unique across ALL accounts, not only donors. */
    public Optional<User> findUserByPhone(String phone) {
        return users().stream().filter(u -> u.getPhone() != null && u.getPhone().equals(phone)).findFirst();
    }
}
