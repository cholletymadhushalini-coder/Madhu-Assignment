package measles.model;

/** A person was asked to skip a state, go backwards, or leave RECOVERED. */
public class IllegalTransitionException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public IllegalTransitionException(Person person, DiseaseState target) {
        super("Person " + person.getId() + " cannot move from " + person.getState() + " to " + target);
    }
}
