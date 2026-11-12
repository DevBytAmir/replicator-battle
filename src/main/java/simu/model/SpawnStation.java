package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.EventList;
import simu.framework.IEventType;

/**
 * Station 1 of 4.
 *
 * See issue #7.
 */
public class SpawnStation extends AbstractStation {

	public SpawnStation(ContinuousGenerator generator, EventList eventList, IEventType eventTypeScheduled) {
		super(generator, eventList, eventTypeScheduled);
	}

	@Override
	protected void onServiceComplete(Replicator r) {
		throw new UnsupportedOperationException("Not implemented");
	}
}
