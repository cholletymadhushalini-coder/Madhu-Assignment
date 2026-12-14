package measles.study;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Writes per-run and per-board results as CSV, for checking in a spreadsheet. */
public final class ResultsExporter {

    public void writeRuns(Path file, List<StudyResult> studies) throws IOException {
        createParent(file);
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write("board,run,seed,susceptible_at_start,total_cases,detected_cases,peak_daily,peak_day,duration,attack_rate,outbreak,hit_cap,direct_by_seed");
            w.newLine();
            for (StudyResult s : studies) {
                int i = 0;
                for (RunResult r : s.getRuns()) {
                    w.write(String.format(Locale.ROOT, "\"%s\",%d,%d,%d,%d,%d,%d,%d,%d,%.6f,%b,%b,%d",
                            r.getBoard(), i++, r.getSeed(), r.getSusceptibleAtStart(), r.getTotalCases(),
                            r.totalDetected(), r.getPeakDailyCases(), r.getPeakDay(), r.getDuration(),
                            r.attackRate(), r.isOutbreak(), r.isHitCap(), r.getDirectInfectionsBySeed()));
                    w.newLine();
                }
            }
        }
    }

    public void writeSummary(Path file, List<StudyResult> studies) throws IOException {
        createParent(file);
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write("board,runs,mean_susceptible,p_outbreak,ci_low,ci_high,p_cap,mean_cases,median_cases,sd_cases,min_cases,max_cases,median_peak_day,mean_peak_daily,mean_duration,mean_attack_rate");
            w.newLine();
            for (StudyResult s : studies) {
                StudySummary m = s.getSummary();
                w.write(String.format(Locale.ROOT, "\"%s\",%d,%.1f,%.4f,%.4f,%.4f,%.4f,%.2f,%.1f,%.2f,%.0f,%.0f,%.1f,%.2f,%.2f,%.6f",
                        m.getBoard(), m.getRuns(), m.getMeanSusceptible(), m.outbreakProportion(), m.getOutbreakCiLow(),
                        m.getOutbreakCiHigh(), m.capProportion(), m.getMeanCases(), m.getMedianCases(), m.getSdCases(),
                        m.getMinCases(), m.getMaxCases(), m.getMedianPeakDay(), m.getMeanPeakDaily(),
                        m.getMeanDuration(), m.getMeanAttackRate()));
                w.newLine();
            }
        }
    }

    private static void createParent(Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }
}
