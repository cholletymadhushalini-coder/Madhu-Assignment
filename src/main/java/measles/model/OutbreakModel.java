package measles.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import des.kernel.Simulation;
import measles.data.AgeBand;
import measles.data.ContactMatrix;
import measles.model.events.ContactEvent;
import measles.model.events.InfectiousOnsetEvent;
import measles.model.events.RashOnsetEvent;
import measles.model.events.RecoveryEvent;
import measles.model.intervention.Intervention;

/**
 * The receiver of all domain events for one run. It owns the rules of the
 * disease (what happens on exposure, onset, rash, recovery and contact) and
 * uses the kernel only to schedule. It never prints or draws.
 */
public final class OutbreakModel {

    private final Simulation simulation;
    private final Population population;
    private final ContactMatrix contacts;
    private final DiseaseParameters parameters;
    private final List<Intervention> interventions;
    private final Random rng;
    private final List<OutbreakObserver> observers = new ArrayList<>();

    public OutbreakModel(Simulation simulation, Population population, ContactMatrix contacts,
                         DiseaseParameters parameters, List<Intervention> interventions, Random rng) {
        if (simulation == null || population == null || contacts == null || parameters == null || rng == null) {
            throw new IllegalArgumentException("All collaborators are required");
        }
        this.simulation = simulation;
        this.population = population;
        this.contacts = contacts;
        this.parameters = parameters;
        this.interventions = List.copyOf(interventions == null ? List.of() : interventions);
        this.rng = rng;
    }

    public void addObserver(OutbreakObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    /** Step 3: introduce the index case as EXPOSED on {@code day}. */
    public void seed(Person person, int day) {
        if (!person.isSusceptible()) {
            throw new IllegalStateException("The seed must be susceptible: " + person);
        }
        expose(person, null, day);
    }

    /** Step 4: on exposure, schedule the rest of the illness at once. */
    public void expose(Person person, Person infector, int day) {
        person.expose(day, infector);
        for (OutbreakObserver o : observers) {
            o.onExposed(person, infector, day);
        }
        int onset = day + parameters.latentDays();
        int rash = onset + parameters.preRashDays();
        int recovery = rash + parameters.rashDays();
        simulation.schedule(new InfectiousOnsetEvent(onset, this, person));
        simulation.schedule(new RashOnsetEvent(rash, this, person));
        simulation.schedule(new RecoveryEvent(recovery, this, person));
    }

    /** EXPOSED to INFECTIOUS_PRERASH; schedule one contact event per infectious day. */
    public void becomeInfectious(Person person, int day) {
        changeState(person, DiseaseState.INFECTIOUS_PRERASH, day);
        for (int d = 0; d < parameters.infectiousDays(); d++) {
            simulation.schedule(new ContactEvent(day + d, this, person));
        }
    }

    /** INFECTIOUS_PRERASH to INFECTIOUS_RASH, then one detection draw. */
    public void rashOnset(Person person, int day) {
        changeState(person, DiseaseState.INFECTIOUS_RASH, day);
        if (RandomDraws.bernoulli(parameters.detectionProbability(), rng)) {
            person.markDetected();
            for (OutbreakObserver o : observers) {
                o.onDetected(person, day);
            }
        }
    }

    public void recover(Person person, int day) {
        changeState(person, DiseaseState.RECOVERED, day);
    }

    /**
     * Step 5: one day of contacts for an infectious person. For each band draw a
     * Poisson number of contacts, pick each uniformly from the band, and transmit
     * with probability p if the contact is susceptible. Self or non-susceptible
     * picks are skipped, never redrawn.
     */
    public void makeContacts(Person person, int day) {
        if (!person.getState().isInfectious()) {
            return;
        }
        for (Intervention i : interventions) {
            if (!i.permitsContact(person)) {
                return;
            }
        }
        AgeBand from = person.getBand();
        for (AgeBand to : AgeBand.values()) {
            int n = RandomDraws.poisson(contacts.rate(from, to), rng);
            for (int k = 0; k < n; k++) {
                Person other = population.randomMember(to, rng);
                if (other == null || other == person || !other.isSusceptible()) {
                    continue;
                }
                if (RandomDraws.bernoulli(parameters.transmissionProbability(), rng)) {
                    expose(other, person, day);
                }
            }
        }
    }

    private void changeState(Person person, DiseaseState state, int day) {
        person.moveTo(state);
        for (OutbreakObserver o : observers) {
            o.onStateChanged(person, state, day);
        }
    }

    public Population getPopulation() {
        return population;
    }

    public DiseaseParameters getParameters() {
        return parameters;
    }
}
