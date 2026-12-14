package measles.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Random;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import measles.data.AgeBand;
import measles.data.DataPack;
import measles.data.DataPackLoader;
import measles.testutil.Fixtures;

public class ImmunityAssignerTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private DataPack bigPack() throws Exception {
        Path dir = Fixtures.writePack(tmp.newFolder().toPath(), Fixtures.population("T", 40000),
                Fixtures.vaccination("T", "10.0,30.0,60.0,0.0", "5.0,0.0,0.0,95.0"), Fixtures.contacts(1));
        return new DataPackLoader().load(dir);
    }

    @Test
    public void sourcesFollowTheVaccinationProportions() throws Exception {
        DataPack d = bigPack();
        Population pop = Population.build(d, "T");
        new ImmunityAssigner(EffectivenessSet.A, false).assign(pop, d, new Random(7));
        EnumMap<ImmunitySource, Integer> c = new EnumMap<>(ImmunitySource.class);
        for (Person p : pop.band(AgeBand.AGE_5_15)) {
            c.merge(p.getSource(), 1, Integer::sum);
        }
        assertEquals(0.10, c.get(ImmunitySource.NONE) / 40000.0, 0.01);
        assertEquals(0.30, c.get(ImmunitySource.ONE_DOSE) / 40000.0, 0.01);
        assertEquals(0.60, c.get(ImmunitySource.TWO_DOSE) / 40000.0, 0.01);
        assertEquals(null, c.get(ImmunitySource.NATURAL));
    }

    @Test
    public void immunityConferredAtTheStatedEffectiveness() throws Exception {
        DataPack d = bigPack();
        for (EffectivenessSet set : EffectivenessSet.values()) {
            Population pop = Population.build(d, "T");
            new ImmunityAssigner(set, false).assign(pop, d, new Random(11));
            int[] one = new int[2];
            int[] two = new int[2];
            int[] none = new int[2];
            for (Person p : pop.people()) {
                if (p.getBand().mayHaveNaturalImmunity()) {
                    continue;
                }
                int[] t = switch (p.getSource()) {
                    case ONE_DOSE -> one;
                    case TWO_DOSE -> two;
                    default -> none;
                };
                t[0]++;
                if (!p.isSusceptible()) {
                    t[1]++;
                }
            }
            assertEquals(set + " one dose", set.effectiveness(ImmunitySource.ONE_DOSE, AgeBand.AGE_5_15),
                    (double) one[1] / one[0], 0.01);
            assertEquals(set + " two doses", set.effectiveness(ImmunitySource.TWO_DOSE, AgeBand.AGE_5_15),
                    (double) two[1] / two[0], 0.01);
            assertEquals(0, none[1]);
        }
    }

    @Test
    public void naturalImmunityDependsOnBand() throws Exception {
        DataPack d = bigPack();
        Population pop = Population.build(d, "T");
        new ImmunityAssigner(EffectivenessSet.A, false).assign(pop, d, new Random(5));
        assertEquals(0.90, immuneShareOfNatural(pop, AgeBand.AGE_30_44), 0.01);
        assertEquals(0.99, immuneShareOfNatural(pop, AgeBand.AGE_65_PLUS), 0.01);
    }

    private static double immuneShareOfNatural(Population pop, AgeBand band) {
        int n = 0;
        int immune = 0;
        for (Person p : pop.band(band)) {
            if (p.getSource() == ImmunitySource.NATURAL) {
                n++;
                if (!p.isSusceptible()) {
                    immune++;
                }
            }
        }
        return (double) immune / n;
    }

    @Test
    public void fullySusceptibleModeGivesEveryoneNone() throws Exception {
        DataPack d = bigPack();
        Population pop = Population.build(d, "T");
        new ImmunityAssigner(EffectivenessSet.A, true).assign(pop, d, new Random(1));
        assertEquals(pop.size(), pop.countSusceptible());
        assertTrue(pop.people().stream().allMatch(p -> p.getSource() == ImmunitySource.NONE));
    }

    @Test
    public void sameSeedSameAssignment() throws Exception {
        DataPack d = bigPack();
        Population a = Population.build(d, "T");
        Population b = Population.build(d, "T");
        new ImmunityAssigner(EffectivenessSet.B, false).assign(a, d, new Random(99));
        new ImmunityAssigner(EffectivenessSet.B, false).assign(b, d, new Random(99));
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i).getState(), b.get(i).getState());
        }
    }

    @Test
    public void effectivenessTablesMatchTheBrief() {
        assertEquals(0.947, EffectivenessSet.A.effectiveness(ImmunitySource.ONE_DOSE, AgeBand.AGE_2_4), 0);
        assertEquals(0.995, EffectivenessSet.A.effectiveness(ImmunitySource.TWO_DOSE, AgeBand.AGE_2_4), 0);
        assertEquals(0.920, EffectivenessSet.B.effectiveness(ImmunitySource.ONE_DOSE, AgeBand.AGE_2_4), 0);
        assertEquals(0.941, EffectivenessSet.B.effectiveness(ImmunitySource.TWO_DOSE, AgeBand.AGE_2_4), 0);
        assertEquals(0.0, EffectivenessSet.B.effectiveness(ImmunitySource.NONE, AgeBand.AGE_2_4), 0);
        assertEquals(0.90, EffectivenessSet.B.effectiveness(ImmunitySource.NATURAL, AgeBand.AGE_45_56), 0);
        assertEquals(0.99, EffectivenessSet.B.effectiveness(ImmunitySource.NATURAL, AgeBand.AGE_57_64), 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void naturalImmunityUndefinedForChildren() {
        EffectivenessSet.A.effectiveness(ImmunitySource.NATURAL, AgeBand.AGE_5_15);
    }

    @Test(expected = IllegalArgumentException.class)
    public void unknownSetRejected() {
        EffectivenessSet.parse("C");
    }
}
