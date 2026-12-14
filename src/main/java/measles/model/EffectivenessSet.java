package measles.model;

import measles.data.AgeBand;

/**
 * The two published parameter sets for immunity effectiveness. Each constant is
 * an immutable, shared {@link ImmunityModel} (Strategy + Flyweight).
 */
public enum EffectivenessSet implements ImmunityModel {
    A("Perry", 0.947, 0.995),
    B("Uzicanin", 0.920, 0.941);

    /** Natural immunity, bands 30-44y and 45-56y. */
    public static final double NATURAL_YOUNGER = 0.90;
    /** Natural immunity, bands 57-64y and 65+y. */
    public static final double NATURAL_OLDER = 0.99;

    private final String source;
    private final double oneDose;
    private final double twoDose;

    EffectivenessSet(String source, double oneDose, double twoDose) {
        this.source = source;
        this.oneDose = oneDose;
        this.twoDose = twoDose;
    }

    @Override
    public double effectiveness(ImmunitySource immunity, AgeBand band) {
        return switch (immunity) {
            case NONE -> 0.0;
            case ONE_DOSE -> oneDose;
            case TWO_DOSE -> twoDose;
            case NATURAL -> natural(band);
        };
    }

    private static double natural(AgeBand band) {
        return switch (band) {
            case AGE_30_44, AGE_45_56 -> NATURAL_YOUNGER;
            case AGE_57_64, AGE_65_PLUS -> NATURAL_OLDER;
            default -> throw new IllegalArgumentException("Natural immunity is not defined for band " + band);
        };
    }

    @Override
    public String displayName() {
        return name() + " (" + source + ")";
    }

    /**
     * Parses "A", "b", "perry" or "uzicanin".
     *
     * @throws IllegalArgumentException for anything else
     */
    public static EffectivenessSet parse(String text) {
        String t = text == null ? "" : text.trim().toLowerCase();
        for (EffectivenessSet s : values()) {
            if (s.name().equalsIgnoreCase(t) || s.source.equalsIgnoreCase(t)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Effectiveness set must be A (Perry) or B (Uzicanin), was '" + text + "'");
    }
}
