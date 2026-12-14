package measles.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.Test;

import des.kernel.Simulation;
import measles.data.AgeBand;
import measles.model.intervention.CaseIsolation;
import measles.model.intervention.CatchUpVaccination;
import measles.testutil.ModelKit;

public class InterventionTest {

    /** Counts direct infections made on each day by the seed. */
    private static int[] infectionsByDay(boolean isolation, long seed) {
        Simulation sim = new Simulation();
        Population pop = ModelKit.population(AgeBand.AGE_5_15, 5000);
        OutbreakModel m = ModelKit.model(sim, pop, ModelKit.uniform(3), 0.5,
                isolation ? List.of(new CaseIsolation()) : List.of(), seed);
        int[] byDay = new int[20];
        m.addObserver(new OutbreakObserver() {
            @Override
            public void onExposed(Person p, Person infector, int day) {
                if (infector != null && infector.getId() == 0) {
                    byDay[day]++;
                }
            }
        });
        m.seed(pop.get(0), 0);
        sim.runUntil(18);
        return byDay;
    }

    @Test
    public void isolatedCaseMakesNoContactsOnceTheRashAppears() {
        for (long seed = 1; seed <= 20; seed++) {
            int[] d = infectionsByDay(true, seed);
            for (int day = 14; day < 20; day++) {
                assertEquals("day " + day, 0, d[day]);
            }
            int before = d[10] + d[11] + d[12] + d[13];
            assertTrue(before > 0);
        }
    }

    @Test
    public void withoutIsolationRashCasesStillTransmit() {
        int after = 0;
        for (long seed = 1; seed <= 20; seed++) {
            int[] d = infectionsByDay(false, seed);
            after += d[14] + d[15] + d[16] + d[17];
        }
        assertTrue(after > 0);
    }

    @Test
    public void isolationRulePerState() {
        CaseIsolation iso = new CaseIsolation();
        Person p = new Person(0, AgeBand.AGE_2_4);
        p.expose(0, null);
        p.moveTo(DiseaseState.INFECTIOUS_PRERASH);
        assertTrue(iso.permitsContact(p));
        p.moveTo(DiseaseState.INFECTIOUS_RASH);
        assertFalse(iso.permitsContact(p));
    }

    @Test
    public void catchUpSkipsBabiesAndTwoDoseAndNatural() {
        Population pop = ModelKit.everyBand(2000);
        for (Person p : pop.people()) {
            p.setSource(p.getBand() == AgeBand.AGE_65_PLUS ? ImmunitySource.NATURAL
                    : p.getBand() == AgeBand.AGE_25_29 ? ImmunitySource.TWO_DOSE : ImmunitySource.NONE);
        }
        CatchUpVaccination c = new CatchUpVaccination(1.0);
        c.beforeSeeding(pop, new ImmunityAssigner(EffectivenessSet.A, false), new Random(3));
        for (Person p : pop.people()) {
            switch (p.getBand()) {
                case AGE_0_1 -> assertEquals(ImmunitySource.NONE, p.getSource());
                case AGE_25_29 -> assertEquals(ImmunitySource.TWO_DOSE, p.getSource());
                case AGE_65_PLUS -> assertEquals(ImmunitySource.NATURAL, p.getSource());
                default -> assertEquals(ImmunitySource.ONE_DOSE, p.getSource());
            }
        }
    }

    @Test
    public void catchUpReachesTheChosenShareOfEligiblePeople() {
        Population pop = ModelKit.population(AgeBand.AGE_5_15, 20000);
        CatchUpVaccination c = new CatchUpVaccination(0.3);
        c.beforeSeeding(pop, new ImmunityAssigner(EffectivenessSet.A, false), new Random(4));
        assertEquals(0.3, c.getDosesGiven() / 20000.0, 0.015);
        assertEquals(0.947, (double) c.getNewlyProtected() / c.getDosesGiven(), 0.02);
    }

    @Test
    public void catchUpNeverMakesAnImmunePersonSusceptible() {
        Population pop = ModelKit.population(AgeBand.AGE_5_15, 5000);
        for (Person p : pop.people()) {
            p.setSource(ImmunitySource.ONE_DOSE);
            p.setInitiallyImmune(true);
        }
        new CatchUpVaccination(1.0).beforeSeeding(pop, new ImmunityAssigner(EffectivenessSet.B, false), new Random(5));
        assertEquals(0, pop.countSusceptible());
    }

    @Test(expected = IllegalArgumentException.class)
    public void coverageAboveOneRejected() {
        new CatchUpVaccination(1.2);
    }
}
