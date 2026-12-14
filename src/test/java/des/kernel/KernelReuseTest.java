package des.kernel;

import static org.junit.Assert.assertEquals;

import java.util.ArrayDeque;
import java.util.Deque;

import org.junit.Test;

/**
 * Evidence that the kernel is reusable unchanged: a post-office queue with one
 * clerk, written using only des.kernel.
 */
public class KernelReuseTest {

    static final class PostOffice {
        final Deque<Integer> waiting = new ArrayDeque<>();
        boolean clerkBusy;
        int served;
        double lastDeparture;
    }

    static final class Arrival extends Event {
        final PostOffice po;
        final int customer;

        Arrival(double t, PostOffice po, int customer) {
            super(t);
            this.po = po;
            this.customer = customer;
        }

        @Override
        protected void execute(Simulation s) {
            if (po.clerkBusy) {
                po.waiting.add(customer);
            } else {
                po.clerkBusy = true;
                s.schedule(new Departure(s.now() + 3, po));
            }
        }
    }

    static final class Departure extends Event {
        final PostOffice po;

        Departure(double t, PostOffice po) {
            super(t);
            this.po = po;
        }

        @Override
        protected void execute(Simulation s) {
            po.served++;
            po.lastDeparture = s.now();
            if (po.waiting.isEmpty()) {
                po.clerkBusy = false;
            } else {
                po.waiting.poll();
                s.schedule(new Departure(s.now() + 3, po));
            }
        }
    }

    @Test
    public void fourCustomersArrivingTogetherAreServedOneAfterAnother() {
        Simulation sim = new Simulation();
        PostOffice po = new PostOffice();
        for (int i = 0; i < 4; i++) {
            sim.schedule(new Arrival(0, po, i));
        }
        sim.run();
        assertEquals(4, po.served);
        assertEquals(12.0, po.lastDeparture, 0); // 4 customers x 3 minutes
    }
}
