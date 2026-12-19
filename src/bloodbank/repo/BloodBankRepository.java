package bloodbank.repo;

import bloodbank.model.BloodBank;

import java.util.*;

/** In-memory storage for blood banks. Nour may replace the storage behind these methods (file/DB). */
public class BloodBankRepository {
    private final Map<Integer, BloodBank> byId = new LinkedHashMap<>();

    public void save(BloodBank bank) {
        byId.put(bank.getBankId(), bank);
    }

    public Optional<BloodBank> findById(int bankId) {
        return Optional.ofNullable(byId.get(bankId));
    }

    public List<BloodBank> findAll() {
        return new ArrayList<>(byId.values());
    }
}
