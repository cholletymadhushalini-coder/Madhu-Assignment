package measles.model;

/**
 * The five disease states (State pattern on an enum). Each state knows the
 * single state that may follow it, so a transition can never be skipped.
 */
public enum DiseaseState {
    SUSCEPTIBLE,
    EXPOSED,
    INFECTIOUS_PRERASH,
    INFECTIOUS_RASH,
    RECOVERED;

    /** @return the only state this one may move to, or {@code null} for RECOVERED */
    public DiseaseState next() {
        return switch (this) {
            case SUSCEPTIBLE -> EXPOSED;
            case EXPOSED -> INFECTIOUS_PRERASH;
            case INFECTIOUS_PRERASH -> INFECTIOUS_RASH;
            case INFECTIOUS_RASH -> RECOVERED;
            case RECOVERED -> null;
        };
    }

    public boolean canMoveTo(DiseaseState target) {
        return target != null && target == next();
    }

    public boolean isInfectious() {
        return this == INFECTIOUS_PRERASH || this == INFECTIOUS_RASH;
    }

    /** Exposed or infectious: the person still has illness events to come. */
    public boolean isActive() {
        return this == EXPOSED || isInfectious();
    }

    public boolean isFinal() {
        return this == RECOVERED;
    }
}
