package bloodbank.shared;

import java.util.EnumSet;
import java.util.Set;

/**
 * Shared enum. Phase 1 had 6 values; the refined design adds EXPIRED
 * (FR-25: units are marked expired automatically when the date passes).
 * The allowed moves below ARE the BloodUnit state diagram.
 */
public enum UnitStatus {
    QUARANTINED, AVAILABLE, RESERVED, DISPATCHED, USED, DISCARDED, EXPIRED;

    public Set<UnitStatus> next() {
        switch (this) {
            case QUARANTINED:
                return EnumSet.of(AVAILABLE, DISCARDED, EXPIRED);
            case AVAILABLE:
                return EnumSet.of(RESERVED, DISCARDED, EXPIRED);
            case RESERVED:
                return EnumSet.of(AVAILABLE, DISPATCHED, DISCARDED, EXPIRED);
            case DISPATCHED:
                return EnumSet.of(USED, DISCARDED);
            default: // USED, DISCARDED, EXPIRED are final states
                return EnumSet.noneOf(UnitStatus.class);
        }
    }

    public boolean canMoveTo(UnitStatus target) {
        return next().contains(target);
    }

    public boolean isFinal() {
        return next().isEmpty();
    }
}
