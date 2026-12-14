package measles.model.intervention;

import java.util.Random;

import measles.model.ImmunityAssigner;
import measles.model.Person;
import measles.model.Population;

/**
 * Once, at the start: each eligible person (source NONE or ONE_DOSE, aged 2+)
 * receives one extra dose with probability {@code coverage}. If still
 * susceptible they get a fresh draw at the new effectiveness; anyone already
 * immune stays immune.
 */
public final class CatchUpVaccination implements Intervention {

    private final double coverage;
    private int dosesGiven;
    private int newlyProtected;

    public CatchUpVaccination(double coverage) {
        if (Double.isNaN(coverage) || coverage < 0 || coverage > 1) {
            throw new IllegalArgumentException("Catch-up coverage must be between 0 and 1, was " + coverage);
        }
        this.coverage = coverage;
    }

    @Override
    public String name() {
        return String.format("Catch-up vaccination (c=%.2f)", coverage);
    }

    @Override
    public void beforeSeeding(Population population, ImmunityAssigner immunity, Random rng) {
        dosesGiven = 0;
        newlyProtected = 0;
        for (Person p : population.people()) {
            if (!p.getBand().isCatchUpEligible() || !p.getSource().canReceiveDose()) {
                continue;
            }
            if (rng.nextDouble() >= coverage) {
                continue;
            }
            p.setSource(p.getSource().withExtraDose());
            dosesGiven++;
            if (p.isSusceptible() && immunity.isProtected(p.getSource(), p.getBand(), rng)) {
                p.setInitiallyImmune(true);
                newlyProtected++;
            }
        }
    }

    public double getCoverage() {
        return coverage;
    }

    /** @return doses given in the most recent run */
    public int getDosesGiven() {
        return dosesGiven;
    }

    /** @return people who moved from susceptible to immune in the most recent run */
    public int getNewlyProtected() {
        return newlyProtected;
    }
}
