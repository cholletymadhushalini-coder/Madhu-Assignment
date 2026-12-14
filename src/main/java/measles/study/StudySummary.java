package measles.study;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import measles.data.AgeBand;

/** Statistics across the N runs of one study. Immutable. */
public final class StudySummary {

    private final String board;
    private final int runs;
    private final double meanCases;
    private final double medianCases;
    private final double sdCases;
    private final double minCases;
    private final double maxCases;
    private final double medianPeakDay;
    private final double meanPeakDaily;
    private final double meanDuration;
    private final double meanAttackRate;
    private final double meanSusceptible;
    private final int outbreaks;
    private final int capped;
    private final double[] outbreakCi;
    private final EnumMap<AgeBand, Long> casesByBand;
    private final double meanOutbreakCases;
    private final double detectedFraction;

    public StudySummary(String board, List<RunResult> results, double threshold) {
        if (results == null || results.isEmpty()) {
            throw new IllegalArgumentException("A summary needs at least one run");
        }
        this.board = board;
        this.runs = results.size();
        double[] cases = new double[runs];
        double[] peakDay = new double[runs];
        double[] peak = new double[runs];
        double[] duration = new double[runs];
        double[] attack = new double[runs];
        double[] susceptible = new double[runs];
        int ob = 0;
        int cap = 0;
        long detected = 0;
        long all = 0;
        double outbreakCaseSum = 0;
        casesByBand = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            casesByBand.put(b, 0L);
        }
        for (int i = 0; i < runs; i++) {
            RunResult r = results.get(i);
            cases[i] = r.getTotalCases();
            peakDay[i] = r.getPeakDay();
            peak[i] = r.getPeakDailyCases();
            duration[i] = r.getDuration();
            attack[i] = r.attackRate();
            susceptible[i] = r.getSusceptibleAtStart();
            if (r.isOutbreak(threshold)) {
                ob++;
                outbreakCaseSum += r.getTotalCases();
            }
            if (r.isHitCap()) {
                cap++;
            }
            detected += r.totalDetected();
            all += r.getTotalCases();
            for (Map.Entry<AgeBand, Integer> e : r.getCasesByBand().entrySet()) {
                casesByBand.merge(e.getKey(), (long) e.getValue(), Long::sum);
            }
        }
        meanCases = Statistics.mean(cases);
        medianCases = Statistics.median(cases);
        sdCases = Statistics.sampleSd(cases);
        minCases = Statistics.min(cases);
        maxCases = Statistics.max(cases);
        medianPeakDay = Statistics.median(peakDay);
        meanPeakDaily = Statistics.mean(peak);
        meanDuration = Statistics.mean(duration);
        meanAttackRate = Statistics.mean(attack);
        meanSusceptible = Statistics.mean(susceptible);
        outbreaks = ob;
        capped = cap;
        outbreakCi = Statistics.wilson95(ob, runs);
        meanOutbreakCases = ob == 0 ? 0.0 : outbreakCaseSum / ob;
        detectedFraction = all == 0 ? 0.0 : (double) detected / all;
    }

    public double outbreakProportion() { return Statistics.proportion(outbreaks, runs); }
    public double capProportion() { return Statistics.proportion(capped, runs); }

    public String getBoard() { return board; }
    public int getRuns() { return runs; }
    public double getMeanCases() { return meanCases; }
    public double getMedianCases() { return medianCases; }
    public double getSdCases() { return sdCases; }
    public double getMinCases() { return minCases; }
    public double getMaxCases() { return maxCases; }
    public double getMedianPeakDay() { return medianPeakDay; }
    public double getMeanPeakDaily() { return meanPeakDaily; }
    public double getMeanDuration() { return meanDuration; }
    public double getMeanAttackRate() { return meanAttackRate; }
    public double getMeanSusceptible() { return meanSusceptible; }
    public int getOutbreaks() { return outbreaks; }
    public int getCapped() { return capped; }
    public double getOutbreakCiLow() { return outbreakCi[0]; }
    public double getOutbreakCiHigh() { return outbreakCi[1]; }
    public Map<AgeBand, Long> getCasesByBand() { return new EnumMap<>(casesByBand); }
    public double getMeanOutbreakCases() { return meanOutbreakCases; }
    public double getDetectedFraction() { return detectedFraction; }
}
