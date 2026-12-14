package measles.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads and validates population.csv, vaccination.csv and contact-matrix.csv.
 * Every check names the file and line, so a user can fix the file.
 * The loader has no output of its own: it either returns a {@link DataPack} or throws.
 */
public final class DataPackLoader {

    public static final String POPULATION_FILE = "population.csv";
    public static final String VACCINATION_FILE = "vaccination.csv";
    public static final String CONTACT_FILE = "contact-matrix.csv";

    static final String POPULATION_HEADER = "health_board,age_band,population";
    static final String VACCINATION_HEADER = "health_board,age_band,none,one_dose,two_dose,natural";

    /** Tolerance for percentages that should sum to 100 (rounding in the source). */
    static final double PERCENT_TOLERANCE = 0.5;

    /** Loads the three files from one folder. */
    public DataPack load(Path folder) throws DataPackException {
        if (folder == null) {
            throw new IllegalArgumentException("Data folder is required");
        }
        return load(folder.resolve(POPULATION_FILE), folder.resolve(VACCINATION_FILE), folder.resolve(CONTACT_FILE));
    }

    /** Loads three named files and checks that they agree with each other. */
    public DataPack load(Path populationFile, Path vaccinationFile, Path contactFile) throws DataPackException {
        Map<String, EnumMap<AgeBand, Integer>> population = readPopulation(populationFile);
        Map<String, EnumMap<AgeBand, VaccinationProfile>> vaccination = readVaccination(vaccinationFile);
        ContactMatrix contacts = readContacts(contactFile);
        crossCheck(population, populationFile, vaccination, vaccinationFile);
        return new DataPack(population, vaccination, contacts);
    }

    // ---------------------------------------------------------------- population

    Map<String, EnumMap<AgeBand, Integer>> readPopulation(Path file) throws DataPackException {
        List<String> lines = readLines(file);
        expectHeader(file, lines, POPULATION_HEADER);
        Map<String, EnumMap<AgeBand, Integer>> result = new LinkedHashMap<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            int lineNo = i + 1;
            String[] f = split(file, lineNo, line, 3);
            String board = requireText(file, lineNo, f[0], "health_board");
            AgeBand band = parseBand(file, lineNo, f[1]);
            int count = parseCount(file, lineNo, f[2]);
            EnumMap<AgeBand, Integer> row = result.computeIfAbsent(board, b -> new EnumMap<>(AgeBand.class));
            if (row.put(band, count) != null) {
                throw new MalformedDataException(file, lineNo, "duplicate row for " + board + " / " + band);
            }
        }
        if (result.isEmpty()) {
            throw new MalformedDataException(file, 2, "file has a header but no data rows");
        }
        requireAllBands(file, result);
        for (Map.Entry<String, EnumMap<AgeBand, Integer>> e : result.entrySet()) {
            int total = e.getValue().values().stream().mapToInt(Integer::intValue).sum();
            if (total == 0) {
                throw new InconsistentDataException(file, "health board '" + e.getKey() + "' has no people");
            }
        }
        return result;
    }

    // ---------------------------------------------------------------- vaccination

    Map<String, EnumMap<AgeBand, VaccinationProfile>> readVaccination(Path file) throws DataPackException {
        List<String> lines = readLines(file);
        expectHeader(file, lines, VACCINATION_HEADER);
        Map<String, EnumMap<AgeBand, VaccinationProfile>> result = new LinkedHashMap<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            int lineNo = i + 1;
            String[] f = split(file, lineNo, line, 6);
            String board = requireText(file, lineNo, f[0], "health_board");
            AgeBand band = parseBand(file, lineNo, f[1]);
            double none = parsePercent(file, lineNo, f[2], "none");
            double one = parsePercent(file, lineNo, f[3], "one_dose");
            double two = parsePercent(file, lineNo, f[4], "two_dose");
            double natural = parsePercent(file, lineNo, f[5], "natural");
            double sum = none + one + two + natural;
            if (Math.abs(sum - 100.0) > PERCENT_TOLERANCE) {
                throw new MalformedDataException(file, lineNo,
                        String.format("percentages for %s / %s sum to %.2f, expected 100", board, band, sum));
            }
            if (natural > 0 && !band.mayHaveNaturalImmunity()) {
                throw new MalformedDataException(file, lineNo,
                        "natural immunity is only defined for bands 30-44y and older, found " + natural + "% in " + band);
            }
            // rescale so the four proportions sum to exactly 1
            VaccinationProfile profile = VaccinationProfile.fromPercentages(
                    none * 100 / sum, one * 100 / sum, two * 100 / sum, natural * 100 / sum);
            EnumMap<AgeBand, VaccinationProfile> row = result.computeIfAbsent(board, b -> new EnumMap<>(AgeBand.class));
            if (row.put(band, profile) != null) {
                throw new MalformedDataException(file, lineNo, "duplicate row for " + board + " / " + band);
            }
        }
        if (result.isEmpty()) {
            throw new MalformedDataException(file, 2, "file has a header but no data rows");
        }
        requireAllBands(file, result);
        return result;
    }

    // ---------------------------------------------------------------- contacts

    ContactMatrix readContacts(Path file) throws DataPackException {
        List<String> lines = readLines(file);
        AgeBand[] bands = AgeBand.values();
        String[] header = split(file, 1, lines.get(0), bands.length + 1);
        if (!header[0].trim().equalsIgnoreCase("band")) {
            throw new MalformedDataException(file, 1, "first column must be 'band', was '" + header[0] + "'");
        }
        for (int j = 0; j < bands.length; j++) {
            if (!bands[j].label().equals(header[j + 1].trim())) {
                throw new MalformedDataException(file, 1, "column " + (j + 2) + " must be '" + bands[j].label()
                        + "', was '" + header[j + 1].trim() + "'");
            }
        }
        Map<AgeBand, Map<AgeBand, Double>> rows = new EnumMap<>(AgeBand.class);
        int rowIndex = 0;
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            int lineNo = i + 1;
            if (rowIndex >= bands.length) {
                throw new MalformedDataException(file, lineNo, "more than " + bands.length + " data rows");
            }
            String[] f = split(file, lineNo, line, bands.length + 1);
            AgeBand from = parseBand(file, lineNo, f[0]);
            if (from != bands[rowIndex]) {
                throw new MalformedDataException(file, lineNo,
                        "row " + (rowIndex + 1) + " must be '" + bands[rowIndex] + "', was '" + from + "'");
            }
            Map<AgeBand, Double> row = new EnumMap<>(AgeBand.class);
            for (int j = 0; j < bands.length; j++) {
                row.put(bands[j], parseRate(file, lineNo, f[j + 1], from + "->" + bands[j]));
            }
            rows.put(from, row);
            rowIndex++;
        }
        if (rowIndex != bands.length) {
            throw new MalformedDataException(file, lines.size(),
                    "expected " + bands.length + " data rows, found " + rowIndex);
        }
        return new ContactMatrix(rows);
    }

    // ---------------------------------------------------------------- cross-file

    private void crossCheck(Map<String, EnumMap<AgeBand, Integer>> population, Path populationFile,
                            Map<String, EnumMap<AgeBand, VaccinationProfile>> vaccination, Path vaccinationFile)
            throws DataPackException {
        Set<String> inPop = new LinkedHashSet<>(population.keySet());
        Set<String> inVac = new LinkedHashSet<>(vaccination.keySet());
        Set<String> onlyPop = new LinkedHashSet<>(inPop);
        onlyPop.removeAll(inVac);
        Set<String> onlyVac = new LinkedHashSet<>(inVac);
        onlyVac.removeAll(inPop);
        if (!onlyPop.isEmpty()) {
            throw new InconsistentDataException(vaccinationFile,
                    "no vaccination rows for health board(s) " + onlyPop + " that appear in " + populationFile.getFileName());
        }
        if (!onlyVac.isEmpty()) {
            throw new InconsistentDataException(populationFile,
                    "no population rows for health board(s) " + onlyVac + " that appear in " + vaccinationFile.getFileName());
        }
    }

    // ---------------------------------------------------------------- helpers

    private static List<String> readLines(Path file) throws DataPackException {
        if (file == null) {
            throw new IllegalArgumentException("File path is required");
        }
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new MissingDataFileException(file, null);
        }
        List<String> lines = new ArrayList<>();
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                lines.add(lines.isEmpty() ? stripBom(line) : line);
            }
        } catch (NoSuchFileException e) {
            throw new MissingDataFileException(file, e);
        } catch (IOException e) {
            throw new MalformedDataException(file, lines.size() + 1, "could not be read: " + e.getMessage(), e);
        }
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isBlank()) {
            lines.remove(lines.size() - 1);
        }
        if (lines.isEmpty()) {
            throw new MalformedDataException(file, 1, "file is empty");
        }
        return lines;
    }

    private static String stripBom(String s) {
        return !s.isEmpty() && s.charAt(0) == '﻿' ? s.substring(1) : s;
    }

    private static void expectHeader(Path file, List<String> lines, String expected) throws MalformedDataException {
        String actual = lines.get(0).replace(" ", "").toLowerCase();
        if (!actual.equals(expected)) {
            throw new MalformedDataException(file, 1, "header must be '" + expected + "', was '" + lines.get(0) + "'");
        }
    }

    private static String[] split(Path file, int lineNo, String line, int expected) throws MalformedDataException {
        String[] f = line.split(",", -1);
        if (f.length != expected) {
            throw new MalformedDataException(file, lineNo,
                    "expected " + expected + " comma-separated fields, found " + f.length);
        }
        return f;
    }

    private static String requireText(Path file, int lineNo, String s, String column) throws MalformedDataException {
        String t = s.trim();
        if (t.isEmpty()) {
            throw new MalformedDataException(file, lineNo, column + " is empty");
        }
        return t;
    }

    private static AgeBand parseBand(Path file, int lineNo, String s) throws MalformedDataException {
        try {
            return AgeBand.fromLabel(s);
        } catch (IllegalArgumentException e) {
            throw new MalformedDataException(file, lineNo, e.getMessage(), e);
        }
    }

    private static int parseCount(Path file, int lineNo, String s) throws MalformedDataException {
        try {
            int n = Integer.parseInt(s.trim());
            if (n < 0) {
                throw new MalformedDataException(file, lineNo, "population cannot be negative: " + n);
            }
            return n;
        } catch (NumberFormatException e) {
            throw new MalformedDataException(file, lineNo, "population '" + s.trim() + "' is not a whole number", e);
        }
    }

    private static double parsePercent(Path file, int lineNo, String s, String column) throws MalformedDataException {
        double v = parseDouble(file, lineNo, s, column);
        if (v < 0 || v > 100) {
            throw new MalformedDataException(file, lineNo, column + " must be between 0 and 100, was " + v);
        }
        return v;
    }

    private static double parseRate(Path file, int lineNo, String s, String what) throws MalformedDataException {
        double v = parseDouble(file, lineNo, s, what);
        if (v < 0) {
            throw new MalformedDataException(file, lineNo, "contact rate " + what + " cannot be negative: " + v);
        }
        return v;
    }

    private static double parseDouble(Path file, int lineNo, String s, String what) throws MalformedDataException {
        try {
            double v = Double.parseDouble(s.trim());
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                throw new NumberFormatException("not finite");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new MalformedDataException(file, lineNo, what + " '" + s.trim() + "' is not a number", e);
        }
    }

    private static <V> void requireAllBands(Path file, Map<String, EnumMap<AgeBand, V>> table)
            throws InconsistentDataException {
        for (Map.Entry<String, EnumMap<AgeBand, V>> e : table.entrySet()) {
            if (e.getValue().size() != AgeBand.values().length) {
                List<AgeBand> missing = new ArrayList<>();
                for (AgeBand b : AgeBand.values()) {
                    if (!e.getValue().containsKey(b)) {
                        missing.add(b);
                    }
                }
                throw new InconsistentDataException(file, "health board '" + e.getKey() + "' is missing band(s) " + missing);
            }
        }
    }
}
