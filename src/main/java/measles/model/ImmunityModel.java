package measles.model;

import measles.data.AgeBand;

/** Strategy: how likely a source is to actually protect its holder. */
public interface ImmunityModel {

    /**
     * @return probability in [0,1] that {@code source} protects a person in {@code band}
     * @throws IllegalArgumentException if the combination has no defined value
     */
    double effectiveness(ImmunitySource source, AgeBand band);

    /** Short name shown in output, e.g. "A (Perry)". */
    String displayName();
}
