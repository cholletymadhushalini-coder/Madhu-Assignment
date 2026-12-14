package measles.data;

import java.nio.file.Path;

/** Each file is well formed, but the files do not agree with each other. */
public class InconsistentDataException extends DataPackException {

    private static final long serialVersionUID = 1L;

    public InconsistentDataException(Path file, String message) {
        super(file, 0, message);
    }
}
