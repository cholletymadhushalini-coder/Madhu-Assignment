package measles.model;

import measles.data.AgeBand;

/**
 * One member of the synthetic population. Holds only what the model needs:
 * band, immunity source, disease state, and who infected them and when.
 */
public final class Person {

    /** Value of {@link #getInfectedBy()} for the seed and for people never infected. */
    public static final int NO_INFECTOR = -1;

    private final int id;
    private final AgeBand band;
    private ImmunitySource source = ImmunitySource.NONE;
    private DiseaseState state = DiseaseState.SUSCEPTIBLE;
    private int infectedBy = NO_INFECTOR;
    private int exposureDay = -1;
    private boolean detected;

    public Person(int id, AgeBand band) {
        if (id < 0) {
            throw new IllegalArgumentException("id must not be negative");
        }
        if (band == null) {
            throw new IllegalArgumentException("band is required");
        }
        this.id = id;
        this.band = band;
    }

    /**
     * Moves to the next disease state.
     *
     * @throws IllegalTransitionException if {@code target} is not the next state
     */
    public void moveTo(DiseaseState target) {
        if (!state.canMoveTo(target)) {
            throw new IllegalTransitionException(this, target);
        }
        state = target;
    }

    /** SUSCEPTIBLE to EXPOSED, recording the day and the infector (null for the seed). */
    public void expose(int day, Person infector) {
        if (day < 0) {
            throw new IllegalArgumentException("day must not be negative");
        }
        moveTo(DiseaseState.EXPOSED);
        exposureDay = day;
        infectedBy = infector == null ? NO_INFECTOR : infector.id;
    }

    /**
     * Sets the starting condition before the run: immune people start RECOVERED.
     * Allowed only while the person has never been exposed.
     */
    public void setInitiallyImmune(boolean immune) {
        if (exposureDay >= 0 || state.isActive()) {
            throw new IllegalStateException("Immunity can only be set before the outbreak starts");
        }
        state = immune ? DiseaseState.RECOVERED : DiseaseState.SUSCEPTIBLE;
    }

    /** Marks a rash case as detected. Only possible while the rash is showing. */
    public void markDetected() {
        if (state != DiseaseState.INFECTIOUS_RASH) {
            throw new IllegalStateException("Detection cannot happen before INFECTIOUS_RASH (state is " + state + ")");
        }
        detected = true;
    }

    public void setSource(ImmunitySource source) {
        if (source == null) {
            throw new IllegalArgumentException("source is required");
        }
        this.source = source;
    }

    public int getId() {
        return id;
    }

    public AgeBand getBand() {
        return band;
    }

    public ImmunitySource getSource() {
        return source;
    }

    public DiseaseState getState() {
        return state;
    }

    public boolean isSusceptible() {
        return state == DiseaseState.SUSCEPTIBLE;
    }

    public int getInfectedBy() {
        return infectedBy;
    }

    public int getExposureDay() {
        return exposureDay;
    }

    public boolean isDetected() {
        return detected;
    }

    @Override
    public String toString() {
        return "Person#" + id + "[" + band + ", " + source + ", " + state + "]";
    }
}
