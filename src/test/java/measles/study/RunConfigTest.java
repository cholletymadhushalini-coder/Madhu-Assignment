package measles.study;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import measles.model.EffectivenessSet;
import measles.model.intervention.CaseIsolation;
import measles.model.intervention.CatchUpVaccination;

public class RunConfigTest {

    private RunConfig.Builder ok() {
        return RunConfig.builder().board("Powys Teaching UHB");
    }

    @Test
    public void defaultsMatchTheBrief() throws Exception {
        RunConfig c = ok().build();
        assertEquals(100, c.getRuns());
        assertEquals(0.15, c.getTransmissionProbability(), 0);
        assertEquals(EffectivenessSet.A, c.getEffectivenessSet());
        assertEquals(365, c.getMaxDays());
        assertEquals(2026 + 7, c.seedFor(7));
        assertTrue(c.createInterventions().isEmpty());
    }

    @Test
    public void interventionsAreCreatedFreshWhenSwitchedOn() throws Exception {
        RunConfig c = ok().caseIsolation(true).catchUp(true).catchUpCoverage(0.4).build();
        assertEquals(2, c.createInterventions().size());
        assertTrue(c.createInterventions().get(0) instanceof CatchUpVaccination);
        assertTrue(c.createInterventions().get(1) instanceof CaseIsolation);
    }

    @Test(expected = InvalidConfigurationException.class)
    public void boardRequired() throws Exception {
        RunConfig.builder().build();
    }

    @Test(expected = InvalidConfigurationException.class)
    public void zeroRunsRejected() throws Exception {
        ok().runs(0).build();
    }

    @Test(expected = InvalidConfigurationException.class)
    public void probabilityAboveOneRejected() throws Exception {
        ok().transmissionProbability(1.5).build();
    }

    @Test(expected = InvalidConfigurationException.class)
    public void probabilityZeroRejected() throws Exception {
        ok().transmissionProbability(0).build();
    }

    @Test(expected = InvalidConfigurationException.class)
    public void negativeCoverageRejected() throws Exception {
        ok().catchUpCoverage(-0.1).build();
    }

    @Test(expected = InvalidConfigurationException.class)
    public void missingEffectivenessSetRejected() throws Exception {
        ok().effectivenessSet(null).build();
    }

    @Test
    public void withBoardLeavesOriginalUnchanged() throws Exception {
        RunConfig a = ok().build();
        RunConfig b = a.withBoard("Hywel Dda UHB");
        assertEquals("Powys Teaching UHB", a.getBoard());
        assertEquals("Hywel Dda UHB", b.getBoard());
    }
}
