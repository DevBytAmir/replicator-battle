package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.EventList;
import simu.framework.IEventType;

/**
 * Station 3 of 4.
 *
 * See issues #10, #11, and #12.
 */
public class ArenaStation extends AbstractStation {

	public ArenaStation(ContinuousGenerator generator, EventList eventList, IEventType eventTypeScheduled) {
		super(generator, eventList, eventTypeScheduled);
	}

	@Override
	protected void onServiceComplete(Replicator r) {
		throw new UnsupportedOperationException("Not implemented");
	}
}
