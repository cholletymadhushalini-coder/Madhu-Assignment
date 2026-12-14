package des.kernel;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;

/** The kernel must not depend on, or even mention, the measles domain. */
public class ArchitectureTest {

    private static final Path KERNEL = Path.of("src/main/java/des/kernel");
    private static final String[] FORBIDDEN = {"measles", "infect", "immun", "vaccin", "person", "age", "disease",
        "health", "system.out", "system.err", "javax.swing", "java.awt"};

    @Test
    public void kernelSourcesMentionNoDomainOrInterfaceTerms() throws IOException {
        List<Path> files;
        try (Stream<Path> s = Files.list(KERNEL)) {
            files = s.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
        assertTrue("kernel sources not found", files.size() >= 4);
        for (Path f : files) {
            String code = stripComments(Files.readString(f)).toLowerCase(Locale.ROOT);
            for (String word : FORBIDDEN) {
                if (word.equals("age")) {
                    assertFalse(f + " mentions age", code.matches("(?s).*\\bage\\b.*"));
                } else {
                    assertFalse(f + " mentions '" + word + "'", code.contains(word));
                }
            }
        }
    }

    private static String stripComments(String s) {
        return s.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\n]*", "");
    }
}
