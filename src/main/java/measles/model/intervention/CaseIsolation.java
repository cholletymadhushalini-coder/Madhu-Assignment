package measles.model.intervention;

import measles.model.DiseaseState;
import measles.model.Person;

/**
 * Once a case enters INFECTIOUS_RASH it makes no further transmission contacts.
 * No flag is stored on the person: the state already says everything needed.
 */
public final class CaseIsolation implements Intervention {

    @Override
    public String name() {
        return "Case isolation";
    }

    @Override
    public boolean permitsContact(Person person) {
        return person.getState() != DiseaseState.INFECTIOUS_RASH;
    }
}
