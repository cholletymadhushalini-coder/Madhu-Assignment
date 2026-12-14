package measles.ui.cli;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * A parsed command line: one command word and a set of {@code --name value}
 * options. Values are converted on request, with a clear message on failure.
 */
public final class CommandLine {

    /** Options that take no value. */
    static final Set<String> FLAGS = Set.of("help", "curve", "quiet");

    /** Every option the program understands. */
    static final Set<String> KNOWN = Set.of("data", "board", "runs", "seed", "p", "set", "isolation", "catch-up",
            "coverage", "fully-susceptible", "threads", "from", "to", "step", "out", "help", "curve", "quiet");

    private final String command;
    private final Map<String, String> options;

    private CommandLine(String command, Map<String, String> options) {
        this.command = command;
        this.options = Collections.unmodifiableMap(options);
    }

    public static CommandLine parse(String[] args) throws UsageException {
        if (args == null || args.length == 0) {
            return new CommandLine("help", new LinkedHashMap<>());
        }
        int i = 0;
        String command = "help";
        if (!args[0].startsWith("--")) {
            command = args[0].toLowerCase();
            i = 1;
        }
        Map<String, String> opts = new LinkedHashMap<>();
        for (; i < args.length; i++) {
            String a = args[i];
            if (!a.startsWith("--") || a.length() == 2) {
                throw new UsageException("Unexpected argument '" + a + "'. Options start with --");
            }
            String name = a.substring(2);
            String value = null;
            int eq = name.indexOf('=');
            if (eq >= 0) {
                value = name.substring(eq + 1);
                name = name.substring(0, eq);
            }
            name = name.toLowerCase();
            if (!KNOWN.contains(name)) {
                throw new UsageException("Unknown option --" + name + ". Run 'help' for the list of options");
            }
            if (FLAGS.contains(name)) {
                value = value == null ? "true" : value;
            } else if (value == null) {
                if (i + 1 >= args.length) {
                    throw new UsageException("Option --" + name + " needs a value");
                }
                value = args[++i];
            }
            if (opts.put(name, value) != null) {
                throw new UsageException("Option --" + name + " was given twice");
            }
        }
        return new CommandLine(command, opts);
    }

    public String command() {
        return command;
    }

    public boolean has(String name) {
        return options.containsKey(name);
    }

    public String text(String name, String fallback) {
        return options.getOrDefault(name, fallback);
    }

    public int integer(String name, int fallback) throws UsageException {
        String v = options.get(name);
        if (v == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new UsageException("--" + name + " must be a whole number, was '" + v + "'");
        }
    }

    public long longValue(String name, long fallback) throws UsageException {
        String v = options.get(name);
        if (v == null) {
            return fallback;
        }
        try {
            return Long.parseLong(v.trim());
        } catch (NumberFormatException e) {
            throw new UsageException("--" + name + " must be a whole number, was '" + v + "'");
        }
    }

    public double decimal(String name, double fallback) throws UsageException {
        String v = options.get(name);
        if (v == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            throw new UsageException("--" + name + " must be a number, was '" + v + "'");
        }
    }

    /** Accepts on/off, true/false, yes/no, 1/0. */
    public boolean onOff(String name, boolean fallback) throws UsageException {
        String v = options.get(name);
        if (v == null) {
            return fallback;
        }
        switch (v.trim().toLowerCase()) {
            case "on": case "true": case "yes": case "1":
                return true;
            case "off": case "false": case "no": case "0":
                return false;
            default:
                throw new UsageException("--" + name + " must be on or off, was '" + v + "'");
        }
    }
}
