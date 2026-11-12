package simu.model;

import simu.framework.IEventType;

/**
 * Event types for the replicator battle simulation.
 *
 * See issue #17.
 */
public enum EventType implements IEventType {
	ARRIVAL,
	SPAWN_DONE,
	MUTATION_DONE,
	ATTACK_DONE,
	RECOVERY_DONE,
	PASSIVE_DEATH
}
