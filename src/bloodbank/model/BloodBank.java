package bloodbank.model;

import bloodbank.shared.BloodGroup;
import bloodbank.shared.ComponentType;
import bloodbank.shared.UnitStatus;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * A place that collects, tests and stores blood. Kareem owns the stock side
 * (units, stock levels, low stock, expiry). Nour's admin screens create/edit banks (UC-34).
 */
public class BloodBank {
    private final int bankId;
    private String name;
    private String address;
    private String city;
    private String phone;
    private String workingHours;
    private final List<BloodUnit> units = new ArrayList<>(); // aggregation: units can exist on their own

    public BloodBank(int bankId, String name, String address, String city, String phone, String workingHours) {
        this.bankId = bankId;
        this.name = name;
        this.address = address;
        this.city = city;
        this.phone = phone;
        this.workingHours = workingHours;
    }

    public void addUnit(BloodUnit unit) {
        if (unit.getBankId() != bankId) throw new IllegalArgumentException("Unit belongs to another blood bank");
        if (!units.contains(unit)) units.add(unit);
    }

    public List<BloodUnit> getAllUnits() {
        return Collections.unmodifiableList(units);
    }

    private static boolean isInStock(BloodUnit u, LocalDate today) {
        return u.getStatus() == UnitStatus.AVAILABLE && !u.isExpired(today);
    }

    // ---------- Phase 1 methods ----------

    public List<BloodUnit> getAvailableUnits() {
        return getAvailableUnits(LocalDate.now());
    }

    /** NFR-17: expired or unsafe units never appear here. */
    public List<BloodUnit> getAvailableUnits(LocalDate today) {
        return units.stream().filter(u -> isInStock(u, today)).collect(Collectors.toList());
    }

    public int getStockLevel(BloodGroup group, ComponentType component) {
        return getStockLevel(group, component, LocalDate.now());
    }

    public int getStockLevel(BloodGroup group, ComponentType component, LocalDate today) {
        return (int) units.stream()
                .filter(u -> isInStock(u, today) && u.getBloodGroup() == group && u.getComponent() == component)
                .count();
    }

    /** True when at least one blood group is below the minimum level. */
    public boolean checkLowStock(int minPerGroup) {
        return !getLowStockGroups(minPerGroup, LocalDate.now()).isEmpty();
    }

    /** FR-23: stock per blood group and component (available, unexpired units only). */
    public Map<BloodGroup, Map<ComponentType, Integer>> getStockSummary(LocalDate today) {
        Map<BloodGroup, Map<ComponentType, Integer>> summary = new EnumMap<>(BloodGroup.class);
        for (BloodGroup g : BloodGroup.values()) {
            Map<ComponentType, Integer> row = new EnumMap<>(ComponentType.class);
            for (ComponentType c : ComponentType.values()) row.put(c, getStockLevel(g, c, today));
            summary.put(g, row);
        }
        return summary;
    }

    public int getGroupTotal(BloodGroup group, LocalDate today) {
        return (int) units.stream().filter(u -> isInStock(u, today) && u.getBloodGroup() == group).count();
    }

    /** FR-26: groups whose total available stock (all components) is below the minimum. */
    public List<BloodGroup> getLowStockGroups(int minPerGroup, LocalDate today) {
        List<BloodGroup> low = new ArrayList<>();
        for (BloodGroup g : BloodGroup.values()) {
            if (getGroupTotal(g, today) < minPerGroup) low.add(g);
        }
        return low;
    }

    /** FR-27: usable units that expire within the next {@code days} days, soonest first. */
    public List<BloodUnit> getExpiringWithin(int days, LocalDate today) {
        LocalDate limit = today.plusDays(days);
        return units.stream()
                .filter(u -> (u.getStatus() == UnitStatus.AVAILABLE || u.getStatus() == UnitStatus.RESERVED)
                        && !u.isExpired(today) && !u.getExpiryDate().isAfter(limit))
                .sorted(Comparator.comparing(BloodUnit::getExpiryDate).thenComparing(BloodUnit::getUnitCode))
                .collect(Collectors.toList());
    }

    public List<BloodUnit> removeExpired() {
        return removeExpired(LocalDate.now());
    }

    /** FR-25: every unit past its expiry date that is not already finished becomes EXPIRED. */
    public List<BloodUnit> removeExpired(LocalDate today) {
        List<BloodUnit> changed = new ArrayList<>();
        for (BloodUnit u : units) {
            UnitStatus s = u.getStatus();
            boolean stillOnShelf = s == UnitStatus.QUARANTINED || s == UnitStatus.AVAILABLE || s == UnitStatus.RESERVED;
            if (stillOnShelf && u.isExpired(today)) {
                u.updateStatus(UnitStatus.EXPIRED, today);
                changed.add(u);
            }
        }
        return changed;
    }

    public int getBankId() { return bankId; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getPhone() { return phone; }
    public String getWorkingHours() { return workingHours; }
    public void setName(String name) { this.name = name; }
    public void setAddress(String address) { this.address = address; }
    public void setCity(String city) { this.city = city; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setWorkingHours(String workingHours) { this.workingHours = workingHours; }

    @Override
    public String toString() {
        return name + " (" + city + ")";
    }
}
