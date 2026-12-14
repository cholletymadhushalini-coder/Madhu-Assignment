package measles.data;

import java.nio.file.Path;

/** A file exists but a line in it is not in the expected format. */
public class MalformedDataException extends DataPackException {

    private static final long serialVersionUID = 1L;

    public MalformedDataException(Path file, int line, String message) {
        super(file, line, message);
    }

    public MalformedDataException(Path file, int line, String message, Throwable cause) {
        super(file, line, message, cause);
    }
}
