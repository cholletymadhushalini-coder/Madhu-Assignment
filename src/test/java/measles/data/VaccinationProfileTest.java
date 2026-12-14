package measles.data;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import measles.model.ImmunitySource;

public class VaccinationProfileTest {

    private final VaccinationProfile p = VaccinationProfile.fromPercentages(10, 20, 30, 40);

    @Test
    public void cumulativeThresholdsInOrderNoneOneTwoNatural() {
        assertEquals(ImmunitySource.NONE, p.draw(0.0));
        assertEquals(ImmunitySource.NONE, p.draw(0.0999));
        assertEquals(ImmunitySource.ONE_DOSE, p.draw(0.10));
        assertEquals(ImmunitySource.ONE_DOSE, p.draw(0.2999));
        assertEquals(ImmunitySource.TWO_DOSE, p.draw(0.3001)); // 0.1 + 0.2 is 0.30000000000000004 in binary
        assertEquals(ImmunitySource.TWO_DOSE, p.draw(0.5999));
        assertEquals(ImmunitySource.NATURAL, p.draw(0.6001));
        assertEquals(ImmunitySource.NATURAL, p.draw(0.99999));
    }

    @Test
    public void percentagesAreDividedByOneHundred() {
        assertEquals(0.2, p.proportion(ImmunitySource.ONE_DOSE), 1e-12);
    }

    @Test(expected = IllegalArgumentException.class)
    public void proportionsMustSumToOne() {
        new VaccinationProfile(0.5, 0.5, 0.5, 0);
    }

    @Test
    public void topOfRangeFallsBackToLastNonZeroSource() {
        VaccinationProfile young = VaccinationProfile.fromPercentages(5, 7, 88, 0);
        assertEquals(ImmunitySource.TWO_DOSE, young.draw(0.9999999));
    }
}
