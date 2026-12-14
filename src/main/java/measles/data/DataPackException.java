package measles.data;

import java.nio.file.Path;

/**
 * Base type for every problem with the input files. Checked, because a bad file
 * is an expected situation that the caller must deal with.
 */
public class DataPackException extends Exception {

    private static final long serialVersionUID = 1L;
    private final transient Path file;
    private final int line;

    public DataPackException(Path file, int line, String message) {
        super(format(file, line, message));
        this.file = file;
        this.line = line;
    }

    public DataPackException(Path file, int line, String message, Throwable cause) {
        super(format(file, line, message), cause);
        this.file = file;
        this.line = line;
    }

    private static String format(Path file, int line, String message) {
        String where = file == null ? "data pack" : file.getFileName().toString();
        return line > 0 ? where + ", line " + line + ": " + message : where + ": " + message;
    }

    /** @return the file at fault, or {@code null} for a cross-file problem */
    public Path getFile() {
        return file;
    }

    /** @return the 1-based line number, or 0 if the problem is not on one line */
    public int getLine() {
        return line;
    }
}
