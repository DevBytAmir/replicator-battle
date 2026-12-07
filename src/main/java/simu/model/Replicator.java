package simu.model;

import simu.framework.Clock;

/**
 * A single replicator in the population.
 *
 * See issue #5.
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

    public int getId() {
        return id;
    }

    public int getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(int speciesId) {
        this.speciesId = speciesId;
    }

    public int getParentSpeciesId() {
        return parentSpeciesId;
    }

    public void setParentSpeciesId(int parentSpeciesId) {
        this.parentSpeciesId = parentSpeciesId;
    }

    public int getParentId() {
        return parentId;
    }

    public int getGeneration() {
        return generation;
    }

    public double getBirthTime() {
        return birthTime;
    }

    public double getReproductionRate() {
        return reproductionRate;
    }

    public void setReproductionRate(double reproductionRate) {
        this.reproductionRate = reproductionRate;
    }

    public double getMutationRate() {
        return mutationRate;
    }

    public void setMutationRate(double mutationRate) {
        this.mutationRate = mutationRate;
    }

    public double getDeathRate() {
        return deathRate;
    }

    public void setDeathRate(double deathRate) {
        this.deathRate = deathRate;
    }

    public double getAttack() {
        return attack;
    }

    public void setAttack(double attack) {
        this.attack = attack;
    }

    public double getDefense() {
        return defense;
    }

    public void setDefense(double defense) {
        this.defense = defense;
    }

    public double getHp() {
        return hp;
    }

    public void setHp(double hp) {
        this.hp = hp;
    }
}
