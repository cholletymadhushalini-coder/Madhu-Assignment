package des.kernel;

/**
 * Holds the current simulation time. Only the {@link Simulation} that owns the
 * clock may move it, and it can never move backwards.
 */
public final class Clock {

    private double now;

    /** Creates a clock at time zero. */
    public Clock() {
        this(0.0);
    }

    /** Creates a clock at the given start time. */
    public Clock(double start) {
        if (Double.isNaN(start) || Double.isInfinite(start)) {
            throw new IllegalArgumentException("Clock start must be a finite number, was " + start);
        }
        this.now = start;
    }

    /** @return the current simulation time */
    public double now() {
        return now;
    }

    /**
     * Moves the clock forward. Package-private so that only the kernel can do it.
     *
     * @throws SchedulingException if {@code time} is earlier than the current time
     */
    void advanceTo(double time) {
        if (time < now) {
            throw new SchedulingException("Clock cannot go backwards: now=" + now + ", requested=" + time);
        }
        now = time;
    }
}
