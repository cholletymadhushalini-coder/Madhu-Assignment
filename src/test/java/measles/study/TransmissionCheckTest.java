package measles.study;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import measles.data.DataPack;
import measles.testutil.Fixtures;

public class TransmissionCheckTest {

    @Test
    public void countsOnlyDirectInfectionsOfTheSeed() throws Exception {
        DataPack data = Fixtures.realData();
        RunConfig cfg = RunConfig.builder().board("Powys Teaching UHB").fullySusceptible(true).threads(1).build();
        OutbreakRun run = new OutbreakRun(data, cfg);
        RunResult seedOnly = run.execute(10, OutbreakRun.Mode.SEED_ONLY, null);
        // in SEED_ONLY mode every case except the seed was infected by the seed
        assertEquals(seedOnly.getTotalCases() - 1, seedOnly.getDirectInfectionsBySeed());
        // a full run counts the same direct infections, but many more cases downstream
        RunResult full = run.execute(10, OutbreakRun.Mode.FULL, null);
        assertEquals(seedOnly.getDirectInfectionsBySeed(), full.getDirectInfectionsBySeed());
        assertTrue(full.getTotalCases() > 10 * full.getDirectInfectionsBySeed());
    }

    @Test
    public void realisedRAtDefaultPIsWithinTolerance() throws Exception {
        DataPack data = Fixtures.realData();
        RunConfig cfg = RunConfig.builder().board("Cardiff and Vale UHB").runs(150).build();
        TransmissionCheck.Result r = new TransmissionCheck(data).run(cfg);
        assertTrue("R = " + r.getMeanR(), r.withinTolerance());
    }

    @Test(expected = InvalidConfigurationException.class)
    public void calibrationRangeChecked() throws Exception {
        new Calibration(Fixtures.realData()).sweep(RunConfig.builder().board("Powys Teaching UHB").build(),
                0.2, 0.1, 0.01, StudyListener.NONE);
    }
}
