package measles.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.Test;

/**
 * Regression test for a fault our own detection test found: with
 * {@code new Random(seed)} and consecutive seeds, the FIRST draw of each run
 * is almost the same, so a 60% event happened in under 5% of runs.
 */
public class RandomDrawsTest {

    private static double shareOfFirstDrawsBelow(double limit, boolean mixed) {
        int below = 0;
        for (long s = 0; s < 4000; s++) {
            Random r = mixed ? RandomDraws.generatorFor(s) : new Random(s);
            if (r.nextDouble() < limit) {
                below++;
            }
        }
        return below / 4000.0;
    }

    @Test
    public void rawConsecutiveSeedsAreBiasedOnTheFirstDraw() {
        assertTrue(shareOfFirstDrawsBelow(0.6, false) < 0.2); // documents the problem
    }

    @Test
    public void scrambledSeedsGiveAFairFirstDraw() {
        assertEquals(0.6, shareOfFirstDrawsBelow(0.6, true), 0.025);
    }

    @Test
    public void sameSeedSameStream() {
        Random a = RandomDraws.generatorFor(2026);
        Random b = RandomDraws.generatorFor(2026);
        for (int i = 0; i < 100; i++) {
            assertEquals(a.nextLong(), b.nextLong());
        }
    }
}
