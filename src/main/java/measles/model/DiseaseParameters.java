package measles.model;

/**
 * The fixed disease parameters from the brief plus the transmission probability.
 * Immutable; one instance is shared by every person and event in a run.
 */
public record DiseaseParameters(int latentDays, int preRashDays, int rashDays,
                                double detectionProbability, double transmissionProbability) {

    public static final int LATENT_DAYS = 10;
    public static final int PRERASH_DAYS = 4;
    public static final int RASH_DAYS = 4;
    public static final double DETECTION_PROBABILITY = 0.60;

    public DiseaseParameters {
        if (latentDays < 1 || preRashDays < 1 || rashDays < 1) {
            throw new IllegalArgumentException("Every stage must last at least one day");
        }
        checkProbability("detection probability", detectionProbability);
        checkProbability("transmission probability", transmissionProbability);
    }

    /** The brief's values with the given transmission probability. */
    public static DiseaseParameters standard(double p) {
        return new DiseaseParameters(LATENT_DAYS, PRERASH_DAYS, RASH_DAYS, DETECTION_PROBABILITY, p);
    }

    public int infectiousDays() {
        return preRashDays + rashDays;
    }

    private static void checkProbability(String name, double v) {
        if (Double.isNaN(v) || v < 0 || v > 1) {
            throw new IllegalArgumentException(name + " must be between 0 and 1, was " + v);
        }
    }
}
