package measles.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.Test;

import des.kernel.Simulation;
import measles.data.AgeBand;
import measles.testutil.ModelKit;

public class ContactSelectionTest {

    @Test
    public void contactsOnlyReachTheBandsInTheMatrix() {
        Simulation sim = new Simulation();
        Population pop = ModelKit.everyBand(500);
        Person seed = pop.band(AgeBand.AGE_5_15).get(0);
        OutbreakModel m = ModelKit.model(sim, pop, ModelKit.single(AgeBand.AGE_5_15, AgeBand.AGE_65_PLUS, 4.0), 1.0,
                List.of(), 9);
        m.seed(seed, 0);
        sim.runUntil(18);
        int infected = 0;
        for (Person p : pop.people()) {
            if (p.getInfectedBy() == seed.getId()) {
                assertEquals(AgeBand.AGE_65_PLUS, p.getBand());
                infected++;
            }
        }
        assertTrue(infected > 0);
    }

    @Test
    public void contactsPerDayAveragePoissonMeanTimesInfectiousDays() {
        // p = 1 and a huge band: almost every contact is a new infection,
        // so direct infections ~ rate x 8 days.
        double rate = 2.5;
        double total = 0;
        int runs = 300;
        for (int s = 0; s < runs; s++) {
            Simulation sim = new Simulation();
            Population pop = ModelKit.population(AgeBand.AGE_30_44, 200000);
            OutbreakModel m = ModelKit.model(sim, pop, ModelKit.single(AgeBand.AGE_30_44, AgeBand.AGE_30_44, rate),
                    1.0, List.of(), s);
            m.seed(pop.get(0), 0);
            sim.runUntil(18);
            for (Person p : pop.people()) {
                if (p.getInfectedBy() == 0) {
                    total++;
                }
            }
        }
        assertEquals(rate * 8, total / runs, 0.6);
    }

    @Test
    public void pickingSelfOrImmuneIsNotRedrawn() {
        // a band of one: every pick is the seed itself, so nobody is ever infected
        Simulation sim = new Simulation();
        Population pop = ModelKit.population(AgeBand.AGE_2_4, 1);
        OutbreakModel m = ModelKit.model(sim, pop, ModelKit.uniform(5), 1.0, List.of(), 1);
        m.seed(pop.get(0), 0);
        sim.run();
        assertEquals(DiseaseState.RECOVERED, pop.get(0).getState());
        assertEquals(18.0, sim.now(), 0);
    }

    @Test
    public void transmissionProbabilityIsRespected() {
        int infections = 0;
        int runs = 200;
        for (int s = 0; s < runs; s++) {
            Simulation sim = new Simulation();
            Population pop = ModelKit.population(AgeBand.AGE_30_44, 100000);
            OutbreakModel m = ModelKit.model(sim, pop, ModelKit.single(AgeBand.AGE_30_44, AgeBand.AGE_30_44, 5.0),
                    0.2, List.of(), 1000 + s);
            m.seed(pop.get(0), 0);
            sim.runUntil(18);
            for (Person p : pop.people()) {
                if (p.getInfectedBy() == 0) {
                    infections++;
                }
            }
        }
        assertEquals(5.0 * 8 * 0.2, (double) infections / runs, 0.4);
    }

    @Test
    public void poissonSamplerHasTheRightMeanAndVariance() {
        Random r = new Random(42);
        int n = 200000;
        double mean = 3.7;
        double sum = 0;
        double sq = 0;
        for (int i = 0; i < n; i++) {
            int k = RandomDraws.poisson(mean, r);
            sum += k;
            sq += (double) k * k;
        }
        double m = sum / n;
        double v = sq / n - m * m;
        assertEquals(mean, m, 0.02);
        assertEquals(mean, v, 0.05);
        assertEquals(0, RandomDraws.poisson(0, r));
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativePoissonMeanRejected() {
        RandomDraws.poisson(-1, new Random(1));
    }
}
