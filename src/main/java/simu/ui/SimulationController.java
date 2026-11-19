package simu.ui;

import simu.model.MyEngine;
import java.util.ArrayList;
import java.util.List;

/**
 * Bridges {@code MyEngine} (background thread) and the JavaFX views.
 *
 * See issue #25.
 */
public class SimulationController {

    private final MyEngine engine;
    private final List<SimulationListener> listeners = new ArrayList<>();

    public SimulationController(MyEngine engine) {
        this.engine = engine;
    }

    public void addListener(SimulationListener listener) {
        listeners.add(listener);
    }

    public void start() {
        throw new UnsupportedOperationException("Not implemented");
    }

    public void pause() {
        throw new UnsupportedOperationException("Not implemented");
    }

    public void resume() {
        throw new UnsupportedOperationException("Not implemented");
    }

    public void stop() {
        throw new UnsupportedOperationException("Not implemented");
    }

    public void step() {
        throw new UnsupportedOperationException("Not implemented");
    }
}
