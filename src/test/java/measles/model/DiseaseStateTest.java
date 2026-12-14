package measles.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import measles.data.AgeBand;

public class DiseaseStateTest {

    @Test
    public void eachStateAllowsOnlyItsSuccessor() {
        for (DiseaseState from : DiseaseState.values()) {
            for (DiseaseState to : DiseaseState.values()) {
                assertEquals(from + "->" + to, to == from.next(), from.canMoveTo(to));
            }
        }
    }

    @Test
    public void fourTransitionsInOrder() {
        assertEquals(DiseaseState.EXPOSED, DiseaseState.SUSCEPTIBLE.next());
        assertEquals(DiseaseState.INFECTIOUS_PRERASH, DiseaseState.EXPOSED.next());
        assertEquals(DiseaseState.INFECTIOUS_RASH, DiseaseState.INFECTIOUS_PRERASH.next());
        assertEquals(DiseaseState.RECOVERED, DiseaseState.INFECTIOUS_RASH.next());
        assertTrue(DiseaseState.RECOVERED.isFinal());
    }

    @Test
    public void bothInfectiousStatesAreInfectious() {
        assertTrue(DiseaseState.INFECTIOUS_PRERASH.isInfectious());
        assertTrue(DiseaseState.INFECTIOUS_RASH.isInfectious());
        assertFalse(DiseaseState.EXPOSED.isInfectious());
    }

    @Test(expected = IllegalTransitionException.class)
    public void cannotSkipLatentPeriod() {
        Person p = new Person(0, AgeBand.AGE_5_15);
        p.moveTo(DiseaseState.EXPOSED);
        p.moveTo(DiseaseState.INFECTIOUS_RASH);
    }

    @Test(expected = IllegalTransitionException.class)
    public void cannotJumpStraightToRecovered() {
        Person p = new Person(0, AgeBand.AGE_5_15);
        p.moveTo(DiseaseState.EXPOSED);
        p.moveTo(DiseaseState.INFECTIOUS_PRERASH);
        p.moveTo(DiseaseState.RECOVERED);
    }

    @Test(expected = IllegalTransitionException.class)
    public void recoveredIsFinal() {
        Person p = new Person(0, AgeBand.AGE_5_15);
        p.setInitiallyImmune(true);
        p.moveTo(DiseaseState.EXPOSED);
    }
}
