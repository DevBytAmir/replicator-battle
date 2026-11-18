package simu.ui;

/**
 * Observer interface so {@code SimulationController} can notify views
 * without knowing which views exist.
 *
 * See issues #21 and #22.
 */
public interface SimulationListener {
    void onSnapshot(SimulationSnapshot snapshot);
}
