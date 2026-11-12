package simu.model;

import eduni.distributions.ContinuousGenerator;
import simu.framework.EventList;
import simu.framework.IEventType;

/**
 * Station 4 of 4.
 *
 * See issue #13.
 */
public class RecoveryStation extends AbstractStation {

	public RecoveryStation(ContinuousGenerator generator, EventList eventList, IEventType eventTypeScheduled) {
		super(generator, eventList, eventTypeScheduled);
	}

	@Override
	protected void onServiceComplete(Replicator r) {
		throw new UnsupportedOperationException("Not implemented");
	}
}
