package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.EventList;
import simu.framework.IEventType;

/**
 * Station 2 of 4.
 *
 * See issue #8.
 */
public class MutationStation extends AbstractStation {

	public MutationStation(ContinuousGenerator generator, EventList eventList, IEventType eventTypeScheduled) {
		super(generator, eventList, eventTypeScheduled);
	}

	@Override
	protected void onServiceComplete(Replicator r) {
		throw new UnsupportedOperationException("Not implemented");
	}
}
