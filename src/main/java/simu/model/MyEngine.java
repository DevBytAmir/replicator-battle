package simu.model;

import simu.framework.Engine;
import simu.framework.Event;

/**
 * Owns the seed population and an ordered list of {@link Station}s. Each
 * tick runs the whole population through the pipeline once, in order.
 *
 * See issues #16 and #17.
 */
public class MyEngine extends Engine {

    public MyEngine() {
    }

    @Override
    protected void initialize() {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    protected void runEvent(Event t) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    protected void tryCEvents() {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    protected void results() {
        throw new UnsupportedOperationException("Not implemented");
    }
}
