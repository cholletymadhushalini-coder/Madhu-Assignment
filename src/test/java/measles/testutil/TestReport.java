package measles.testutil;

import java.util.Map;
import java.util.TreeMap;

import org.junit.runner.Description;
import org.junit.runner.JUnitCore;
import org.junit.runner.Result;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunListener;

/** Runs the given test classes and prints a per-class pass/fail table (evidence for the test plan). */
public final class TestReport {

    public static void main(String[] args) throws ClassNotFoundException {
        Map<String, int[]> perClass = new TreeMap<>();
        JUnitCore core = new JUnitCore();
        core.addListener(new RunListener() {
            @Override
            public void testFinished(Description d) {
                perClass.computeIfAbsent(d.getClassName(), k -> new int[2])[0]++;
            }

            @Override
            public void testFailure(Failure f) {
                perClass.computeIfAbsent(f.getDescription().getClassName(), k -> new int[2])[1]++;
                System.out.println("  FAIL " + f.getDescription().getDisplayName() + ": " + f.getMessage());
            }
        });
        Class<?>[] classes = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            classes[i] = Class.forName(args[i]);
        }
        Result r = core.run(classes);
        System.out.printf("  %-44s %6s %6s%n", "Test class", "Tests", "Failed");
        perClass.forEach((k, v) -> System.out.printf("  %-44s %6d %6d%n", k, v[0], v[1]));
        System.out.printf("  %-44s %6d %6d   (%.1f s)%n", "TOTAL", r.getRunCount(), r.getFailureCount(), r.getRunTime() / 1000.0);
        System.out.println(r.wasSuccessful() ? "  ALL TESTS PASSED" : "  SOME TESTS FAILED");
        System.exit(r.wasSuccessful() ? 0 : 1);
    }
}
