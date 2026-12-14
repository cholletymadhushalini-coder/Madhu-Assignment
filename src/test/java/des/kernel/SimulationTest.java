package des.kernel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

public class SimulationTest {

    private static Event at(double t, Runnable action) {
        return new Event(t) {
            @Override
            protected void execute(Simulation s) {
                action.run();
            }
        };
    }

    @Test
    public void clockMovesToEachEventTime() {
        Simulation sim = new Simulation();
        List<Double> seen = new ArrayList<>();
        sim.schedule(at(2, () -> seen.add(sim.now())));
        sim.schedule(at(7, () -> seen.add(sim.now())));
        assertEquals(StopReason.QUEUE_EMPTY, sim.run());
        assertEquals(List.of(2.0, 7.0), seen);
        assertEquals(7.0, sim.now(), 0);
        assertEquals(2, sim.getEventsExecuted());
    }

    @Test
    public void eventsMayScheduleFurtherEvents() {
        Simulation sim = new Simulation();
        int[] count = {0};
        sim.schedule(new Event(0) {
            @Override
            protected void execute(Simulation s) {
                count[0]++;
                if (count[0] < 5) {
                    s.schedule(new Event(s.now() + 1) {
                        @Override
                        protected void execute(Simulation s2) {
                            count[0]++;
                        }
                    });
                }
            }
        });
        sim.run();
        assertEquals(2, count[0]);
    }

    @Test(expected = SchedulingException.class)
    public void cannotScheduleInThePast() {
        Simulation sim = new Simulation();
        sim.schedule(at(5, () -> sim.schedule(at(4, () -> { }))));
        sim.run();
    }

    @Test
    public void runUntilLeavesLaterEventsQueued() {
        Simulation sim = new Simulation();
        List<Double> seen = new ArrayList<>();
        for (double t : new double[] {1, 365, 366, 400}) {
            sim.schedule(at(t, () -> seen.add(sim.now())));
        }
        assertEquals(StopReason.TIME_LIMIT, sim.runUntil(365));
        assertEquals(List.of(1.0, 365.0), seen);
        assertTrue(sim.hasPendingEvents());
        assertEquals(2, sim.pendingEvents());
    }

    @Test
    public void stopEndsTheLoopAfterTheCurrentEvent() {
        Simulation sim = new Simulation();
        List<Double> seen = new ArrayList<>();
        sim.schedule(at(1, () -> {
            seen.add(1.0);
            sim.stop();
        }));
        sim.schedule(at(2, () -> seen.add(2.0)));
        assertEquals(StopReason.STOPPED, sim.run());
        assertEquals(List.of(1.0), seen);
    }

    @Test
    public void emptySimulationEndsImmediately() {
        Simulation sim = new Simulation();
        assertEquals(StopReason.QUEUE_EMPTY, sim.run());
        assertFalse(sim.hasPendingEvents());
        assertEquals(0.0, sim.now(), 0);
    }

    @Test(expected = SchedulingException.class)
    public void clockNeverGoesBackwards() {
        Clock c = new Clock(10);
        c.advanceTo(9);
    }
}
