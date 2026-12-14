package measles.model.events;

import des.kernel.Simulation;
import measles.model.OutbreakModel;
import measles.model.Person;

/** EXPOSED to INFECTIOUS_PRERASH, 10 days after exposure. */
public final class InfectiousOnsetEvent extends DiseaseEvent {

    public InfectiousOnsetEvent(int day, OutbreakModel model, Person person) {
        super(day, RANK_STATE_CHANGE, model, person);
    }

    @Override
    protected void execute(Simulation simulation) {
        model.becomeInfectious(person, getDay());
    }
}
