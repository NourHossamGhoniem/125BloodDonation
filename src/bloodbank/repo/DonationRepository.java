package bloodbank.repo;

import bloodbank.model.Donation;
import bloodbank.model.HealthScreening;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/** In-memory storage for donations and for failed screenings (deferrals, FR-17). */
public class DonationRepository {
    private final Map<Integer, Donation> byId = new LinkedHashMap<>();
    private final Map<Integer, List<HealthScreening>> deferralsByDonor = new HashMap<>();
    private final AtomicInteger sequence = new AtomicInteger(1000);

    public int nextId() {
        return sequence.incrementAndGet();
    }

    public void save(Donation d) {
        byId.put(d.getDonationId(), d);
    }

    public Optional<Donation> findById(int donationId) {
        return Optional.ofNullable(byId.get(donationId));
    }

    public List<Donation> findAll() {
        return new ArrayList<>(byId.values());
    }

    /** UC-09 (Sama): full history of one donor. */
    public List<Donation> findByDonor(int donorId) {
        return byId.values().stream().filter(d -> d.getDonorId() == donorId).collect(Collectors.toList());
    }

    /** Donations of a bank whose lab results have not been entered yet. */
    public List<Donation> findAwaitingResults(int bankId) {
        return byId.values().stream()
                .filter(d -> d.getBankId() == bankId && d.getTestResult() == null)
                .collect(Collectors.toList());
    }

    public void saveDeferral(int donorId, HealthScreening failed) {
        deferralsByDonor.computeIfAbsent(donorId, k -> new ArrayList<>()).add(failed);
    }

    public List<HealthScreening> getDeferrals(int donorId) {
        return Collections.unmodifiableList(deferralsByDonor.getOrDefault(donorId, Collections.emptyList()));
    }
}
