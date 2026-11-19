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

    public Replicator(int speciesId, int parentSpeciesId, int parentId, int generation,
            double reproductionRate, double mutationRate, double deathRate) {
        this.id = nextId++;
        this.speciesId = speciesId;
        this.parentSpeciesId = parentSpeciesId;
        this.parentId = parentId;
        this.generation = generation;
        this.birthTime = Clock.getInstance().getClock();
        this.reproductionRate = reproductionRate;
        this.mutationRate = mutationRate;
        this.deathRate = deathRate;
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
}
