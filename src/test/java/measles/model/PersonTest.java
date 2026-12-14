package measles.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import measles.data.AgeBand;

public class PersonTest {

    @Test
    public void exposureRecordsDayAndInfector() {
        Person a = new Person(1, AgeBand.AGE_30_44);
        Person b = new Person(2, AgeBand.AGE_5_15);
        b.expose(12, a);
        assertEquals(DiseaseState.EXPOSED, b.getState());
        assertEquals(12, b.getExposureDay());
        assertEquals(1, b.getInfectedBy());
    }

    @Test
    public void seedHasNoInfector() {
        Person s = new Person(0, AgeBand.AGE_30_44);
        s.expose(0, null);
        assertEquals(Person.NO_INFECTOR, s.getInfectedBy());
    }

    @Test(expected = IllegalStateException.class)
    public void detectionCannotPrecedeRash() {
        Person p = new Person(0, AgeBand.AGE_2_4);
        p.expose(0, null);
        p.moveTo(DiseaseState.INFECTIOUS_PRERASH);
        p.markDetected();
    }

    @Test
    public void detectionAllowedDuringRash() {
        Person p = new Person(0, AgeBand.AGE_2_4);
        p.expose(0, null);
        p.moveTo(DiseaseState.INFECTIOUS_PRERASH);
        p.moveTo(DiseaseState.INFECTIOUS_RASH);
        p.markDetected();
        assertTrue(p.isDetected());
    }

    @Test(expected = IllegalStateException.class)
    public void immunityCannotBeChangedOnceExposed() {
        Person p = new Person(0, AgeBand.AGE_2_4);
        p.expose(0, null);
        p.setInitiallyImmune(true);
    }

    @Test(expected = IllegalArgumentException.class)
    public void bandIsRequired() {
        new Person(0, null);
    }
}
