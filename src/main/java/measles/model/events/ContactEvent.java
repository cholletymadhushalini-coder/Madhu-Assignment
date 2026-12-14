package measles.model.events;

import des.kernel.Simulation;
import measles.model.OutbreakModel;
import measles.model.Person;

/** One day of transmission contacts for an infectious person. */
public final class ContactEvent extends DiseaseEvent {

    public ContactEvent(int day, OutbreakModel model, Person person) {
        super(day, RANK_CONTACT, model, person);
    }

    @Override
    protected void execute(Simulation simulation) {
        model.makeContacts(person, getDay());
    }
}
