package measles.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;

import measles.data.AgeBand;
import measles.data.DataPack;

/**
 * The synthetic population of one health board, indexed by band so that picking
 * a random contact in a band is a single list lookup.
 */
public final class Population {

    private final String board;
    private final List<Person> people;
    private final EnumMap<AgeBand, List<Person>> byBand;

    private Population(String board, List<Person> people, EnumMap<AgeBand, List<Person>> byBand) {
        this.board = board;
        this.people = people;
        this.byBand = byBand;
    }

    /**
     * Factory method: a fresh population built from population.csv. Every run calls
     * this, so no two runs share Person objects.
     */
    public static Population build(DataPack data, String board) {
        return build(board, bandSizes(data, board));
    }

    /** Builds a population from explicit band sizes (used by tests). */
    public static Population build(String board, EnumMap<AgeBand, Integer> sizes) {
        int total = sizes.values().stream().mapToInt(Integer::intValue).sum();
        List<Person> all = new ArrayList<>(total);
        EnumMap<AgeBand, List<Person>> index = new EnumMap<>(AgeBand.class);
        int id = 0;
        for (AgeBand band : AgeBand.values()) {
            int n = sizes.getOrDefault(band, 0);
            if (n < 0) {
                throw new IllegalArgumentException("Band size cannot be negative: " + band + "=" + n);
            }
            List<Person> list = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                Person p = new Person(id++, band);
                list.add(p);
                all.add(p);
            }
            index.put(band, list);
        }
        return new Population(board, all, index);
    }

    private static EnumMap<AgeBand, Integer> bandSizes(DataPack data, String board) {
        EnumMap<AgeBand, Integer> sizes = new EnumMap<>(AgeBand.class);
        for (AgeBand b : AgeBand.values()) {
            sizes.put(b, data.population(board, b));
        }
        return sizes;
    }

    /** @return a person chosen uniformly from {@code band}, or null if the band is empty */
    public Person randomMember(AgeBand band, Random rng) {
        List<Person> list = byBand.get(band);
        return list.isEmpty() ? null : list.get(rng.nextInt(list.size()));
    }

    /** @return a SUSCEPTIBLE person chosen uniformly, or null if there is none */
    public Person randomSusceptible(Random rng) {
        List<Person> s = new ArrayList<>();
        for (Person p : people) {
            if (p.isSusceptible()) {
                s.add(p);
            }
        }
        return s.isEmpty() ? null : s.get(rng.nextInt(s.size()));
    }

    public int countSusceptible() {
        int n = 0;
        for (Person p : people) {
            if (p.isSusceptible()) {
                n++;
            }
        }
        return n;
    }

    public Person get(int id) {
        return people.get(id);
    }

    public List<Person> people() {
        return Collections.unmodifiableList(people);
    }

    public List<Person> band(AgeBand band) {
        return Collections.unmodifiableList(byBand.get(band));
    }

    public int size() {
        return people.size();
    }

    public String getBoard() {
        return board;
    }
}
