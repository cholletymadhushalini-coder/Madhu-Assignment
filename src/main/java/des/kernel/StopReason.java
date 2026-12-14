package des.kernel;

/** Why a call to {@link Simulation#run()} or {@link Simulation#runUntil(double)} returned. */
public enum StopReason {
    /** No events were left. */
    QUEUE_EMPTY,
    /** The next event was later than the time limit; it is left in the queue. */
    TIME_LIMIT,
    /** {@link Simulation#stop()} was called by an event. */
    STOPPED
}
