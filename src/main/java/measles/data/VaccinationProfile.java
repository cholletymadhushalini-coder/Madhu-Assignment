package measles.data;

import measles.model.ImmunitySource;

/**
 * Proportions (0..1) of one band in one board holding each immunity source.
 * Immutable.
 */
public record VaccinationProfile(double none, double oneDose, double twoDose, double natural) {

    public VaccinationProfile {
        for (double v : new double[] {none, oneDose, twoDose, natural}) {
            if (Double.isNaN(v) || v < 0 || v > 1) {
                throw new IllegalArgumentException("Proportion out of range [0,1]: " + v);
            }
        }
        double sum = none + oneDose + twoDose + natural;
        if (Math.abs(sum - 1.0) > 0.005) {
            throw new IllegalArgumentException("Proportions must sum to 1, sum was " + sum);
        }
    }

    /** Builds a profile from percentages as written in vaccination.csv. */
    public static VaccinationProfile fromPercentages(double none, double one, double two, double natural) {
        return new VaccinationProfile(none / 100.0, one / 100.0, two / 100.0, natural / 100.0);
    }

    /**
     * Walks the cumulative thresholds in the order none, one, two, natural.
     *
     * @param u a uniform draw in [0,1)
     */
    public ImmunitySource draw(double u) {
        double edge = none;
        if (u < edge) {
            return ImmunitySource.NONE;
        }
        edge += oneDose;
        if (u < edge) {
            return ImmunitySource.ONE_DOSE;
        }
        edge += twoDose;
        if (u < edge) {
            return ImmunitySource.TWO_DOSE;
        }
        // natural, or rounding left over at the top of the range
        return natural > 0 ? ImmunitySource.NATURAL : lastNonZero();
    }

    private ImmunitySource lastNonZero() {
        if (twoDose > 0) {
            return ImmunitySource.TWO_DOSE;
        }
        if (oneDose > 0) {
            return ImmunitySource.ONE_DOSE;
        }
        return ImmunitySource.NONE;
    }

    public double proportion(ImmunitySource source) {
        return switch (source) {
            case NONE -> none;
            case ONE_DOSE -> oneDose;
            case TWO_DOSE -> twoDose;
            case NATURAL -> natural;
        };
    }
}
