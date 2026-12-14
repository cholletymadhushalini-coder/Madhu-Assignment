package measles.study;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Hand-worked answers (the same series as the Week 8 workshop). */
public class StatisticsTest {

    private final double[] odd = {2, 4, 4, 5, 9};
    private final double[] even = {9, 2, 4, 5};

    @Test
    public void meanUsesFloatingPoint() {
        assertEquals(4.8, Statistics.mean(odd), 1e-12);
        assertEquals(0.25, Statistics.proportion(1, 4), 1e-12);
    }

    @Test
    public void medianOfOddAndEvenLength() {
        assertEquals(4.0, Statistics.median(odd), 1e-12);
        assertEquals(4.5, Statistics.median(even), 1e-12);
    }

    @Test
    public void medianDoesNotReorderTheInput() {
        Statistics.median(even);
        assertEquals(9.0, even[0], 0);
    }

    @Test
    public void sampleStandardDeviationUsesNMinusOne() {
        assertEquals(Math.sqrt(26.8 / 4), Statistics.sampleSd(odd), 1e-12); // 2.588
        assertEquals(0.0, Statistics.sampleSd(new double[] {7}), 0);
    }

    @Test
    public void minAndMax() {
        assertEquals(2.0, Statistics.min(odd), 0);
        assertEquals(9.0, Statistics.max(odd), 0);
    }

    @Test
    public void wilsonIntervalIsInsideZeroOne() {
        double[] ci = Statistics.wilson95(0, 100);
        assertEquals(0.0, ci[0], 1e-12);
        assertEquals(0.037, ci[1], 0.001);
        double[] half = Statistics.wilson95(50, 100);
        assertEquals(0.404, half[0], 0.001);
        assertEquals(0.596, half[1], 0.001);
    }

    @Test(expected = IllegalArgumentException.class)
    public void emptySampleRejected() {
        Statistics.mean(new double[0]);
    }
}
