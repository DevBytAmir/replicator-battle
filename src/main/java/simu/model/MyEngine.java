package simu.model;

import simu.framework.Engine;
import simu.framework.Event;

/**
 * Main simulator engine: owns the 4 stations and implements the 3-phase
 * loop's abstract hooks.
 *
 * See issues #16, #17, and #18.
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
