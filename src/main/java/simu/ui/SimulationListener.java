package simu.ui;

import java.util.Map;

import simu.model.SimulationEvent;
import simu.model.SpeciesStats;

/**
 * Observer interface so {@code SimulationController} can notify views
 * without knowing which views exist. Callbacks run on the controller's UI
 * executor (the JavaFX thread in the app), one at a time.
 *
 * See issues #21 and #22.
 */
public interface SimulationListener {
    void onSnapshot(SimulationSnapshot snapshot);

    /** A kill, death, mutation or extinction that happened since the last delivery. */
    default void onEvent(SimulationEvent event) {
    }

    /** Fresh per-species live counts and trait averages, once per slice. */
    default void onSpeciesStats(Map<Integer, SpeciesStats> stats) {
    }

    /** The simulation reached the configured tick limit and paused itself. */
    default void onRunLimitReached() {
    }

    /** Called when the simulation is reset to a fresh run; views should clear any accumulated state. */
    default void onReset() {
    }
}
