package measles.model;

import java.util.Random;

/** Sampling helpers. Every method takes the run's injected generator. */
public final class RandomDraws {

    private RandomDraws() {
    }

    /**
     * The generator for one run. Consecutive seeds (base, base+1, ...) give
     * almost identical first draws from java.util.Random, so the seed is first
     * scrambled with the SplitMix64 finaliser. Same seed in, same stream out.
     */
    public static Random generatorFor(long seed) {
        return new Random(mix(seed));
    }

    /** SplitMix64 finaliser (Steele, Lea and Flood, 2014). */
    static long mix(long seed) {
        long z = seed + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /**
     * Poisson-distributed count with the given mean (Knuth's multiplication
     * method, as given in the coding guidance). Fine for the small means
     * (below 10) in the contact matrix.
     */
    public static int poisson(double mean, Random rng) {
        if (mean < 0 || Double.isNaN(mean)) {
            throw new IllegalArgumentException("Poisson mean must be >= 0, was " + mean);
        }
        if (mean == 0) {
            return 0;
        }
        double limit = Math.exp(-mean);
        double product = 1.0;
        int count = 0;
        do {
            count++;
            product *= rng.nextDouble();
        } while (product > limit);
        return count - 1;
    }

    /** True with probability {@code p}. */
    public static boolean bernoulli(double p, Random rng) {
        return rng.nextDouble() < p;
    }
}
