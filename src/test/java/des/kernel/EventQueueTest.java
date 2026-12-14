package des.kernel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.Test;

public class EventQueueTest {

    /** Minimal event that records its name when executed. */
    static final class Named extends Event {
        final String name;
        final List<String> log;

        Named(double t, int rank, String name, List<String> log) {
            super(t, rank);
            this.name = name;
            this.log = log;
        }

        @Override
        protected void execute(Simulation s) {
            log.add(name);
        }
    }

    @Test
    public void yieldsEarliestTimeFirstWhateverTheInsertionOrder() {
        EventQueue q = new EventQueue();
        List<String> log = new ArrayList<>();
        q.add(new Named(5, 0, "c", log));
        q.add(new Named(1, 0, "a", log));
        q.add(new Named(3, 0, "b", log));
        assertEquals(1.0, q.next().getTime(), 0);
        assertEquals(3.0, q.next().getTime(), 0);
        assertEquals(5.0, q.next().getTime(), 0);
        assertTrue(q.isEmpty());
    }

    @Test
    public void sameTimeOrderedByRankThenFirstScheduled() {
        EventQueue q = new EventQueue();
        List<String> log = new ArrayList<>();
        Named contact1 = new Named(14, 1, "contact1", log);
        Named rash = new Named(14, 0, "rash", log);
        Named contact2 = new Named(14, 1, "contact2", log);
        q.add(contact1);
        q.add(rash);
        q.add(contact2);
        assertSame(rash, q.next());
        assertSame(contact1, q.next());
        assertSame(contact2, q.next());
    }

    @Test
    public void peekDoesNotRemove() {
        EventQueue q = new EventQueue();
        q.add(new Named(2, 0, "x", new ArrayList<>()));
        assertEquals(1, q.size());
        q.peek();
        assertEquals(1, q.size());
    }

    @Test
    public void peekOnEmptyIsNull() {
        assertNull(new EventQueue().peek());
    }

    @Test(expected = NoSuchElementException.class)
    public void nextOnEmptyThrows() {
        new EventQueue().next();
    }

    @Test(expected = SchedulingException.class)
    public void sameEventCannotBeQueuedTwice() {
        EventQueue q = new EventQueue();
        Named e = new Named(1, 0, "x", new ArrayList<>());
        q.add(e);
        q.add(e);
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullEventRejected() {
        new EventQueue().add(null);
    }

    @Test(expected = SchedulingException.class)
    public void negativeTimeRejected() {
        new Named(-1, 0, "x", new ArrayList<>());
    }

    @Test(expected = SchedulingException.class)
    public void nanTimeRejected() {
        new Named(Double.NaN, 0, "x", new ArrayList<>());
    }
}
