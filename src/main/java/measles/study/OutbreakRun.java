package measles.study;

import java.util.List;
import java.util.Random;

import des.kernel.Simulation;
import measles.data.DataPack;
import measles.model.DiseaseParameters;
import measles.model.ImmunityAssigner;
import measles.model.OutbreakModel;
import measles.model.OutbreakObserver;
import measles.model.Person;
import measles.model.Population;
import measles.model.RandomDraws;
import measles.model.intervention.CatchUpVaccination;
import measles.model.intervention.Intervention;

/**
 * One replicate: fresh population, immunity, interventions, one seed, then the
 * kernel runs to an empty queue or to the day cap.
 */
public final class OutbreakRun {

    /** How far to run. */
    public enum Mode {
        /** Until nobody is exposed or infectious, or the day cap. */
        FULL,
        /** Only until the seed recovers: enough to count the seed's direct infections. */
        SEED_ONLY
    }

    private final DataPack data;
    private final RunConfig config;

    public OutbreakRun(DataPack data, RunConfig config) {
        if (data == null || config == null) {
            throw new IllegalArgumentException("Data and configuration are required");
        }
        if (!data.hasBoard(config.getBoard())) {
            throw new IllegalArgumentException("Board '" + config.getBoard() + "' is not in the data pack");
        }
        this.data = data;
        this.config = config;
    }

    public RunResult execute(long seed) {
        return execute(seed, Mode.FULL, null);
    }

    public RunResult execute(long seed, Mode mode, OutbreakObserver extraObserver) {
        Random rng = RandomDraws.generatorFor(seed); // scrambled: see RandomDrawsTest

        Population population = Population.build(data, config.getBoard());
        ImmunityAssigner assigner = new ImmunityAssigner(config.getEffectivenessSet(), config.isFullySusceptible());
        assigner.assign(population, data, rng);
        int susceptibleAtStart = population.countSusceptible(); // denominator BEFORE catch-up

        List<Intervention> interventions = config.createInterventions();
        int doses = 0;
        for (Intervention i : interventions) {
            i.beforeSeeding(population, assigner, rng);
            if (i instanceof CatchUpVaccination c) {
                doses = c.getDosesGiven();
            }
        }

        DiseaseParameters params = config.diseaseParameters();
        Simulation simulation = new Simulation();
        OutbreakModel model = new OutbreakModel(simulation, population, data.contacts(), params, interventions, rng);
        RunRecorder recorder = new RunRecorder(config.getMaxDays());
        model.addObserver(recorder);
        model.addObserver(extraObserver);

        Person seedCase = population.randomSusceptible(rng);
        if (seedCase == null) { // everybody immune: nothing can happen
            return new RunResult(seed, config.getBoard(), 0, 0, recorder.newCasesPerDay(), recorder.detectedPerDay(),
                    recorder.casesByBand(), 0, null, false, 0, doses);
        }
        model.seed(seedCase, 0);

        double end = mode == Mode.SEED_ONLY
                ? params.latentDays() + params.infectiousDays()
                : config.getMaxDays();
        simulation.runUntil(end);
        boolean hitCap = mode == Mode.FULL && simulation.hasPendingEvents();

        return new RunResult(seed, config.getBoard(), susceptibleAtStart, recorder.getTotal(),
                recorder.newCasesPerDay(), recorder.detectedPerDay(), recorder.casesByBand(),
                recorder.getDirectBySeed(), seedCase.getBand(), hitCap, Math.max(0, recorder.getLastDay()), doses);
    }
}
