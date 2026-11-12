package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.EventList;
import simu.framework.IEventType;

/**
 * Shared base for all 4 {@link Station}s.
 *
 * See issue #6.
 */
public abstract class AbstractStation implements Station {

	protected final ContinuousGenerator generator;
	protected final EventList eventList;
	protected final IEventType eventTypeScheduled;

	protected AbstractStation(ContinuousGenerator generator, EventList eventList, IEventType eventTypeScheduled) {
		this.generator = generator;
		this.eventList = eventList;
		this.eventTypeScheduled = eventTypeScheduled;
	}

	@Override
	public void addQueue(Replicator r) {
		throw new UnsupportedOperationException("Not implemented");
	}

	@Override
	public Replicator removeQueue() {
		throw new UnsupportedOperationException("Not implemented");
	}

	@Override
	public void beginService() {
		throw new UnsupportedOperationException("Not implemented");
	}

	@Override
	public boolean isReserved() {
		throw new UnsupportedOperationException("Not implemented");
	}

	@Override
	public boolean isOnQueue() {
		throw new UnsupportedOperationException("Not implemented");
	}

	protected abstract void onServiceComplete(Replicator r);
}
