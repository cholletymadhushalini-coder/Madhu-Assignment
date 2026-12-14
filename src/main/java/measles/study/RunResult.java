package measles.study;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import measles.data.AgeBand;

/** What one run produced. Immutable: arrays are copied in and out. */
public final class RunResult {

    private final long seed;
    private final String board;
    private final int susceptibleAtStart;
    private final int totalCases;
    private final int[] newCasesPerDay;
    private final int[] detectedPerDay;
    private final EnumMap<AgeBand, Integer> casesByBand;
    private final int directInfectionsBySeed;
    private final AgeBand seedBand;
    private final boolean hitCap;
    private final int peakDailyCases;
    private final int peakDay;
    private final int duration;
    private final int dosesGiven;

    public RunResult(long seed, String board, int susceptibleAtStart, int totalCases, int[] newCasesPerDay,
                     int[] detectedPerDay, Map<AgeBand, Integer> casesByBand, int directInfectionsBySeed,
                     AgeBand seedBand, boolean hitCap, int duration, int dosesGiven) {
        this.seed = seed;
        this.board = board;
        this.susceptibleAtStart = susceptibleAtStart;
        this.totalCases = totalCases;
        this.newCasesPerDay = newCasesPerDay.clone();
        this.detectedPerDay = detectedPerDay.clone();
        this.casesByBand = new EnumMap<>(AgeBand.class);
        this.casesByBand.putAll(casesByBand);
        this.directInfectionsBySeed = directInfectionsBySeed;
        this.seedBand = seedBand;
        this.hitCap = hitCap;
        this.duration = duration;
        this.dosesGiven = dosesGiven;
        int peak = 0;
        int day = 0;
        for (int d = 0; d < newCasesPerDay.length; d++) {
            if (newCasesPerDay[d] > peak) { // strictly greater: index of the FIRST maximum
                peak = newCasesPerDay[d];
                day = d;
            }
        }
        this.peakDailyCases = peak;
        this.peakDay = day;
    }

    /** Cases divided by the susceptible count at the start (floating point). */
    public double attackRate() {
        return susceptibleAtStart == 0 ? 0.0 : (double) totalCases / susceptibleAtStart;
    }

    /** A run is an outbreak when its attack rate is at least {@code threshold}. */
    public boolean isOutbreak(double threshold) {
        return attackRate() >= threshold;
    }

    public boolean isOutbreak() {
        return isOutbreak(RunConfig.OUTBREAK_THRESHOLD);
    }

    public int totalDetected() {
        return Arrays.stream(detectedPerDay).sum();
    }

    public long getSeed() { return seed; }
    public String getBoard() { return board; }
    public int getSusceptibleAtStart() { return susceptibleAtStart; }
    public int getTotalCases() { return totalCases; }
    public int[] getNewCasesPerDay() { return newCasesPerDay.clone(); }
    public int[] getDetectedPerDay() { return detectedPerDay.clone(); }
    public Map<AgeBand, Integer> getCasesByBand() { return Collections.unmodifiableMap(casesByBand); }
    public int getDirectInfectionsBySeed() { return directInfectionsBySeed; }
    public AgeBand getSeedBand() { return seedBand; }
    public boolean isHitCap() { return hitCap; }
    public int getPeakDailyCases() { return peakDailyCases; }
    public int getPeakDay() { return peakDay; }
    /** Day of the last new case (0 if only the seed). */
    public int getDuration() { return duration; }
    public int getDosesGiven() { return dosesGiven; }
}
