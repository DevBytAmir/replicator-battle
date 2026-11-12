package simu.model;

/**
 * Common contract for the 4 stations in this simulation
 * (SpawnStation, MutationStation, ArenaStation, RecoveryStation).
 *
 * See issue #6.
 */
public interface Station {

	void addQueue(Replicator r);

	Replicator removeQueue();

	void beginService();

	boolean isReserved();

	boolean isOnQueue();
}
