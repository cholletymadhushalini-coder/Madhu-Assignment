package measles.model.events;

import des.kernel.Simulation;
import measles.model.OutbreakModel;
import measles.model.Person;

/** INFECTIOUS_PRERASH to INFECTIOUS_RASH, 4 days after onset; detection is drawn here. */
public final class RashOnsetEvent extends DiseaseEvent {

    public RashOnsetEvent(int day, OutbreakModel model, Person person) {
        super(day, RANK_STATE_CHANGE, model, person);
    }

    @Override
    protected void execute(Simulation simulation) {
        model.rashOnset(person, getDay());
    }
}
