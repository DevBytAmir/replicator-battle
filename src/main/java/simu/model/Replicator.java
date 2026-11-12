package simu.model;

/**
 * A single replicator moving through the simulation's 4 stations.
 *
 * See issue #5.
 */
public class Replicator {

	private final int id;
	private int speciesId;
	private int parentSpeciesId;
	private int generation;
	private double birthTime;

	private double deathRate;
	private double replicationRate;
	private double mutationRate;
	private double attackPower;
	private double defenseRate;
	private double armor;
	private double maxHp;
	private double regenRate;
	private double camouflage;

	private double currentHp;

	public Replicator() {
		throw new UnsupportedOperationException("Not implemented");
	}
}
