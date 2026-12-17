package tn.esprit.applicationservice.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Cycle de vie d'une candidature.
 * PENDING -> UNDER_REVIEW -> ACCEPTED | REJECTED ; PENDING | UNDER_REVIEW -> WITHDRAWN.
 * ACCEPTED, REJECTED et WITHDRAWN sont des statuts finaux.
 */
public enum ApplicationStatus {
    PENDING,
    UNDER_REVIEW,
    ACCEPTED,
    REJECTED,
    WITHDRAWN;

    /** Statuts atteignables depuis ce statut. */
    public Set<ApplicationStatus> nextAllowed() {
        return switch (this) {
            case PENDING -> EnumSet.of(UNDER_REVIEW, WITHDRAWN);
            case UNDER_REVIEW -> EnumSet.of(ACCEPTED, REJECTED, WITHDRAWN);
            case ACCEPTED, REJECTED, WITHDRAWN -> EnumSet.noneOf(ApplicationStatus.class);
        };
    }

    public boolean canMoveTo(ApplicationStatus target) {
        return target != null && nextAllowed().contains(target);
    }

    public boolean isFinal() {
        return nextAllowed().isEmpty();
    }
}
