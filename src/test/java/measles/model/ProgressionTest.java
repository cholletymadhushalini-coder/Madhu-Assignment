package measles.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import des.kernel.Simulation;
import measles.data.AgeBand;
import measles.testutil.ModelKit;

/** The four transitions happen exactly 10, 4 and 4 days apart, in order, with nothing skipped. */
public class ProgressionTest {

    /** Records every state change with its day. */
    static final class Log implements OutbreakObserver {
        final List<String> entries = new ArrayList<>();
        final List<Integer> detectedDays = new ArrayList<>();

        @Override
        public void onExposed(Person p, Person infector, int day) {
            entries.add(day + ":" + DiseaseState.EXPOSED);
        }

        @Override
        public void onStateChanged(Person p, DiseaseState s, int day) {
            entries.add(day + ":" + s);
        }

        @Override
        public void onDetected(Person p, int day) {
            assertEquals(DiseaseState.INFECTIOUS_RASH, p.getState());
            detectedDays.add(day);
        }
    }

    @Test
    public void seedGoesThroughEveryStateOnSchedule() {
        Simulation sim = new Simulation();
        Population pop = ModelKit.population(AgeBand.AGE_5_15, 1);
        OutbreakModel m = ModelKit.model(sim, pop, ModelKit.uniform(0), 0.15, List.of(), 1);
        Log log = new Log();
        m.addObserver(log);
        m.seed(pop.get(0), 0);
        sim.run();
        assertEquals(List.of("0:EXPOSED", "10:INFECTIOUS_PRERASH", "14:INFECTIOUS_RASH", "18:RECOVERED"), log.entries);
        assertEquals(DiseaseState.RECOVERED, pop.get(0).getState());
        assertFalse(sim.hasPendingEvents());
    }

    @Test
    public void stateAtEachDayBoundary() {
        Simulation sim = new Simulation();
        Population pop = ModelKit.population(AgeBand.AGE_5_15, 1);
        OutbreakModel m = ModelKit.model(sim, pop, ModelKit.uniform(0), 0.15, List.of(), 1);
        Person p = pop.get(0);
        m.seed(p, 0);
        sim.runUntil(9);
        assertEquals(DiseaseState.EXPOSED, p.getState());
        sim.runUntil(13);
        assertEquals(DiseaseState.INFECTIOUS_PRERASH, p.getState());
        sim.runUntil(17);
        assertEquals(DiseaseState.INFECTIOUS_RASH, p.getState());
        sim.runUntil(18);
        assertEquals(DiseaseState.RECOVERED, p.getState());
    }

    @Test
    public void detectionOnlyOnRashDayAndAboutSixtyPercent() {
        int detected = 0;
        int trials = 4000;
        for (int seed = 0; seed < trials; seed++) {
            Simulation sim = new Simulation();
            Population pop = ModelKit.population(AgeBand.AGE_2_4, 1);
            OutbreakModel m = ModelKit.model(sim, pop, ModelKit.uniform(0), 0.15, List.of(), seed);
            Log log = new Log();
            m.addObserver(log);
            m.seed(pop.get(0), 0);
            sim.run();
            for (int d : log.detectedDays) {
                assertEquals(14, d);
            }
            detected += log.detectedDays.size();
        }
        double rate = (double) detected / trials;
        assertTrue("detection rate " + rate, Math.abs(rate - 0.60) < 0.03);
    }

    @Test
    public void infectedPersonsFollowTheSameTimeline() {
        Simulation sim = new Simulation();
        Population pop = ModelKit.population(AgeBand.AGE_5_15, 2);
        OutbreakModel m = ModelKit.model(sim, pop, ModelKit.uniform(5), 1.0, List.of(), 3);
        m.seed(pop.get(0), 0);
        sim.run();
        Person second = pop.get(1);
        assertEquals(DiseaseState.RECOVERED, second.getState());
        assertEquals(0, second.getInfectedBy());
        assertTrue(second.getExposureDay() >= 10 && second.getExposureDay() <= 17);
    }
}
