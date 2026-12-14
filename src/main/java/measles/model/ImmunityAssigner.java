package measles.model;

import java.util.Random;

import measles.data.AgeBand;
import measles.data.DataPack;
import measles.data.VaccinationProfile;

/**
 * Step 2 of the guidance: give each person a source drawn from their band's
 * proportions, then draw again, independently, against that source's
 * effectiveness to decide whether they start immune.
 */
public final class ImmunityAssigner {

    private final ImmunityModel immunity;
    private final boolean fullySusceptible;

    public ImmunityAssigner(ImmunityModel immunity, boolean fullySusceptible) {
        if (immunity == null) {
            throw new IllegalArgumentException("An immunity model is required");
        }
        this.immunity = immunity;
        this.fullySusceptible = fullySusceptible;
    }

    public void assign(Population population, DataPack data, Random rng) {
        for (AgeBand band : AgeBand.values()) {
            VaccinationProfile profile = data.vaccination(population.getBoard(), band);
            for (Person p : population.band(band)) {
                ImmunitySource source = fullySusceptible ? ImmunitySource.NONE : profile.draw(rng.nextDouble());
                p.setSource(source);
                p.setInitiallyImmune(isProtected(source, band, rng));
            }
        }
    }

    /** One Bernoulli draw against the effectiveness of {@code source}. */
    public boolean isProtected(ImmunitySource source, AgeBand band, Random rng) {
        double e = immunity.effectiveness(source, band);
        return e > 0 && rng.nextDouble() < e;
    }

    public ImmunityModel getImmunityModel() {
        return immunity;
    }
}
