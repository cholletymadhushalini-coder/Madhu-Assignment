package measles.study;

import java.util.ArrayList;
import java.util.List;

import measles.model.DiseaseParameters;
import measles.model.EffectivenessSet;
import measles.model.intervention.CaseIsolation;
import measles.model.intervention.CatchUpVaccination;
import measles.model.intervention.Intervention;

/**
 * Every setting of a study. Immutable; built and validated by {@link Builder}
 * (Builder pattern), and copied with one change by the {@code with...} methods.
 */
public final class RunConfig {

    public static final int DEFAULT_RUNS = 100;
    public static final long DEFAULT_SEED = 2026L;
    public static final double DEFAULT_P = 0.15;
    public static final int MAX_DAYS = 365;
    public static final double OUTBREAK_THRESHOLD = 0.05;

    private final String board;
    private final int runs;
    private final long baseSeed;
    private final double transmissionProbability;
    private final EffectivenessSet effectivenessSet;
    private final boolean caseIsolation;
    private final boolean catchUp;
    private final double catchUpCoverage;
    private final boolean fullySusceptible;
    private final int maxDays;
    private final int threads;

    private RunConfig(Builder b) {
        this.board = b.board;
        this.runs = b.runs;
        this.baseSeed = b.baseSeed;
        this.transmissionProbability = b.transmissionProbability;
        this.effectivenessSet = b.effectivenessSet;
        this.caseIsolation = b.caseIsolation;
        this.catchUp = b.catchUp;
        this.catchUpCoverage = b.catchUpCoverage;
        this.fullySusceptible = b.fullySusceptible;
        this.maxDays = b.maxDays;
        this.threads = b.threads;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** @return a builder holding this configuration's values, for small changes */
    public Builder toBuilder() {
        Builder b = new Builder();
        b.board = board;
        b.runs = runs;
        b.baseSeed = baseSeed;
        b.transmissionProbability = transmissionProbability;
        b.effectivenessSet = effectivenessSet;
        b.caseIsolation = caseIsolation;
        b.catchUp = catchUp;
        b.catchUpCoverage = catchUpCoverage;
        b.fullySusceptible = fullySusceptible;
        b.maxDays = maxDays;
        b.threads = threads;
        return b;
    }

    /** Copy with a different board; the board was already validated by the data pack. */
    public RunConfig withBoard(String newBoard) {
        try {
            return toBuilder().board(newBoard).build();
        } catch (InvalidConfigurationException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    /** Copy with a different transmission probability. */
    public RunConfig withTransmissionProbability(double p) throws InvalidConfigurationException {
        return toBuilder().transmissionProbability(p).build();
    }

    /** Fresh intervention objects for one run (they hold per-run counters). */
    public List<Intervention> createInterventions() {
        List<Intervention> list = new ArrayList<>();
        if (catchUp) {
            list.add(new CatchUpVaccination(catchUpCoverage));
        }
        if (caseIsolation) {
            list.add(new CaseIsolation());
        }
        return list;
    }

    public DiseaseParameters diseaseParameters() {
        return DiseaseParameters.standard(transmissionProbability);
    }

    public String getBoard() { return board; }
    public int getRuns() { return runs; }
    public long getBaseSeed() { return baseSeed; }
    public double getTransmissionProbability() { return transmissionProbability; }
    public EffectivenessSet getEffectivenessSet() { return effectivenessSet; }
    public boolean isCaseIsolation() { return caseIsolation; }
    public boolean isCatchUp() { return catchUp; }
    public double getCatchUpCoverage() { return catchUpCoverage; }
    public boolean isFullySusceptible() { return fullySusceptible; }
    public int getMaxDays() { return maxDays; }
    public int getThreads() { return threads; }

    /** @return the seed of run {@code index} (base seed plus run number) */
    public long seedFor(int index) {
        return baseSeed + index;
    }

    @Override
    public String toString() {
        return String.format("board=%s, runs=%d, seed=%d, p=%.3f, set=%s, isolation=%s, catch-up=%s%s, fully-susceptible=%s",
                board, runs, baseSeed, transmissionProbability, effectivenessSet.displayName(),
                onOff(caseIsolation), onOff(catchUp), catchUp ? String.format(" (c=%.2f)", catchUpCoverage) : "",
                onOff(fullySusceptible));
    }

    private static String onOff(boolean b) {
        return b ? "on" : "off";
    }

    /** Collects settings and checks them all in {@link #build()}. */
    public static final class Builder {
        private String board;
        private int runs = DEFAULT_RUNS;
        private long baseSeed = DEFAULT_SEED;
        private double transmissionProbability = DEFAULT_P;
        private EffectivenessSet effectivenessSet = EffectivenessSet.A;
        private boolean caseIsolation;
        private boolean catchUp;
        private double catchUpCoverage = 0.5;
        private boolean fullySusceptible;
        private int maxDays = MAX_DAYS;
        private int threads = Math.max(1, Runtime.getRuntime().availableProcessors());

        public Builder board(String v) { board = v; return this; }
        public Builder runs(int v) { runs = v; return this; }
        public Builder baseSeed(long v) { baseSeed = v; return this; }
        public Builder transmissionProbability(double v) { transmissionProbability = v; return this; }
        public Builder effectivenessSet(EffectivenessSet v) { effectivenessSet = v; return this; }
        public Builder caseIsolation(boolean v) { caseIsolation = v; return this; }
        public Builder catchUp(boolean v) { catchUp = v; return this; }
        public Builder catchUpCoverage(double v) { catchUpCoverage = v; return this; }
        public Builder fullySusceptible(boolean v) { fullySusceptible = v; return this; }
        public Builder maxDays(int v) { maxDays = v; return this; }
        public Builder threads(int v) { threads = v; return this; }

        public RunConfig build() throws InvalidConfigurationException {
            if (board == null || board.isBlank()) {
                throw new InvalidConfigurationException("A health board must be chosen");
            }
            if (runs < 1 || runs > 100_000) {
                throw new InvalidConfigurationException("Number of runs must be between 1 and 100000, was " + runs);
            }
            if (Double.isNaN(transmissionProbability) || transmissionProbability <= 0 || transmissionProbability > 1) {
                throw new InvalidConfigurationException(
                        "Transmission probability p must be in (0, 1], was " + transmissionProbability);
            }
            if (effectivenessSet == null) {
                throw new InvalidConfigurationException("Effectiveness set must be A or B");
            }
            if (Double.isNaN(catchUpCoverage) || catchUpCoverage < 0 || catchUpCoverage > 1) {
                throw new InvalidConfigurationException(
                        "Catch-up coverage c must be between 0 and 1, was " + catchUpCoverage);
            }
            if (maxDays < 1 || maxDays > 3650) {
                throw new InvalidConfigurationException("Maximum days must be between 1 and 3650, was " + maxDays);
            }
            if (threads < 1 || threads > 64) {
                throw new InvalidConfigurationException("Threads must be between 1 and 64, was " + threads);
            }
            return new RunConfig(this);
        }
    }
}
