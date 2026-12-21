package com.bloodbank.model;

import com.bloodbank.enums.BloodGroup;
import com.bloodbank.enums.ComponentType;
import com.bloodbank.enums.UnitStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;


public class BloodBank {

    private static int nextId = 1;

    private int bankId;
    private String name;
    private String address;
    private String phone;
    private String workingHours;
    private final List<BloodUnit> units = new ArrayList<>();

    public BloodBank(String name, String address, String phone, String workingHours) {
        this.bankId = nextId++;
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.workingHours = workingHours;
    }

    public void addUnit(BloodUnit unit) {
        if (!units.contains(unit)) {
            units.add(unit);
            unit.setBloodBank(this);
        }
    }

    public List<BloodUnit> getAllUnits() {
        return Collections.unmodifiableList(units);
    }

    private static boolean isInStock(BloodUnit u, LocalDate today) {
        return u.getStatus() == UnitStatus.AVAILABLE && !u.isExpired(today);
    }

    /** Expired or unsafe units never appear here (NFR-17). */
    public List<BloodUnit> getAvailableUnits() {
        List<BloodUnit> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (BloodUnit u : units) {
            if (isInStock(u, today)) {
                result.add(u);
            }
        }
        return result;
    }

    public int getStockLevel(BloodGroup group, ComponentType component) {
        int count = 0;
        LocalDate today = LocalDate.now();
        for (BloodUnit u : units) {
            if (isInStock(u, today) && u.getBloodGroup() == group && u.getComponent() == component) {
                count++;
            }
        }
        return count;
    }

    /** FR-23: stock per blood group and component. */
    public Map<BloodGroup, Map<ComponentType, Integer>> getStockSummary() {
        Map<BloodGroup, Map<ComponentType, Integer>> summary = new EnumMap<>(BloodGroup.class);
        for (BloodGroup g : BloodGroup.values()) {
            Map<ComponentType, Integer> row = new EnumMap<>(ComponentType.class);
            for (ComponentType c : ComponentType.values()) {
                row.put(c, getStockLevel(g, c));
            }
            summary.put(g, row);
        }
        return summary;
    }

    public int getGroupTotal(BloodGroup group) {
        int count = 0;
        LocalDate today = LocalDate.now();
        for (BloodUnit u : units) {
            if (isInStock(u, today) && u.getBloodGroup() == group) {
                count++;
            }
        }
        return count;
    }

    /** FR-26: blood groups whose available stock is below the minimum. */
    public List<BloodGroup> getLowStockGroups(int minPerGroup) {
        List<BloodGroup> low = new ArrayList<>();
        for (BloodGroup g : BloodGroup.values()) {
            if (getGroupTotal(g) < minPerGroup) {
                low.add(g);
            }
        }
        return low;
    }

    public boolean checkLowStock(int minPerGroup) {
        return !getLowStockGroups(minPerGroup).isEmpty();
    }

    /** FR-27: usable units that expire within the next few days, soonest first. */
    public List<BloodUnit> getExpiringWithin(int days) {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(days);
        List<BloodUnit> result = new ArrayList<>();
        for (BloodUnit u : units) {
            boolean usable = u.getStatus() == UnitStatus.AVAILABLE || u.getStatus() == UnitStatus.RESERVED;
            if (usable && !u.isExpired(today) && !u.getExpiryDate().isAfter(limit)) {
                result.add(u);
            }
        }
        result.sort(Comparator.comparing(BloodUnit::getExpiryDate));
        return result;
    }

    /** FR-25: every unit past its expiry date that is still on the shelf becomes EXPIRED. */
    public List<BloodUnit> removeExpired() {
        LocalDate today = LocalDate.now();
        List<BloodUnit> changed = new ArrayList<>();
        for (BloodUnit u : units) {
            UnitStatus s = u.getStatus();
            boolean onShelf = s == UnitStatus.QUARANTINED || s == UnitStatus.AVAILABLE || s == UnitStatus.RESERVED;
            if (onShelf && u.isExpired(today)) {
                u.updateStatus(UnitStatus.EXPIRED, today);
                changed.add(u);
            }
        }
        return changed;
    }

    public int getBankId() { return bankId; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getPhone() { return phone; }
    public String getWorkingHours() { return workingHours; }

    public void setName(String name) { this.name = name; }
    public void setAddress(String address) { this.address = address; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setWorkingHours(String workingHours) { this.workingHours = workingHours; }

    @Override
    public String toString() {
        return name;
    }
}
