
package simu.model;

/**
 * A single replicator moving through the simulation's 4 stations.
 *
 * See issue #5.
 */

import simu.framework.Clock;

public class Replicator {

	private static int nextId = 0;

	private final int id;
	private final int speciesId;
	private final int parentSpeciesId;
	private final int generation;
	private final double birthTime;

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
		this.id = nextId++;
		this.speciesId = this.id;
		this.parentSpeciesId = -1;
		this.generation = 0;
		this.birthTime = Clock.getInstance().getClock();

		SimulationConfig config = SimulationConfig.getInstance();


		/* dependent on simulationConfig*/

		this.deathRate = config.getDeathRate();
		this.replicationRate = config.getReplicationRate();
		this.mutationRate = config.getMutationRate();
		this.attackPower = config.getAttackPower();
		this.defenseRate = config.getDefenseRate();
		this.armor = config.getArmor();
		this.maxHp = config.getMaxHp();
		this.regenRate = config.getRegenRate();
		this.camouflage = config.getCamouflage();

		this.currentHp = this.maxHp;
	}

	public Replicator(
			int speciesId,
			int parentSpeciesId,
			int generation,
			double deathRate,
			double replicationRate,
			double mutationRate,
			double attackPower,
			double defenseRate,
			double armor,
			double maxHp,
			double regenRate,
			double camouflage) {

		this.id = nextId++;
		this.speciesId = speciesId;
		this.parentSpeciesId = parentSpeciesId;
		this.generation = generation;
		this.birthTime = Clock.getInstance().getClock();

		this.deathRate = deathRate;
		this.replicationRate = replicationRate;
		this.mutationRate = mutationRate;
		this.attackPower = attackPower;
		this.defenseRate = defenseRate;
		this.armor = armor;
		this.maxHp = maxHp;
		this.regenRate = regenRate;
		this.camouflage = camouflage;

		this.currentHp = this.maxHp;
	}

	public int getId() {
		return id;
	}

	public int getSpeciesId() {
		return speciesId;
	}

	public int getParentSpeciesId() {
		return parentSpeciesId;
	}

	public int getGeneration() {
		return generation;
	}

	public double getBirthTime() {
		return birthTime;
	}

	public double getDeathRate() {
		return deathRate;
	}

	public double getReplicationRate() {
		return replicationRate;
	}

	public double getMutationRate() {
		return mutationRate;
	}

	public double getAttackPower() {
		return attackPower;
	}

	public double getDefenseRate() {
		return defenseRate;
	}

	public double getArmor() {
		return armor;
	}

	public double getMaxHp() {
		return maxHp;
	}

	public double getRegenRate() {
		return regenRate;
	}

	public double getCamouflage() {
		return camouflage;
	}

	public double getCurrentHp() {
		return currentHp;
	}

	public void setCurrentHp(double currentHp) {
		this.currentHp = currentHp;
	}

	public void setDeathRate(double deathRate) {
		this.deathRate = deathRate;
	}

	public void setReplicationRate(double replicationRate) {
		this.replicationRate = replicationRate;
	}

	public void setMutationRate(double mutationRate) {
		this.mutationRate = mutationRate;
	}

	public void setAttackPower(double attackPower) {
		this.attackPower = attackPower;
	}

	public void setDefenseRate(double defenseRate) {
		this.defenseRate = defenseRate;
	}

	public void setArmor(double armor) {
		this.armor = armor;
	}

	public void setMaxHp(double maxHp) {
		this.maxHp = maxHp;
	}

	public void setRegenRate(double regenRate) {
		this.regenRate = regenRate;
	}

	public void setCamouflage(double camouflage) {
		this.camouflage = camouflage;
	}
}
