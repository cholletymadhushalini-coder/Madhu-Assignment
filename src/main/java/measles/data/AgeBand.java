package measles.data;

/** The nine age bands used by every file in the data pack, in file order. */
public enum AgeBand {
    AGE_0_1("0-1y"),
    AGE_2_4("2-4y"),
    AGE_5_15("5-15y"),
    AGE_16_24("16-24y"),
    AGE_25_29("25-29y"),
    AGE_30_44("30-44y"),
    AGE_45_56("45-56y"),
    AGE_57_64("57-64y"),
    AGE_65_PLUS("65+y");

    private final String label;

    AgeBand(String label) {
        this.label = label;
    }

    /** @return the label as written in the CSV files, e.g. {@code "5-15y"} */
    public String label() {
        return label;
    }

    /** Babies under two are too young for the catch-up campaign. */
    public boolean isCatchUpEligible() {
        return this != AGE_0_1;
    }

    /**
     * Bands old enough that natural (pre-vaccine era) immunity is defined for them.
     */
    public boolean mayHaveNaturalImmunity() {
        return ordinal() >= AGE_30_44.ordinal();
    }

    /**
     * Looks up a band by its CSV label.
     *
     * @throws IllegalArgumentException if no band has that label
     */
    public static AgeBand fromLabel(String text) {
        String t = text == null ? "" : text.trim();
        for (AgeBand b : values()) {
            if (b.label.equals(t)) {
                return b;
            }
        }
        throw new IllegalArgumentException("Unknown age band '" + text + "'");
    }

    @Override
    public String toString() {
        return label;
    }
}
