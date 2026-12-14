package measles.study;

import java.util.List;

/** The configuration, every run, and the summary of one study. Immutable. */
public final class StudyResult {

    private final RunConfig config;
    private final List<RunResult> runs;
    private final StudySummary summary;
    private final long elapsedMillis;

    public StudyResult(RunConfig config, List<RunResult> runs, long elapsedMillis) {
        this.config = config;
        this.runs = List.copyOf(runs);
        this.summary = new StudySummary(config.getBoard(), this.runs, RunConfig.OUTBREAK_THRESHOLD);
        this.elapsedMillis = elapsedMillis;
    }

    public RunConfig getConfig() { return config; }
    public List<RunResult> getRuns() { return runs; }
    public StudySummary getSummary() { return summary; }
    public long getElapsedMillis() { return elapsedMillis; }

    /** @return the run with the most cases (used to draw an example epidemic curve) */
    public RunResult largestRun() {
        RunResult best = runs.get(0);
        for (RunResult r : runs) {
            if (r.getTotalCases() > best.getTotalCases()) {
                best = r;
            }
        }
        return best;
    }

    /** Mean new cases per day across all runs. */
    public double[] meanCurve(boolean detected) {
        int len = 0;
        for (RunResult r : runs) {
            len = Math.max(len, r.getNewCasesPerDay().length);
        }
        double[] mean = new double[len];
        for (RunResult r : runs) {
            int[] c = detected ? r.getDetectedPerDay() : r.getNewCasesPerDay();
            for (int d = 0; d < c.length; d++) {
                mean[d] += c[d];
            }
        }
        for (int d = 0; d < len; d++) {
            mean[d] /= runs.size();
        }
        return mean;
    }
}
