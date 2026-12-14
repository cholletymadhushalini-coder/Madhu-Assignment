package measles.study;

/** Progress callback for long studies (used by the GUI's progress bar). */
@FunctionalInterface
public interface StudyListener {

    /** Called on the thread that runs the study, once per finished run, in run order. */
    void runCompleted(int completed, int total, RunResult result);

    StudyListener NONE = (c, t, r) -> { };
}
