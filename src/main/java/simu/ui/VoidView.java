package simu.ui;

import javafx.scene.layout.Pane;

/**
 * The "slice of the void" panel: colored shapes sized proportionally to
 * each species' current live count.
 *
 * See issue #22.
 */
public class VoidView extends Pane implements SimulationListener {

    public VoidView() {
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
