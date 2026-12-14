package measles.ui.cli;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import measles.data.AgeBand;
import measles.data.DataPack;
import measles.study.RunConfig;
import measles.study.RunResult;
import measles.study.StudyListener;
import measles.study.StudyResult;
import measles.study.StudySummary;
import measles.study.TransmissionCheck;

/**
 * All console output lives here. The model and kernel never print; this view
 * formats the immutable results they return.
 */
public final class ConsoleView implements StudyListener {

    private static final String RULE = "-".repeat(96);
    private final PrintStream out;
    private final boolean quiet;

    public ConsoleView(PrintStream out, boolean quiet) {
        this.out = out;
        this.quiet = quiet;
    }

    public void banner() {
        out.println("==================================================================================");
        out.println("  MEASLES OUTBREAK SIMULATOR  |  CMP7001 PRAC1  |  discrete-event model of Wales");
        out.println("==================================================================================");
    }

    public void settings(RunConfig c) {
        out.printf(Locale.ROOT, "  Board          : %s%n", c.getBoard());
        out.printf(Locale.ROOT, "  Runs / seed    : %d runs, base seed %d (run i uses seed %d+i)%n",
                c.getRuns(), c.getBaseSeed(), c.getBaseSeed());
        out.printf(Locale.ROOT, "  p (transmit)   : %.4f%n", c.getTransmissionProbability());
        out.printf(Locale.ROOT, "  Effectiveness  : set %s%n", c.getEffectivenessSet().displayName());
        out.printf(Locale.ROOT, "  Interventions  : isolation %s, catch-up %s%s%n", onOff(c.isCaseIsolation()),
                onOff(c.isCatchUp()), c.isCatchUp() ? String.format(Locale.ROOT, " (c = %.2f)", c.getCatchUpCoverage()) : "");
        out.printf(Locale.ROOT, "  Fully suscept. : %s   |   day cap: %d   |   threads: %d%n",
                onOff(c.isFullySusceptible()), c.getMaxDays(), c.getThreads());
        out.println(RULE);
    }

    @Override
    public void runCompleted(int completed, int total, RunResult result) {
        if (quiet) {
            return;
        }
        if (completed == 1) {
            out.print("  progress ");
        }
        if (completed % Math.max(1, total / 50) == 0 || completed == total) {
            out.print('#');
        }
        if (completed == total) {
            out.println(" " + total + "/" + total);
        }
        out.flush();
    }

    public void study(StudyResult r, boolean showCurve) {
        StudySummary s = r.getSummary();
        out.println();
        out.printf(Locale.ROOT, "  RESULTS for %s  (%d runs, %.1f s)%n", s.getBoard(), s.getRuns(),
                r.getElapsedMillis() / 1000.0);
        out.println(RULE);
        out.printf(Locale.ROOT, "  Susceptible at start (mean)     : %,.0f   -> outbreak threshold %,.0f cases (5%%)%n",
                s.getMeanSusceptible(), s.getMeanSusceptible() * RunConfig.OUTBREAK_THRESHOLD);
        out.printf(Locale.ROOT, "  P(outbreak)                     : %.3f   (%d of %d runs, 95%% Wilson CI %.3f-%.3f)%n",
                s.outbreakProportion(), s.getOutbreaks(), s.getRuns(), s.getOutbreakCiLow(), s.getOutbreakCiHigh());
        out.printf(Locale.ROOT, "  P(hit 365-day cap)              : %.3f   (%d runs)%n", s.capProportion(), s.getCapped());
        out.printf(Locale.ROOT, "  Total cases  mean / median / sd : %,.1f / %,.1f / %,.1f%n",
                s.getMeanCases(), s.getMedianCases(), s.getSdCases());
        out.printf(Locale.ROOT, "  Total cases  min / max          : %,.0f / %,.0f%n", s.getMinCases(), s.getMaxCases());
        out.printf(Locale.ROOT, "  Mean cases in outbreak runs     : %,.1f%n", s.getMeanOutbreakCases());
        out.printf(Locale.ROOT, "  Median peak day / mean peak     : day %.1f / %.1f new cases%n",
                s.getMedianPeakDay(), s.getMeanPeakDaily());
        out.printf(Locale.ROOT, "  Mean duration / attack rate     : %.1f days / %.4f%n", s.getMeanDuration(), s.getMeanAttackRate());
        out.printf(Locale.ROOT, "  Share of cases detected         : %.3f%n", s.getDetectedFraction());
        out.println(RULE);
        ageDistribution(s.getCasesByBand());
        if (showCurve) {
            curve(r.largestRun());
        }
    }

    private void ageDistribution(Map<AgeBand, Long> byBand) {
        long total = byBand.values().stream().mapToLong(Long::longValue).sum();
        out.println("  Age distribution of cases (all runs)");
        for (AgeBand b : AgeBand.values()) {
            long n = byBand.get(b);
            double share = total == 0 ? 0 : (double) n / total;
            out.printf(Locale.ROOT, "    %-7s %8d  %5.1f%%  %s%n", b.label(), n, 100 * share, bar(share, 40));
        }
        out.println(RULE);
    }

    private void curve(RunResult r) {
        int[] c = r.getNewCasesPerDay();
        int[] d = r.getDetectedPerDay();
        int last = Math.min(Math.max(r.getDuration() + 8, 20), c.length - 1);
        int width = Math.max(7, (int) Math.ceil((last + 1) / 18.0));
        int buckets = last / width + 1;
        int[] sumC = new int[buckets];
        int[] sumD = new int[buckets];
        int max = 1;
        for (int k = 0; k <= last; k++) {
            sumC[k / width] += c[k];
            sumD[k / width] += d[k];
        }
        for (int i = 0; i < buckets; i++) {
            max = Math.max(max, Math.max(sumC[i], sumD[i]));
        }
        out.printf(Locale.ROOT, "  Epidemic curve, largest run (seed %d, %,d cases), %d-day bins:  %n",
                r.getSeed(), r.getTotalCases(), width);
        for (int i = 0; i < buckets; i++) {
            int len = (int) Math.round(48.0 * sumC[i] / max);
            out.printf(Locale.ROOT, "    day %3d-%3d  true %5d %-48s detected %5d%n", i * width, i * width + width - 1,
                    sumC[i], "#".repeat(len), sumD[i]);
        }
        out.println(RULE);
    }

    public void comparison(List<StudyResult> results) {
        out.println();
        out.println("  OUTBREAK RISK BY HEALTH BOARD");
        out.println(RULE);
        out.printf(Locale.ROOT, "  %-26s %9s %7s %13s %6s %9s %8s %7s %6s%n", "Health board", "Suscept.", "P(out)",
                "95% CI", "P(cap)", "Mean", "Median", "SD", "Max");
        for (StudyResult r : results) {
            StudySummary s = r.getSummary();
            out.printf(Locale.ROOT, "  %-26s %,9.0f %7.3f  %.3f-%.3f %6.3f %9.1f %8.1f %7.1f %6.0f%n",
                    s.getBoard(), s.getMeanSusceptible(), s.outbreakProportion(), s.getOutbreakCiLow(),
                    s.getOutbreakCiHigh(), s.capProportion(), s.getMeanCases(), s.getMedianCases(), s.getSdCases(),
                    s.getMaxCases());
        }
        out.println(RULE);
        for (StudyResult r : results) {
            StudySummary s = r.getSummary();
            out.printf(Locale.ROOT, "  %-26s |%s %.1f%%%n", s.getBoard(), bar(s.outbreakProportion(), 50),
                    100 * s.outbreakProportion());
        }
        out.println(RULE);
    }

    public void transmissionHeader() {
        out.printf(Locale.ROOT, "  %-7s %-26s %6s %8s %7s %7s %7s %13s  %s%n", "p", "Board", "Runs", "Mean R", "SD",
                "Median", "Max", "95% CI of R", "12<=R<=18?");
    }

    public void transmission(TransmissionCheck.Result r) {
        double h = r.ciHalfWidth();
        out.printf(Locale.ROOT, "  %-7.4f %-26s %6d %8.2f %7.2f %7.1f %7.0f %6.2f-%-6.2f  %s%n", r.getP(), r.getBoard(),
                r.getRuns(), r.getMeanR(), r.getSd(), r.getMedian(), r.getMax(), r.getMeanR() - h, r.getMeanR() + h,
                r.withinTolerance() ? "YES" : "no");
    }

    public void transmissionBySeedBand(TransmissionCheck.Result r) {
        out.println("  Realised R by the seed's age band:");
        for (Map.Entry<AgeBand, double[]> e : r.byseedBand().entrySet()) {
            out.printf(Locale.ROOT, "    %-7s seeds=%4.0f  mean direct infections=%6.2f%n", e.getKey().label(),
                    e.getValue()[1], e.getValue()[0]);
        }
    }

    public void boards(DataPack data) {
        out.println("  Health boards in the data pack:");
        int i = 1;
        for (String b : data.boards()) {
            out.printf(Locale.ROOT, "    %d. %-26s population %,d%n", i++, b, data.totalPopulation(b));
        }
    }

    public void line(String s) {
        out.println(s);
    }

    public void rule() {
        out.println(RULE);
    }

    private static String bar(double fraction, int width) {
        int n = (int) Math.round(Math.max(0, Math.min(1, fraction)) * width);
        return "#".repeat(n) + ".".repeat(width - n);
    }

    private static String onOff(boolean b) {
        return b ? "ON" : "off";
    }
}
