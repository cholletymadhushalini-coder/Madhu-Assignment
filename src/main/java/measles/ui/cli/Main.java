package measles.ui.cli;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import measles.data.DataPack;
import measles.data.DataPackException;
import measles.data.DataPackLoader;
import measles.model.EffectivenessSet;
import measles.study.Calibration;
import measles.study.InvalidConfigurationException;
import measles.study.OutbreakRun;
import measles.study.ResultsExporter;
import measles.study.RunConfig;
import measles.study.Study;
import measles.study.StudyResult;
import measles.study.TransmissionCheck;
import measles.ui.gui.MeaslesWindow;

/**
 * Command-line entry point. Parses arguments, loads the data pack, builds a
 * {@link RunConfig}, runs the requested command and shows results through
 * {@link ConsoleView}. Every expected failure ends with a message and an exit code.
 */
public final class Main {

    static final int OK = 0;
    static final int DATA_ERROR = 1;
    static final int USAGE_ERROR = 2;
    static final int RUN_ERROR = 3;

    private final PrintStream out;
    private final PrintStream err;

    public Main(PrintStream out, PrintStream err) {
        this.out = out;
        this.err = err;
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.UK);
        int code = new Main(System.out, System.err).execute(args);
        if (code != OK || !(args.length > 0 && args[0].equalsIgnoreCase("gui"))) {
            System.exit(code);
        }
    }

    /** Runs one command and returns the exit code (used directly by tests). */
    public int execute(String[] args) {
        try {
            CommandLine cl = CommandLine.parse(args);
            if (cl.has("help") || cl.command().equals("help")) {
                usage();
                return OK;
            }
            if (cl.command().equals("gui")) {
                MeaslesWindow.launch(Path.of(cl.text("data", "data")));
                return OK;
            }
            ConsoleView view = new ConsoleView(out, cl.has("quiet"));
            DataPack data = new DataPackLoader().load(Path.of(cl.text("data", "data")));
            switch (cl.command()) {
                case "boards" -> view.boards(data);
                case "study" -> study(cl, data, view);
                case "compare" -> compare(cl, data, view);
                case "check" -> check(cl, data, view);
                case "calibrate" -> calibrate(cl, data, view);
                default -> throw new UsageException("Unknown command '" + cl.command()
                        + "'. Commands: study, compare, check, calibrate, boards, gui, help");
            }
            return OK;
        } catch (UsageException | InvalidConfigurationException e) {
            err.println("ERROR (settings): " + e.getMessage());
            err.println("Run 'help' to see the options.");
            return USAGE_ERROR;
        } catch (DataPackException e) {
            err.println("ERROR (data pack): " + e.getMessage());
            return DATA_ERROR;
        } catch (IllegalArgumentException e) {
            err.println("ERROR (settings): " + e.getMessage());
            return USAGE_ERROR;
        } catch (IOException e) {
            err.println("ERROR (output file): " + e.getMessage());
            return RUN_ERROR;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            err.println("ERROR: interrupted");
            return RUN_ERROR;
        } catch (RuntimeException e) {
            err.println("ERROR (simulation): " + e);
            return RUN_ERROR;
        }
    }

    /** Turns the options into a validated configuration. */
    static RunConfig config(CommandLine cl, DataPack data, boolean needBoard)
            throws UsageException, InvalidConfigurationException {
        String board = needBoard || cl.has("board") ? data.resolveBoard(cl.text("board", null)) : data.boards().get(0);
        EffectivenessSet set;
        try {
            set = EffectivenessSet.parse(cl.text("set", "A"));
        } catch (IllegalArgumentException e) {
            throw new UsageException(e.getMessage());
        }
        return RunConfig.builder()
                .board(board)
                .runs(cl.integer("runs", RunConfig.DEFAULT_RUNS))
                .baseSeed(cl.longValue("seed", RunConfig.DEFAULT_SEED))
                .transmissionProbability(cl.decimal("p", RunConfig.DEFAULT_P))
                .effectivenessSet(set)
                .caseIsolation(cl.onOff("isolation", false))
                .catchUp(cl.onOff("catch-up", false))
                .catchUpCoverage(cl.decimal("coverage", 0.5))
                .fullySusceptible(cl.onOff("fully-susceptible", false))
                .threads(cl.integer("threads", Math.max(1, Runtime.getRuntime().availableProcessors())))
                .build();
    }

    private void study(CommandLine cl, DataPack data, ConsoleView view)
            throws UsageException, InvalidConfigurationException, InterruptedException, IOException {
        RunConfig cfg = config(cl, data, true);
        view.banner();
        view.settings(cfg);
        StudyResult r = new Study(data).run(cfg, OutbreakRun.Mode.FULL, view);
        view.study(r, cl.has("curve"));
        export(cl, List.of(r), view);
    }

    private void compare(CommandLine cl, DataPack data, ConsoleView view)
            throws UsageException, InvalidConfigurationException, InterruptedException, IOException {
        RunConfig cfg = config(cl, data, false);
        view.banner();
        view.settings(cfg);
        view.line("  Board shown above is ignored: every board in the data pack is run with these settings.");
        Study study = new Study(data);
        List<StudyResult> all = new java.util.ArrayList<>();
        for (String b : data.boards()) {
            view.line("  " + b);
            all.add(study.run(cfg.withBoard(b), OutbreakRun.Mode.FULL, view));
        }
        view.comparison(all);
        export(cl, all, view);
    }

    private void check(CommandLine cl, DataPack data, ConsoleView view)
            throws UsageException, InvalidConfigurationException, InterruptedException, IOException {
        RunConfig cfg = config(cl, data, true);
        view.banner();
        view.line("  CHECK 1 - realised reproduction number (fully susceptible, direct infections of the seed)");
        view.rule();
        TransmissionCheck.Result r = new TransmissionCheck(data).run(cfg, view);
        view.transmissionHeader();
        view.transmission(r);
        view.rule();
        view.transmissionBySeedBand(r);
        view.line(r.withinTolerance()
                ? String.format(Locale.ROOT, "  PASS: mean R = %.2f is inside 12-18 (target 15).", r.getMeanR())
                : String.format(Locale.ROOT, "  OUTSIDE TOLERANCE: mean R = %.2f (target 15, range 12-18).", r.getMeanR()));
    }

    private void calibrate(CommandLine cl, DataPack data, ConsoleView view)
            throws UsageException, InvalidConfigurationException, InterruptedException, IOException {
        RunConfig cfg = config(cl, data, true);
        double from = cl.decimal("from", 0.10);
        double to = cl.decimal("to", 0.20);
        double step = cl.decimal("step", 0.01);
        view.banner();
        view.line(String.format(Locale.ROOT, "  CALIBRATION of p for %s: p = %.4f to %.4f step %.4f, %d runs each",
                cfg.getBoard(), from, to, step, cfg.getRuns()));
        view.rule();
        view.transmissionHeader();
        ConsoleView silent = new ConsoleView(out, true);
        List<TransmissionCheck.Result> rows = new Calibration(data).sweep(cfg, from, to, step, silent);
        rows.forEach(view::transmission);
        view.rule();
        TransmissionCheck.Result best = Calibration.closest(rows);
        view.line(String.format(Locale.ROOT, "  Closest to R = 15: p = %.4f (mean R = %.2f)", best.getP(), best.getMeanR()));
    }

    private void export(CommandLine cl, List<StudyResult> results, ConsoleView view) throws IOException {
        if (!cl.has("out")) {
            return;
        }
        Path dir = Path.of(cl.text("out", "results"));
        ResultsExporter x = new ResultsExporter();
        x.writeRuns(dir.resolve("runs.csv"), results);
        x.writeSummary(dir.resolve("summary.csv"), results);
        view.line("  CSV written to " + dir);
    }

    private void usage() {
        out.println("Measles outbreak simulator (CMP7001 PRAC1)");
        out.println();
        out.println("Usage: java -jar measles-sim.jar <command> [options]");
        out.println();
        out.println("Commands:");
        out.println("  study       run N replicates for one health board and print the summary");
        out.println("  compare     run the same study for all seven health boards");
        out.println("  check       Check 1: realised reproduction number in fully susceptible mode");
        out.println("  calibrate   repeat Check 1 over a range of p (--from --to --step)");
        out.println("  boards      list the health boards in the data pack");
        out.println("  gui         open the graphical interface");
        out.println("  help        show this text");
        out.println();
        out.println("Options:");
        out.println("  --data DIR               folder holding the three CSV files      (default: data)");
        out.println("  --board NAME|NUMBER      health board, full name, prefix or 1-7");
        out.println("  --runs N                 number of runs                          (default: 100)");
        out.println("  --seed N                 base seed; run i uses seed N+i          (default: 2026)");
        out.println("  --p X                    transmission probability per contact    (default: 0.15)");
        out.println("  --set A|B                effectiveness set, A=Perry B=Uzicanin   (default: A)");
        out.println("  --isolation on|off       case isolation from rash onset          (default: off)");
        out.println("  --catch-up on|off        catch-up vaccination campaign           (default: off)");
        out.println("  --coverage C             catch-up coverage 0..1                  (default: 0.5)");
        out.println("  --fully-susceptible on|off  everyone starts with source NONE    (default: off)");
        out.println("  --threads N              worker threads                          (default: CPU count)");
        out.println("  --out DIR                also write runs.csv and summary.csv to DIR");
        out.println("  --curve                  print the epidemic curve of the largest run");
        out.println("  --quiet                  no progress bar");
    }
}
