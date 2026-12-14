package measles.ui.cli;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.Test;

public class CommandLineTest {

    @Test
    public void parsesCommandAndOptions() throws Exception {
        CommandLine c = CommandLine.parse(new String[] {"study", "--board", "Powys", "--runs=50", "--isolation", "on", "--curve"});
        assertEquals("study", c.command());
        assertEquals("Powys", c.text("board", null));
        assertEquals(50, c.integer("runs", 0));
        assertTrue(c.onOff("isolation", false));
        assertTrue(c.has("curve"));
        assertFalse(c.onOff("catch-up", false));
    }

    @Test(expected = UsageException.class)
    public void unknownOptionRejected() throws Exception {
        CommandLine.parse(new String[] {"study", "--colour", "red"});
    }

    @Test(expected = UsageException.class)
    public void missingValueRejected() throws Exception {
        CommandLine.parse(new String[] {"study", "--runs"});
    }

    @Test(expected = UsageException.class)
    public void nonNumericRunsRejected() throws Exception {
        CommandLine.parse(new String[] {"study", "--runs", "many"}).integer("runs", 1);
    }

    @Test(expected = UsageException.class)
    public void badOnOffRejected() throws Exception {
        CommandLine.parse(new String[] {"study", "--isolation", "maybe"}).onOff("isolation", false);
    }

    @Test(expected = UsageException.class)
    public void repeatedOptionRejected() throws Exception {
        CommandLine.parse(new String[] {"study", "--p", "0.1", "--p", "0.2"});
    }

    // ---------------------------------------------------------------- whole program, exit codes

    private int run(String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        lastErr = new ByteArrayOutputStream();
        return new Main(new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(lastErr, true, StandardCharsets.UTF_8)).execute(args);
    }

    private ByteArrayOutputStream lastErr;

    @Test
    public void missingDataFolderGivesDataErrorExitCode() {
        assertEquals(Main.DATA_ERROR, run("boards", "--data", "no/such/folder"));
        assertTrue(lastErr.toString(StandardCharsets.UTF_8).contains("population.csv"));
    }

    @Test
    public void unknownBoardGivesUsageExitCode() {
        assertEquals(Main.USAGE_ERROR, run("study", "--board", "Atlantis"));
        assertTrue(lastErr.toString(StandardCharsets.UTF_8).contains("Unknown health board"));
    }

    @Test
    public void invalidProbabilityGivesUsageExitCode() {
        assertEquals(Main.USAGE_ERROR, run("study", "--board", "powys", "--p", "2"));
    }

    @Test
    public void unknownCommandGivesUsageExitCode() {
        assertEquals(Main.USAGE_ERROR, run("explode"));
    }

    @Test
    public void listingBoardsSucceeds() {
        assertEquals(Main.OK, run("boards"));
    }

    @Test
    public void smallStudySucceeds() {
        assertEquals(Main.OK, run("study", "--board", "7", "--runs", "3", "--quiet"));
    }
}
