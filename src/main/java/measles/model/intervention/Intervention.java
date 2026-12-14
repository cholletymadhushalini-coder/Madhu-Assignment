package measles.model.intervention;

import java.util.Random;

import measles.model.ImmunityAssigner;
import measles.model.Person;
import measles.model.Population;

/**
 * A switchable public-health measure (Strategy). Each intervention overrides
 * only the hook it needs: one acts once before the seed is introduced, the
 * other filters contacts during the run.
 */
public interface Intervention {

    /** Name shown in output. */
    String name();

    /** Called once, after immunity is assigned and before the seed case. */
    default void beforeSeeding(Population population, ImmunityAssigner immunity, Random rng) {
    }

    /** @return false to block {@code person}'s contact event today */
    default boolean permitsContact(Person person) {
        return true;
    }
}
