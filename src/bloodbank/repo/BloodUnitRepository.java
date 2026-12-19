package bloodbank.repo;

import bloodbank.model.BloodUnit;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/** In-memory storage for blood units, plus the unique unit code generator (FR-18). */
public class BloodUnitRepository {
    private final Map<String, BloodUnit> byCode = new LinkedHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger(0);

    /** Example: BB1-20261219-0007 (bank 1, collection date, running number). Never repeats. */
    public String nextUnitCode(int bankId, LocalDate collectionDate) {
        return String.format("BB%d-%s-%04d", bankId,
                collectionDate.format(DateTimeFormatter.BASIC_ISO_DATE), sequence.incrementAndGet());
    }

    public void save(BloodUnit unit) {
        BloodUnit existing = byCode.get(unit.getUnitCode());
        if (existing != null && existing != unit) {
            throw new IllegalStateException("Duplicate unit code " + unit.getUnitCode());
        }
        byCode.put(unit.getUnitCode(), unit);
    }

    public Optional<BloodUnit> findByCode(String unitCode) {
        return Optional.ofNullable(unitCode == null ? null : byCode.get(unitCode.trim()));
    }

    public List<BloodUnit> findByBank(int bankId) {
        return byCode.values().stream().filter(u -> u.getBankId() == bankId).collect(Collectors.toList());
    }

    public List<BloodUnit> findAll() {
        return new ArrayList<>(byCode.values());
    }
}
