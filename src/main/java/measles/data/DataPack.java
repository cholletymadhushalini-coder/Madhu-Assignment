package measles.data;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

/**
 * The three validated input tables. Immutable and shared read-only by every run
 * (Flyweight: one copy, however many runs and threads use it).
 */
public final class DataPack {

    private final Map<String, EnumMap<AgeBand, Integer>> population;
    private final Map<String, EnumMap<AgeBand, VaccinationProfile>> vaccination;
    private final ContactMatrix contacts;

    public DataPack(Map<String, EnumMap<AgeBand, Integer>> population,
                    Map<String, EnumMap<AgeBand, VaccinationProfile>> vaccination,
                    ContactMatrix contacts) {
        this.population = deepCopy(population);
        this.vaccination = deepCopy(vaccination);
        this.contacts = contacts;
    }

    private static <V> Map<String, EnumMap<AgeBand, V>> deepCopy(Map<String, EnumMap<AgeBand, V>> in) {
        Map<String, EnumMap<AgeBand, V>> out = new LinkedHashMap<>();
        in.forEach((k, v) -> out.put(k, new EnumMap<>(v)));
        return Collections.unmodifiableMap(out);
    }

    /** @return board names in the order they appear in population.csv */
    public List<String> boards() {
        return Collections.unmodifiableList(new ArrayList<>(population.keySet()));
    }

    public boolean hasBoard(String board) {
        return population.containsKey(board);
    }

    /**
     * Accepts a full name, a case-insensitive prefix such as "cardiff", or a
     * 1-based index such as "3".
     *
     * @throws IllegalArgumentException if nothing matches, or more than one board does
     */
    public String resolveBoard(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("No health board given");
        }
        String t = text.trim();
        List<String> names = boards();
        if (t.matches("\\d+")) {
            int i = Integer.parseInt(t);
            if (i >= 1 && i <= names.size()) {
                return names.get(i - 1);
            }
            throw new IllegalArgumentException("Board number must be 1-" + names.size() + ", was " + t);
        }
        for (String n : names) {
            if (n.equalsIgnoreCase(t)) {
                return n;
            }
        }
        List<String> hits = new ArrayList<>();
        for (String n : names) {
            if (n.toLowerCase().startsWith(t.toLowerCase())) {
                hits.add(n);
            }
        }
        if (hits.size() == 1) {
            return hits.get(0);
        }
        throw new IllegalArgumentException(hits.isEmpty()
                ? "Unknown health board '" + t + "'. Known boards: " + names
                : "'" + t + "' matches more than one board: " + hits);
    }

    public int population(String board, AgeBand band) {
        return requireBoard(population, board).get(band);
    }

    public int totalPopulation(String board) {
        int sum = 0;
        for (int n : requireBoard(population, board).values()) {
            sum += n;
        }
        return sum;
    }

    public VaccinationProfile vaccination(String board, AgeBand band) {
        return requireBoard(vaccination, board).get(band);
    }

    public ContactMatrix contacts() {
        return contacts;
    }

    private static <V> EnumMap<AgeBand, V> requireBoard(Map<String, EnumMap<AgeBand, V>> m, String board) {
        EnumMap<AgeBand, V> row = m.get(board);
        if (row == null) {
            throw new IllegalArgumentException("Unknown health board '" + board + "'");
        }
        return row;
    }
}
