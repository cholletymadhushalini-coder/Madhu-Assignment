package measles.study;

import java.util.Arrays;
import java.util.Collection;

/**
 * Descriptive statistics over a sample. Everything is done in double precision;
 * the median sorts a copy; the standard deviation uses n - 1 in two passes.
 */
public final class Statistics {

    /** z for a two-sided 95% interval. */
    public static final double Z95 = 1.959964;

    private Statistics() {
    }

    public static double[] toArray(Collection<? extends Number> values) {
        double[] a = new double[values.size()];
        int i = 0;
        for (Number n : values) {
            a[i++] = n.doubleValue();
        }
        return a;
    }

    public static double mean(double[] x) {
        requireData(x);
        double sum = 0;
        for (double v : x) {
            sum += v;
        }
        return sum / x.length;
    }

    public static double median(double[] x) {
        requireData(x);
        double[] s = x.clone();
        Arrays.sort(s);
        int n = s.length;
        return n % 2 == 1 ? s[n / 2] : (s[n / 2 - 1] + s[n / 2]) / 2.0;
    }

    /** Sample standard deviation (n - 1); 0 for a single value. */
    public static double sampleSd(double[] x) {
        requireData(x);
        if (x.length < 2) {
            return 0.0;
        }
        double m = mean(x);
        double ss = 0;
        for (double v : x) {
            ss += (v - m) * (v - m);
        }
        return Math.sqrt(ss / (x.length - 1));
    }

    public static double min(double[] x) {
        requireData(x);
        return Arrays.stream(x).min().getAsDouble();
    }

    public static double max(double[] x) {
        requireData(x);
        return Arrays.stream(x).max().getAsDouble();
    }

    public static double proportion(int count, int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("n must be positive");
        }
        return (double) count / n;
    }

    /** Wilson score 95% interval for a proportion; returns {lower, upper}. */
    public static double[] wilson95(int successes, int n) {
        if (n <= 0 || successes < 0 || successes > n) {
            throw new IllegalArgumentException("Need 0 <= successes <= n and n > 0");
        }
        double p = (double) successes / n;
        double z2 = Z95 * Z95;
        double centre = (p + z2 / (2.0 * n)) / (1 + z2 / n);
        double half = Z95 * Math.sqrt(p * (1 - p) / n + z2 / (4.0 * n * n)) / (1 + z2 / n);
        return new double[] {Math.max(0, centre - half), Math.min(1, centre + half)};
    }

    private static void requireData(double[] x) {
        if (x == null || x.length == 0) {
            throw new IllegalArgumentException("Statistics need at least one value");
        }
    }
}
