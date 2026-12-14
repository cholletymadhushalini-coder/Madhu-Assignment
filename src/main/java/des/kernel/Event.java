package des.kernel;

/**
 * An action that happens at one moment of simulated time (Command pattern).
 * <p>
 * Subclasses supply the behaviour in {@link #execute(Simulation)}. The kernel
 * knows nothing about what an event means; it only orders events by
 * {@link #getTime() time}, then by {@link #getRank() rank} (lower first), then
 * by the order in which they were scheduled.
 */
public abstract class Event {

    private final double time;
    private final int rank;
    private long sequence = -1;

    /** An event at {@code time} with the default rank 0. */
    protected Event(double time) {
        this(time, 0);
    }

    /**
     * @param time when the event happens; must be finite and not negative
     * @param rank tie-break for events at the same time; lower ranks run first
     */
    protected Event(double time, int rank) {
        if (Double.isNaN(time) || Double.isInfinite(time) || time < 0) {
            throw new SchedulingException("Event time must be a finite, non-negative number, was " + time);
        }
        this.time = time;
        this.rank = rank;
    }

    /** Behaviour of the event. It may schedule further events on {@code simulation}. */
    protected abstract void execute(Simulation simulation);

    public final double getTime() {
        return time;
    }

    public final int getRank() {
        return rank;
    }

    /** @return the order in which the queue accepted this event, or -1 if never queued */
    public final long getSequence() {
        return sequence;
    }

    final void assignSequence(long value) {
        if (sequence >= 0) {
            throw new SchedulingException("Event has already been scheduled once: " + this);
        }
        sequence = value;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[t=" + time + ", rank=" + rank + ", seq=" + sequence + "]";
    }
}
