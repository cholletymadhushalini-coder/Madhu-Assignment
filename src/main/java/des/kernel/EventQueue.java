package des.kernel;

import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.PriorityQueue;

/**
 * Future events, always yielding the earliest next. Ties in time are broken by
 * rank and then by scheduling order, so the order is fully deterministic.
 */
public final class EventQueue {

    /** Time, then rank, then first-scheduled-first. */
    static final Comparator<Event> ORDER = Comparator
            .comparingDouble(Event::getTime)
            .thenComparingInt(Event::getRank)
            .thenComparingLong(Event::getSequence);

    private final PriorityQueue<Event> events = new PriorityQueue<>(ORDER);
    private long nextSequence;

    /** Adds an event. The same event object cannot be added twice. */
    public void add(Event event) {
        if (event == null) {
            throw new IllegalArgumentException("Cannot schedule a null event");
        }
        event.assignSequence(nextSequence++);
        events.add(event);
    }

    /** Removes and returns the earliest event. */
    public Event next() {
        Event e = events.poll();
        if (e == null) {
            throw new NoSuchElementException("The event queue is empty");
        }
        return e;
    }

    /** @return the earliest event without removing it, or {@code null} if empty */
    public Event peek() {
        return events.peek();
    }

    public boolean isEmpty() {
        return events.isEmpty();
    }

    public int size() {
        return events.size();
    }

    public void clear() {
        events.clear();
    }
}
