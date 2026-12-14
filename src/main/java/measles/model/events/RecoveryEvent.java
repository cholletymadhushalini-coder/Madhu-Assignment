package measles.model.events;

import des.kernel.Simulation;
import measles.model.OutbreakModel;
import measles.model.Person;

/** INFECTIOUS_RASH to RECOVERED, 4 days after the rash. */
public final class RecoveryEvent extends DiseaseEvent {

    public RecoveryEvent(int day, OutbreakModel model, Person person) {
        super(day, RANK_STATE_CHANGE, model, person);
    }

    @Override
    protected void execute(Simulation simulation) {
        model.recover(person, getDay());
    }
}
