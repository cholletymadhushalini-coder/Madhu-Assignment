package measles.study;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.BeforeClass;
import org.junit.Test;

import measles.data.AgeBand;
import measles.data.DataPack;
import measles.testutil.Fixtures;

public class OutbreakRunTest {

    private static DataPack data;

    @BeforeClass
    public static void load() throws Exception {
        data = Fixtures.realData();
    }

    private static RunConfig.Builder powys() {
        return RunConfig.builder().board("Powys Teaching UHB").threads(1);
    }

    @Test
    public void sameSeedGivesIdenticalRun() throws Exception {
        OutbreakRun run = new OutbreakRun(data, powys().build());
        RunResult a = run.execute(2030);
        RunResult b = run.execute(2030);
        assertEquals(a.getTotalCases(), b.getTotalCases());
        assertArrayEquals(a.getNewCasesPerDay(), b.getNewCasesPerDay());
        assertArrayEquals(a.getDetectedPerDay(), b.getDetectedPerDay());
    }

    @Test
    public void differentSeedsGiveDifferentPopulations() throws Exception {
        OutbreakRun run = new OutbreakRun(data, powys().build());
        assertNotEquals(run.execute(1).getSusceptibleAtStart(), run.execute(2).getSusceptibleAtStart());
    }

    @Test
    public void seedIsCountedAsACaseOnDayZero() throws Exception {
        RunResult r = new OutbreakRun(data, powys().build()).execute(5);
        assertTrue(r.getTotalCases() >= 1);
        assertEquals(1, r.getNewCasesPerDay()[0]);
    }

    @Test
    public void casesByBandAddUpToTotal() throws Exception {
        RunResult r = new OutbreakRun(data, powys().transmissionProbability(0.3).build()).execute(8);
        int sum = r.getCasesByBand().values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(r.getTotalCases(), sum);
        int curve = 0;
        for (int c : r.getNewCasesPerDay()) {
            curve += c;
        }
        assertEquals(r.getTotalCases(), curve);
    }

    @Test
    public void shortCapIsReportedAsHit() throws Exception {
        RunConfig cfg = powys().maxDays(5).build();
        RunResult r = new OutbreakRun(data, cfg).execute(3);
        assertTrue(r.isHitCap()); // the seed is still exposed on day 5
    }

    @Test
    public void runEndsWhenNobodyIsExposedOrInfectious() throws Exception {
        RunConfig cfg = powys().transmissionProbability(0.001).build();
        RunResult r = new OutbreakRun(data, cfg).execute(4);
        assertFalse(r.isHitCap());
        assertEquals(1, r.getTotalCases()); // p is tiny: the seed infects nobody
        assertEquals(0, r.getDuration());
    }

    @Test
    public void outbreakDenominatorIsRecordedBeforeCatchUp() throws Exception {
        RunResult off = new OutbreakRun(data, powys().build()).execute(77);
        RunResult on = new OutbreakRun(data, powys().catchUp(true).catchUpCoverage(1.0).build()).execute(77);
        assertEquals(off.getSusceptibleAtStart(), on.getSusceptibleAtStart());
        assertTrue(on.getDosesGiven() > 0);
    }

    @Test
    public void fullySusceptibleModeMakesEveryoneSusceptible() throws Exception {
        RunResult r = new OutbreakRun(data, powys().fullySusceptible(true).build())
                .execute(1, OutbreakRun.Mode.SEED_ONLY, null);
        assertEquals(data.totalPopulation("Powys Teaching UHB"), r.getSusceptibleAtStart());
    }

    @Test
    public void attackRateAndPeakUseFirstMaximum() {
        int[] curve = new int[20];
        curve[0] = 1;
        curve[11] = 4;
        curve[15] = 4;
        RunResult r = new RunResult(1, "T", 3, 9, curve, new int[20], java.util.Map.of(AgeBand.AGE_2_4, 9), 4,
                AgeBand.AGE_2_4, false, 15, 0);
        assertEquals(3.0, r.attackRate(), 1e-12);
        assertEquals(4, r.getPeakDailyCases());
        assertEquals(11, r.getPeakDay());
        assertTrue(r.isOutbreak());
    }

    @Test
    public void studyResultsDoNotDependOnThreadCount() throws Exception {
        Study s = new Study(data);
        StudyResult one = s.run(powys().runs(6).threads(1).build());
        StudyResult two = s.run(powys().runs(6).threads(3).build());
        List<RunResult> a = one.getRuns();
        List<RunResult> b = two.getRuns();
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i).getTotalCases(), b.get(i).getTotalCases());
            assertEquals(a.get(i).getSeed(), b.get(i).getSeed());
        }
    }
}
