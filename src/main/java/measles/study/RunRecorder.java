package measles.study;

import java.util.EnumMap;

import measles.data.AgeBand;
import measles.model.OutbreakObserver;
import measles.model.Person;

/**
 * Observer that records the two facts everything else is derived from: the day
 * each person became EXPOSED and their band. Detected cases are kept separately.
 */
public final class RunRecorder implements OutbreakObserver {

    private final int[] newCases;
    private final int[] detected;
    private final EnumMap<AgeBand, Integer> byBand = new EnumMap<>(AgeBand.class);
    private int seedId = -1;
    private int directBySeed;
    private int total;
    private int lastDay = -1;

    public RunRecorder(int maxDays) {
        newCases = new int[maxDays + 1];
        detected = new int[maxDays + 1];
        for (AgeBand b : AgeBand.values()) {
            byBand.put(b, 0);
        }
    }

    @Override
    public void onExposed(Person person, Person infector, int day) {
        if (infector == null) {
            seedId = person.getId();
        } else if (infector.getId() == seedId) {
            directBySeed++;
        }
        if (day < newCases.length) {
            newCases[day]++;
        }
        byBand.merge(person.getBand(), 1, Integer::sum);
        total++;
        lastDay = Math.max(lastDay, day);
    }

    @Override
    public void onDetected(Person person, int day) {
        if (day < detected.length) {
            detected[day]++;
        }
    }

    public int[] newCasesPerDay() { return newCases.clone(); }
    public int[] detectedPerDay() { return detected.clone(); }
    public EnumMap<AgeBand, Integer> casesByBand() { return new EnumMap<>(byBand); }
    public int getTotal() { return total; }
    public int getDirectBySeed() { return directBySeed; }
    public int getLastDay() { return lastDay; }
}
