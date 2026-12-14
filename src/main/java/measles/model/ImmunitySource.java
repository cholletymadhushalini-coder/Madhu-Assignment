package measles.model;

/** Where a person's possible protection comes from (from vaccination.csv). */
public enum ImmunitySource {
    NONE,
    ONE_DOSE,
    TWO_DOSE,
    NATURAL;

    /** Eligible for one more dose in the catch-up campaign. */
    public boolean canReceiveDose() {
        return this == NONE || this == ONE_DOSE;
    }

    /**
     * @return the source after one extra dose
     * @throws IllegalStateException if this source cannot receive a dose
     */
    public ImmunitySource withExtraDose() {
        return switch (this) {
            case NONE -> ONE_DOSE;
            case ONE_DOSE -> TWO_DOSE;
            default -> throw new IllegalStateException(this + " cannot receive another dose");
        };
    }
}
