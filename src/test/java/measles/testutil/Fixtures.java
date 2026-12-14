package measles.testutil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import measles.data.AgeBand;
import measles.data.DataPack;
import measles.data.DataPackException;
import measles.data.DataPackLoader;

/** Builds small, valid data packs in a temporary folder; tests then break one thing. */
public final class Fixtures {

    public static final Path REAL_DATA = Path.of("data");
    public static final String[] BANDS = {"0-1y", "2-4y", "5-15y", "16-24y", "25-29y", "30-44y", "45-56y", "57-64y", "65+y"};

    private Fixtures() {
    }

    public static DataPack realData() throws DataPackException {
        return new DataPackLoader().load(REAL_DATA);
    }

    public static List<String> population(String board, int perBand) {
        List<String> l = new ArrayList<>();
        l.add("health_board,age_band,population");
        for (String b : BANDS) {
            l.add(board + "," + b + "," + perBand);
        }
        return l;
    }

    public static List<String> vaccination(String board, String young, String old) {
        List<String> l = new ArrayList<>();
        l.add("health_board,age_band,none,one_dose,two_dose,natural");
        for (AgeBand b : AgeBand.values()) {
            l.add(board + "," + b.label() + "," + (b.mayHaveNaturalImmunity() ? old : young));
        }
        return l;
    }

    public static List<String> contacts(double value) {
        List<String> l = new ArrayList<>();
        l.add("band," + String.join(",", BANDS));
        for (String b : BANDS) {
            StringBuilder sb = new StringBuilder(b);
            for (int i = 0; i < BANDS.length; i++) {
                sb.append(',').append(value);
            }
            l.add(sb.toString());
        }
        return l;
    }

    /** Writes a valid one-board pack and returns the folder. */
    public static Path writePack(Path dir, List<String> pop, List<String> vac, List<String> con) throws IOException {
        Files.createDirectories(dir);
        if (pop != null) {
            Files.write(dir.resolve("population.csv"), pop, StandardCharsets.UTF_8);
        }
        if (vac != null) {
            Files.write(dir.resolve("vaccination.csv"), vac, StandardCharsets.UTF_8);
        }
        if (con != null) {
            Files.write(dir.resolve("contact-matrix.csv"), con, StandardCharsets.UTF_8);
        }
        return dir;
    }

    public static Path validPack(Path dir) throws IOException {
        return writePack(dir, population("Test UHB", 100), vaccination("Test UHB", "10.0,20.0,70.0,0.0", "0.0,0.0,0.0,100.0"),
                contacts(1.0));
    }
}
