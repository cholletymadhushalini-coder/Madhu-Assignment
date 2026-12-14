package measles.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import measles.testutil.Fixtures;

public class DataPackLoaderTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private final DataPackLoader loader = new DataPackLoader();

    @Test
    public void realDataPackLoadsSevenBoards() throws Exception {
        DataPack d = Fixtures.realData();
        assertEquals(7, d.boards().size());
        assertEquals("Aneurin Bevan UHB", d.boards().get(0));
        assertEquals(11330, d.population("Aneurin Bevan UHB", AgeBand.AGE_0_1));
        assertEquals(0.911, d.vaccination("Aneurin Bevan UHB", AgeBand.AGE_2_4).oneDose(), 1e-9);
        assertEquals(8.2640462, d.contacts().rate(AgeBand.AGE_5_15, AgeBand.AGE_5_15), 1e-9);
    }

    @Test
    public void validFixtureLoads() throws Exception {
        DataPack d = loader.load(Fixtures.validPack(tmp.newFolder("ok").toPath()));
        assertEquals(List.of("Test UHB"), d.boards());
        assertEquals(900, d.totalPopulation("Test UHB"));
    }

    @Test
    public void missingFileIsReported() throws Exception {
        Path dir = Fixtures.writePack(tmp.newFolder("m").toPath(), Fixtures.population("T", 1), null, Fixtures.contacts(1));
        DataPackException e = expectFailure(dir, MissingDataFileException.class);
        assertTrue(e.getMessage().contains("vaccination.csv"));
    }

    @Test
    public void missingFolderIsReported() {
        expectFailure(tmp.getRoot().toPath().resolve("nowhere"), MissingDataFileException.class);
    }

    @Test
    public void emptyFileIsMalformed() throws Exception {
        Path dir = Fixtures.validPack(tmp.newFolder("e").toPath());
        Files.write(dir.resolve("population.csv"), new byte[0]);
        assertTrue(expectFailure(dir, MalformedDataException.class).getMessage().contains("empty"));
    }

    @Test
    public void wrongHeaderIsMalformedAtLineOne() throws Exception {
        List<String> pop = Fixtures.population("T", 10);
        pop.set(0, "board,band,people");
        DataPackException e = expectFailure(pack("h", pop, null, null), MalformedDataException.class);
        assertEquals(1, e.getLine());
    }

    @Test
    public void nonNumericPopulationNamesTheLine() throws Exception {
        List<String> pop = Fixtures.population("T", 10);
        pop.set(3, "T,5-15y,lots");
        DataPackException e = expectFailure(pack("n", pop, null, null), MalformedDataException.class);
        assertEquals(4, e.getLine());
        assertTrue(e.getMessage().contains("not a whole number"));
    }

    @Test
    public void negativePopulationRejected() throws Exception {
        List<String> pop = Fixtures.population("T", 10);
        pop.set(2, "T,2-4y,-5");
        expectFailure(pack("neg", pop, null, null), MalformedDataException.class);
    }

    @Test
    public void wrongFieldCountRejected() throws Exception {
        List<String> pop = Fixtures.population("T", 10);
        pop.set(2, "T,2-4y");
        expectFailure(pack("f", pop, null, null), MalformedDataException.class);
    }

    @Test
    public void unknownAgeBandRejected() throws Exception {
        List<String> pop = Fixtures.population("T", 10);
        pop.set(2, "T,2-5y,10");
        assertTrue(expectFailure(pack("b", pop, null, null), MalformedDataException.class)
                .getMessage().contains("Unknown age band"));
    }

    @Test
    public void duplicateRowRejected() throws Exception {
        List<String> pop = Fixtures.population("T", 10);
        pop.add("T,0-1y,10");
        expectFailure(pack("d", pop, null, null), MalformedDataException.class);
    }

    @Test
    public void missingBandIsInconsistent() throws Exception {
        List<String> pop = Fixtures.population("T", 10);
        pop.remove(9);
        expectFailure(pack("mb", pop, null, null), InconsistentDataException.class);
    }

    @Test
    public void percentagesMustSumToOneHundred() throws Exception {
        List<String> vac = Fixtures.vaccination("T", "10.0,20.0,60.0,0.0", "0.0,0.0,0.0,100.0");
        assertTrue(expectFailure(pack("s", null, vac, null), MalformedDataException.class)
                .getMessage().contains("sum to 90.00"));
    }

    @Test
    public void percentageAboveOneHundredRejected() throws Exception {
        List<String> vac = Fixtures.vaccination("T", "10.0,20.0,70.0,0.0", "0.0,0.0,0.0,100.0");
        vac.set(1, "T,0-1y,120.0,-20.0,0.0,0.0");
        expectFailure(pack("p", null, vac, null), MalformedDataException.class);
    }

    @Test
    public void naturalImmunityInChildrenRejected() throws Exception {
        List<String> vac = Fixtures.vaccination("T", "10.0,20.0,60.0,10.0", "0.0,0.0,0.0,100.0");
        assertTrue(expectFailure(pack("nat", null, vac, null), MalformedDataException.class)
                .getMessage().contains("natural immunity"));
    }

    @Test
    public void boardsMustAgreeAcrossFiles() throws Exception {
        Path dir = Fixtures.writePack(tmp.newFolder("x").toPath(), Fixtures.population("Alpha UHB", 10),
                Fixtures.vaccination("Beta UHB", "10.0,20.0,70.0,0.0", "0.0,0.0,0.0,100.0"), Fixtures.contacts(1));
        DataPackException e = expectFailure(dir, InconsistentDataException.class);
        assertTrue(e.getMessage().contains("Alpha UHB"));
    }

    @Test
    public void contactMatrixColumnsMustBeInBandOrder() throws Exception {
        List<String> con = Fixtures.contacts(1.0);
        con.set(0, con.get(0).replace("0-1y,2-4y", "2-4y,0-1y"));
        expectFailure(pack("c1", null, null, con), MalformedDataException.class);
    }

    @Test
    public void contactMatrixNeedsNineRows() throws Exception {
        List<String> con = Fixtures.contacts(1.0);
        con.remove(con.size() - 1);
        assertTrue(expectFailure(pack("c2", null, null, con), MalformedDataException.class)
                .getMessage().contains("expected 9 data rows"));
    }

    @Test
    public void negativeContactRateRejected() throws Exception {
        List<String> con = new ArrayList<>(Fixtures.contacts(1.0));
        con.set(3, con.get(3).replaceFirst(",1.0", ",-1.0"));
        expectFailure(pack("c3", null, null, con), MalformedDataException.class);
    }

    @Test
    public void byteOrderMarkAndBlankLinesTolerated() throws Exception {
        Path dir = Fixtures.validPack(tmp.newFolder("bom").toPath());
        List<String> pop = Fixtures.population("Test UHB", 100);
        pop.set(0, "﻿" + pop.get(0));
        pop.add("");
        Files.write(dir.resolve("population.csv"), pop, StandardCharsets.UTF_8);
        assertEquals(900, loader.load(dir).totalPopulation("Test UHB"));
    }

    // ---------------------------------------------------------------- helpers

    private Path pack(String name, List<String> pop, List<String> vac, List<String> con) throws IOException {
        return Fixtures.writePack(tmp.newFolder(name).toPath(),
                pop != null ? pop : Fixtures.population("T", 10),
                vac != null ? vac : Fixtures.vaccination("T", "10.0,20.0,70.0,0.0", "0.0,0.0,0.0,100.0"),
                con != null ? con : Fixtures.contacts(1.0));
    }

    private DataPackException expectFailure(Path dir, Class<? extends DataPackException> type) {
        try {
            loader.load(dir);
            fail("Expected " + type.getSimpleName());
            return null;
        } catch (DataPackException e) {
            assertTrue("Expected " + type.getSimpleName() + " but got " + e, type.isInstance(e));
            return e;
        }
    }
}
