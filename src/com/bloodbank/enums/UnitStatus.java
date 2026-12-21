package com.bloodbank.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Status of a blood unit. The allowed moves below are the BloodUnit state diagram.
 * EXPIRED was added in the refined design (FR-25: units expire automatically).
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
            default: // USED, DISCARDED and EXPIRED are final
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
