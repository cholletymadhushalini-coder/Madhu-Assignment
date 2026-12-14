package measles.data;

import java.nio.file.Path;

/** A required file does not exist or cannot be read. */
public class MissingDataFileException extends DataPackException {

    private static final long serialVersionUID = 1L;

    public MissingDataFileException(Path file, Throwable cause) {
        super(file, 0, "file not found or not readable (" + file + ")", cause);
    }
}
