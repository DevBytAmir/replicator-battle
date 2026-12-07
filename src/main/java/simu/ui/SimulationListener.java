package simu.ui;

import java.util.List;
import java.util.Map;

import simu.model.ReplicatorInfo;
import simu.model.SimulationEvent;
import simu.model.SpeciesStats;

/**
 * Observer interface so {@code SimulationController} can notify views
 * without knowing which views exist. Callbacks run on the controller's UI
 * executor (the JavaFX thread in the app), one at a time.
 */
public interface SimulationListener {
    /**
     * Called with the live count of one species after each slice.
     *
     * @param snapshot the snapshot
     */
    void onSnapshot(SimulationSnapshot snapshot);

    /**
     * A kill, death, mutation or extinction that happened since the last delivery.
     *
     * @param event the event
     */
    default void onEvent(SimulationEvent event) {
    }

    /**
     * Fresh per-species live counts and trait averages, once per slice.
     *
     * @param stats the per-species averages, keyed by species id
     */
    default void onSpeciesStats(Map<Integer, SpeciesStats> stats) {
    }

    /**
     * The living replicators after the latest slice, one entry each. When the population is very large this is
     * an even sample (the same individuals from slice to slice) and {@code total} says how many are alive.
     *
     * @param replicators the living replicators
     * @param total how many replicators are alive in all, which can exceed the list when it was capped
     */
    default void onReplicators(List<ReplicatorInfo> replicators, int total) {
    }

    /** The simulation reached the configured tick limit and paused itself. */
    default void onRunLimitReached() {
    }

    /** Called when the simulation is reset to a fresh run; views should clear any accumulated state. */
    default void onReset() {
    }
}
