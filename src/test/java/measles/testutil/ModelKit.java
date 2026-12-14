package measles.testutil;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import des.kernel.Simulation;
import measles.data.AgeBand;
import measles.data.ContactMatrix;
import measles.model.DiseaseParameters;
import measles.model.OutbreakModel;
import measles.model.Population;
import measles.model.RandomDraws;
import measles.model.intervention.Intervention;

/** Small hand-made populations and matrices for model tests. */
public final class ModelKit {

    private ModelKit() {
    }

    public static ContactMatrix uniform(double rate) {
        Map<AgeBand, Map<AgeBand, Double>> m = new EnumMap<>(AgeBand.class);
        for (AgeBand a : AgeBand.values()) {
            Map<AgeBand, Double> row = new EnumMap<>(AgeBand.class);
            for (AgeBand b : AgeBand.values()) {
                row.put(b, rate);
            }
            m.put(a, row);
        }
        return new ContactMatrix(m);
    }

    /** Only {@code from -> to} has contacts. */
    public static ContactMatrix single(AgeBand from, AgeBand to, double rate) {
        Map<AgeBand, Map<AgeBand, Double>> m = new EnumMap<>(AgeBand.class);
        for (AgeBand a : AgeBand.values()) {
            Map<AgeBand, Double> row = new EnumMap<>(AgeBand.class);
            for (AgeBand b : AgeBand.values()) {
                row.put(b, a == from && b == to ? rate : 0.0);
            }
            m.put(a, row);
        }
        return new ContactMatrix(m);
    }

    public static Population population(AgeBand band, int n) {
        EnumMap<AgeBand, Integer> sizes = new EnumMap<>(AgeBand.class);
        sizes.put(band, n);
        return Population.build("Test", sizes);
    }

    public static Population everyBand(int perBand) {
        EnumMap<AgeBand, Integer> sizes = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            sizes.put(b, perBand);
        }
        return Population.build("Test", sizes);
    }

    public static OutbreakModel model(Simulation sim, Population pop, ContactMatrix m, double p,
                                      List<Intervention> interventions, long seed) {
        return new OutbreakModel(sim, pop, m, DiseaseParameters.standard(p), interventions,
                RandomDraws.generatorFor(seed));
    }
}
