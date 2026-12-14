package measles.study;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import measles.data.AgeBand;
import measles.data.DataPack;

/**
 * Check 1: in fully susceptible mode, the mean number of people the seed
 * infects DIRECTLY (infectedBy == seed) is the realised reproduction number.
 * Each run stops when the seed recovers; later generations cannot change the count.
 */
public final class TransmissionCheck {

    public static final double TARGET_R = 15.0;
    public static final double LOWER = 12.0;
    public static final double UPPER = 18.0;

    private final Study study;

    public TransmissionCheck(DataPack data) {
        this.study = new Study(data);
    }

    public Result run(RunConfig base) throws InterruptedException, InvalidConfigurationException {
        return run(base, StudyListener.NONE);
    }

    public Result run(RunConfig base, StudyListener listener)
            throws InterruptedException, InvalidConfigurationException {
        RunConfig cfg = base.toBuilder().fullySusceptible(true).caseIsolation(false).catchUp(false).build();
        StudyResult sr = study.run(cfg, OutbreakRun.Mode.SEED_ONLY, listener);
        return new Result(cfg, sr.getRuns());
    }

    /** Outcome of one check at one value of p. Immutable. */
    public static final class Result {
        private final RunConfig config;
        private final double mean;
        private final double sd;
        private final double median;
        private final double min;
        private final double max;
        private final int n;
        private final EnumMap<AgeBand, double[]> byBand = new EnumMap<>(AgeBand.class);

        Result(RunConfig config, List<RunResult> runs) {
            this.config = config;
            this.n = runs.size();
            double[] direct = new double[n];
            EnumMap<AgeBand, double[]> acc = new EnumMap<>(AgeBand.class); // {sum, count}
            for (int i = 0; i < n; i++) {
                RunResult r = runs.get(i);
                direct[i] = r.getDirectInfectionsBySeed();
                double[] a = acc.computeIfAbsent(r.getSeedBand(), b -> new double[2]);
                a[0] += direct[i];
                a[1]++;
            }
            mean = Statistics.mean(direct);
            sd = Statistics.sampleSd(direct);
            median = Statistics.median(direct);
            min = Statistics.min(direct);
            max = Statistics.max(direct);
            for (Map.Entry<AgeBand, double[]> e : acc.entrySet()) {
                byBand.put(e.getKey(), new double[] {e.getValue()[0] / e.getValue()[1], e.getValue()[1]});
            }
        }

        public double getP() { return config.getTransmissionProbability(); }
        public String getBoard() { return config.getBoard(); }
        public double getMeanR() { return mean; }
        public double getSd() { return sd; }
        public double getMedian() { return median; }
        public double getMin() { return min; }
        public double getMax() { return max; }
        public int getRuns() { return n; }
        public double ciHalfWidth() { return Statistics.Z95 * sd / Math.sqrt(n); }
        public boolean withinTolerance() { return mean >= LOWER && mean <= UPPER; }
        /** @return {mean R, number of runs} for seeds drawn from each band */
        public Map<AgeBand, double[]> byseedBand() { return new EnumMap<>(byBand); }
    }
}
