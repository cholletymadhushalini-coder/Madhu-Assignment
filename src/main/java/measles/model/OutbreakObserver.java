package measles.model;

/**
 * Observer of one outbreak. The model calls these methods; it never prints or
 * draws anything itself. Recorders and displays implement this interface.
 */
public interface OutbreakObserver {

    /** {@code person} became EXPOSED on {@code day}; infector is null for the seed. */
    default void onExposed(Person person, Person infector, int day) {
    }

    /** {@code person} was detected as a rash case on {@code day}. */
    default void onDetected(Person person, int day) {
    }

    /** {@code person} moved to {@code state} on {@code day}. */
    default void onStateChanged(Person person, DiseaseState state, int day) {
    }
}
