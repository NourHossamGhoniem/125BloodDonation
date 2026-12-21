package com.bloodbank.repository;

import com.bloodbank.model.BloodUnit;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Stores all blood units (in the shared DataStore) and gives each new unit a unique code (FR-18). */
public class BloodUnitRepository implements Repository<BloodUnit, String> {

    private static final BloodUnitRepository INSTANCE = new BloodUnitRepository();

    public static BloodUnitRepository getInstance() {
        return INSTANCE;
    }

    private int lastNumber = 0; // running number, so codes made before saving never repeat

    private BloodUnitRepository() {
    }

    private List<BloodUnit> units() {
        return DataStore.getInstance().getBloodUnits();
    }

    /** Example: BB1-20261221-0014 (bank 1, collection date, running number). Never repeats. */
    public String nextUnitCode(int bankId, LocalDate collectionDate) {
        String code;
        do {
            lastNumber = Math.max(lastNumber, units().size()) + 1;
            code = String.format("BB%d-%s-%04d", bankId, collectionDate.format(DateTimeFormatter.BASIC_ISO_DATE), lastNumber);
        } while (findById(code).isPresent());
        return code;
    }

    @Override
    public void save(BloodUnit unit) {
        Optional<BloodUnit> existing = findById(unit.getUnitCode());
        if (existing.isPresent() && existing.get() != unit) {
            throw new IllegalStateException("Duplicate unit code " + unit.getUnitCode());
        }
        if (!existing.isPresent()) {
            units().add(unit);
        }
    }

    @Override
    public Optional<BloodUnit> findById(String unitCode) {
        if (unitCode == null) {
            return Optional.empty();
        }
        for (BloodUnit u : units()) {
            if (u.getUnitCode().equalsIgnoreCase(unitCode.trim())) {
                return Optional.of(u);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<BloodUnit> findAll() {
        return new ArrayList<>(units());
    }

    @Override
    public void delete(String unitCode) {
        units().removeIf(u -> u.getUnitCode().equals(unitCode));
    }
}
