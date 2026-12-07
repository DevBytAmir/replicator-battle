package simu.ui;

import simu.model.SimulationEvent;

/** The sentence shown in the event log for each kind of event. */
final class EventText {

    private EventText() {
    }

    static String describe(SimulationEvent e) {
        String actor = "Species " + e.speciesId();
        String other = "Species " + e.otherSpeciesId();
        return switch (e.type()) {
            case KILL -> e.speciesId() == e.otherSpeciesId()
                ? actor + " killed one of its own kind"
                : actor + " killed " + other;
            case CULL -> actor + " was culled for exceeding capacity";
            case WIPE -> actor + " was wiped away by soap";
            case DEATH -> actor + " died of natural causes";
            case MUTATION -> actor + " mutated from " + other;
            case EXTINCTION -> actor + " went extinct";
        };
    }
}
