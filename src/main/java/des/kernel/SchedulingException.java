package des.kernel;

/** Thrown when an event is scheduled in the past or the clock is misused. */
public class SchedulingException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SchedulingException(String message) {
        super(message);
    }
}
