package measles.model.events;

import des.kernel.Event;
import measles.model.OutbreakModel;
import measles.model.Person;

/**
 * Base of every measles event (Command pattern): it binds a person and a day
 * to the model method that carries out the action.
 */
public abstract class DiseaseEvent extends Event {

    /** State changes run before contacts on the same day, so isolation starts on time. */
    public static final int RANK_STATE_CHANGE = 0;
    public static final int RANK_CONTACT = 1;

    protected final OutbreakModel model;
    protected final Person person;

    protected DiseaseEvent(int day, int rank, OutbreakModel model, Person person) {
        super(day, rank);
        if (model == null || person == null) {
            throw new IllegalArgumentException("model and person are required");
        }
        this.model = model;
        this.person = person;
    }

    public Person getPerson() {
        return person;
    }

    public int getDay() {
        return (int) getTime();
    }
}
