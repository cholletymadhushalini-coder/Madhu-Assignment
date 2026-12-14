package measles.data;

import java.util.EnumMap;
import java.util.Map;

/**
 * Mean daily contacts that one person in band {@code from} has with people in
 * band {@code to}. Already a per-person rate. Immutable.
 */
public final class ContactMatrix {

    private final Map<AgeBand, EnumMap<AgeBand, Double>> rates;

    public ContactMatrix(Map<AgeBand, ? extends Map<AgeBand, Double>> source) {
        EnumMap<AgeBand, EnumMap<AgeBand, Double>> copy = new EnumMap<>(AgeBand.class);
        for (AgeBand from : AgeBand.values()) {
            Map<AgeBand, Double> row = source.get(from);
            if (row == null) {
                throw new IllegalArgumentException("Missing contact row for " + from);
            }
            EnumMap<AgeBand, Double> r = new EnumMap<>(AgeBand.class);
            for (AgeBand to : AgeBand.values()) {
                Double v = row.get(to);
                if (v == null || v.isNaN() || v < 0) {
                    throw new IllegalArgumentException("Bad contact rate " + from + "->" + to + ": " + v);
                }
                r.put(to, v);
            }
            copy.put(from, r);
        }
        this.rates = copy;
    }

    public double rate(AgeBand from, AgeBand to) {
        return rates.get(from).get(to);
    }

    /** @return the mean total daily contacts of one person in {@code from} */
    public double rowTotal(AgeBand from) {
        double sum = 0;
        for (double v : rates.get(from).values()) {
            sum += v;
        }
        return sum;
    }
}
