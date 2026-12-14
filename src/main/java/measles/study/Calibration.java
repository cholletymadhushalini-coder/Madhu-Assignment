package measles.study;

import java.util.ArrayList;
import java.util.List;

import measles.data.DataPack;

/**
 * A systematic hand search for p: evaluate the transmission check at each value
 * in a grid and keep the one whose realised R is closest to the target.
 */
public final class Calibration {

    private final TransmissionCheck check;

    public Calibration(DataPack data) {
        this.check = new TransmissionCheck(data);
    }

    public List<TransmissionCheck.Result> sweep(RunConfig base, double from, double to, double step,
                                                StudyListener listener)
            throws InterruptedException, InvalidConfigurationException {
        if (step <= 0 || from <= 0 || to < from || to > 1) {
            throw new InvalidConfigurationException("p range must satisfy 0 < from <= to <= 1 and step > 0");
        }
        List<TransmissionCheck.Result> rows = new ArrayList<>();
        int steps = (int) Math.round((to - from) / step);
        for (int i = 0; i <= steps; i++) {
            double p = Math.round((from + i * step) * 10000.0) / 10000.0;
            rows.add(check.run(base.withTransmissionProbability(p), listener));
        }
        return rows;
    }

    /** @return the row whose mean R is nearest the target */
    public static TransmissionCheck.Result closest(List<TransmissionCheck.Result> rows) {
        TransmissionCheck.Result best = null;
        for (TransmissionCheck.Result r : rows) {
            if (best == null || Math.abs(r.getMeanR() - TransmissionCheck.TARGET_R)
                    < Math.abs(best.getMeanR() - TransmissionCheck.TARGET_R)) {
                best = r;
            }
        }
        return best;
    }
}
