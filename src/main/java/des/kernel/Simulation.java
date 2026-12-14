package des.kernel;

/**
 * The run loop of a discrete-event simulation: take the next event, move the
 * clock to its time, execute it, repeat. Contains no knowledge of what is being
 * simulated, so it can be reused unchanged for any event-driven model.
 */
public final class Simulation {

    private final Clock clock;
    private final EventQueue queue;
    private long eventsExecuted;
    private boolean stopRequested;

    public Simulation() {
        this(new Clock(), new EventQueue());
    }

    /** Composition: the simulation owns exactly one clock and one queue. */
    public Simulation(Clock clock, EventQueue queue) {
        if (clock == null || queue == null) {
            throw new IllegalArgumentException("Clock and queue are required");
        }
        this.clock = clock;
        this.queue = queue;
    }

    /**
     * Schedules an event.
     *
     * @throws SchedulingException if the event is earlier than the current time
     */
    public void schedule(Event event) {
        if (event == null) {
            throw new IllegalArgumentException("Cannot schedule a null event");
        }
        if (event.getTime() < clock.now()) {
            throw new SchedulingException("Event " + event + " is in the past (now=" + clock.now() + ")");
        }
        queue.add(event);
    }

    /** Runs until no events remain or {@link #stop()} is called. */
    public StopReason run() {
        return runUntil(Double.POSITIVE_INFINITY);
    }

    /**
     * Runs every event whose time is not later than {@code endTime}. Events after
     * the limit stay in the queue, so {@link #hasPendingEvents()} tells the caller
     * whether the limit cut the run short.
     */
    public StopReason runUntil(double endTime) {
        stopRequested = false;
        while (!queue.isEmpty()) {
            if (stopRequested) {
                return StopReason.STOPPED;
            }
            if (queue.peek().getTime() > endTime) {
                return StopReason.TIME_LIMIT;
            }
            Event next = queue.next();
            clock.advanceTo(next.getTime());
            next.execute(this);
            eventsExecuted++;
        }
        return stopRequested ? StopReason.STOPPED : StopReason.QUEUE_EMPTY;
    }

    /** Asks the loop to stop after the event that is currently executing. */
    public void stop() {
        stopRequested = true;
    }

    public double now() {
        return clock.now();
    }

    public boolean hasPendingEvents() {
        return !queue.isEmpty();
    }

    public int pendingEvents() {
        return queue.size();
    }

    public long getEventsExecuted() {
        return eventsExecuted;
    }
}
