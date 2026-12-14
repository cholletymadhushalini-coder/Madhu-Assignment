package measles.study;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import measles.data.DataPack;

/**
 * Runs N independent replicates with seeds base, base+1, ... Runs may execute on
 * a thread pool, but results are collected in run order, so the output does not
 * depend on the number of threads.
 */
public final class Study {

    private final DataPack data;

    public Study(DataPack data) {
        if (data == null) {
            throw new IllegalArgumentException("Data pack is required");
        }
        this.data = data;
    }

    public StudyResult run(RunConfig config) throws InterruptedException {
        return run(config, OutbreakRun.Mode.FULL, StudyListener.NONE);
    }

    public StudyResult run(RunConfig config, OutbreakRun.Mode mode, StudyListener listener)
            throws InterruptedException {
        long start = System.nanoTime();
        OutbreakRun runner = new OutbreakRun(data, config);
        int n = config.getRuns();
        StudyListener l = listener == null ? StudyListener.NONE : listener;
        List<RunResult> results = new ArrayList<>(n);
        ExecutorService pool = Executors.newFixedThreadPool(Math.min(config.getThreads(), n));
        try {
            List<Future<RunResult>> futures = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                final long seed = config.seedFor(i);
                futures.add(pool.submit(() -> runner.execute(seed, mode, null)));
            }
            for (int i = 0; i < n; i++) {
                RunResult r = futures.get(i).get();
                results.add(r);
                l.runCompleted(i + 1, n, r);
            }
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException("A run failed: " + cause, cause);
        } finally {
            pool.shutdownNow();
        }
        return new StudyResult(config, results, (System.nanoTime() - start) / 1_000_000);
    }

    /** One study per board in the data pack, same settings otherwise. */
    public List<StudyResult> runAllBoards(RunConfig template, StudyListener perBoard) throws InterruptedException {
        List<StudyResult> out = new ArrayList<>();
        for (String board : data.boards()) {
            out.add(run(template.withBoard(board), OutbreakRun.Mode.FULL, perBoard));
        }
        return out;
    }

    public DataPack getData() {
        return data;
    }
}
