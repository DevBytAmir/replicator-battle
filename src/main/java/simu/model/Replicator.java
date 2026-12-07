package simu.model;

import simu.framework.Clock;

/**
 * A single replicator in the population.
 */
public class Replicator {

    private static int nextId = 0;

    private final int id;
    private int speciesId;
    private int parentSpeciesId;

    /** The specific individual this one was cloned from (Arena avoids pairing a replicator against this). */
    private int parentId;

    private int generation;
    private double birthTime;

    private double reproductionRate;
    private double mutationRate;
    private double deathRate;

    private double attack;
    private double defense;
    private double hp;

    /**
     * Creates a replicator with a fresh id, born at the current simulated time.
     *
     * @param speciesId the species the replicator belongs to
     * @param parentSpeciesId the species the new one mutates from
     * @param parentId the parent id
     * @param generation the generation
     * @param reproductionRate the reproduction rate
     * @param mutationRate the mutation rate
     * @param deathRate the death rate
     * @param attack the attack
     * @param defense the defense
     * @param hp the hp
     */
    public Replicator(int speciesId, int parentSpeciesId, int parentId, int generation,
            double reproductionRate, double mutationRate, double deathRate,
            double attack, double defense, double hp) {
        this.id = nextId++;
        this.speciesId = speciesId;
        this.parentSpeciesId = parentSpeciesId;
        this.parentId = parentId;
        this.generation = generation;
        this.birthTime = Clock.getInstance().getClock();
        this.reproductionRate = reproductionRate;
        this.mutationRate = mutationRate;
        this.deathRate = deathRate;
        this.attack = attack;
        this.defense = defense;
        this.hp = hp;
    }

    private Replicator(EngineState.ReplicatorState s) {
        this.id = s.id();
        this.speciesId = s.speciesId();
        this.parentSpeciesId = s.parentSpeciesId();
        this.parentId = s.parentId();
        this.generation = s.generation();
        this.birthTime = s.birthTime();
        this.reproductionRate = s.reproductionRate();
        this.mutationRate = s.mutationRate();
        this.deathRate = s.deathRate();
        this.attack = s.attack();
        this.defense = s.defense();
        this.hp = s.hp();
    }

    /** Rebuilds a replicator exactly as saved (same id and birth time). */
    static Replicator restore(EngineState.ReplicatorState state) {
        return new Replicator(state);
    }

    EngineState.ReplicatorState toState() {
        return new EngineState.ReplicatorState(id, speciesId, parentSpeciesId, parentId, generation,
            birthTime, reproductionRate, mutationRate, deathRate, attack, defense, hp);
    }

    static int peekNextId() {
        return nextId;
    }

    static void setNextId(int next) {
        nextId = next;
    }

    /**
     * Returns the unique id of this replicator.
     *
     * @return the id
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the species this replicator belongs to.
     *
     * @return the species id
     */
    public int getSpeciesId() {
        return speciesId;
    }

    /**
     * Moves this replicator to another species, as a mutation does.
     *
     * @param speciesId the species
     */
    public void setSpeciesId(int speciesId) {
        this.speciesId = speciesId;
    }

    /**
     * Returns the species of the replicator this one was copied from.
     *
     * @return the parent species id
     */
    public int getParentSpeciesId() {
        return parentSpeciesId;
    }

    /**
     * Sets the species of the replicator this one was copied from.
     *
     * @param parentSpeciesId the species the new one mutates from
     */
    public void setParentSpeciesId(int parentSpeciesId) {
        this.parentSpeciesId = parentSpeciesId;
    }

    /**
     * Returns the id of the replicator this one was copied from, or -1 for the seed.
     *
     * @return the parent id
     */
    public int getParentId() {
        return parentId;
    }

    /**
     * Returns how many copies separate this replicator from the seed.
     *
     * @return the generation
     */
    public int getGeneration() {
        return generation;
    }

    /**
     * Returns the simulated time at which this replicator was born.
     *
     * @return the birth time
     */
    public double getBirthTime() {
        return birthTime;
    }

    /**
     * Returns the chance per tick, as a percentage, that this replicator spawns a copy.
     *
     * @return the reproduction rate
     */
    public double getReproductionRate() {
        return reproductionRate;
    }

    /**
     * Sets the chance per tick, as a percentage, that this replicator spawns a copy.
     *
     * @param reproductionRate the reproduction rate
     */
    public void setReproductionRate(double reproductionRate) {
        this.reproductionRate = reproductionRate;
    }

    /**
     * Returns the chance per tick, as a percentage, that this replicator mutates.
     *
     * @return the mutation rate
     */
    public double getMutationRate() {
        return mutationRate;
    }

    /**
     * Sets the chance per tick, as a percentage, that this replicator mutates.
     *
     * @param mutationRate the mutation rate
     */
    public void setMutationRate(double mutationRate) {
        this.mutationRate = mutationRate;
    }

    /**
     * Returns the chance per tick, as a percentage, that this replicator dies of natural causes.
     *
     * @return the death rate
     */
    public double getDeathRate() {
        return deathRate;
    }

    /**
     * Sets the chance per tick, as a percentage, that this replicator dies of natural causes.
     *
     * @param deathRate the death rate
     */
    public void setDeathRate(double deathRate) {
        this.deathRate = deathRate;
    }

    /**
     * Returns the attack trait, one of the three that make up its strength.
     *
     * @return the attack
     */
    public double getAttack() {
        return attack;
    }

    /**
     * Sets the attack trait.
     *
     * @param attack the attack
     */
    public void setAttack(double attack) {
        this.attack = attack;
    }

    /**
     * Returns the defense trait, one of the three that make up its strength.
     *
     * @return the defense
     */
    public double getDefense() {
        return defense;
    }

    /**
     * Sets the defense trait.
     *
     * @param defense the defense
     */
    public void setDefense(double defense) {
        this.defense = defense;
    }

    /**
     * Returns the HP trait, one of the three that make up its strength.
     *
     * @return the hp
     */
    public double getHp() {
        return hp;
    }

    /**
     * Sets the HP trait.
     *
     * @param hp the hp
     */
    public void setHp(double hp) {
        this.hp = hp;
    }
}
