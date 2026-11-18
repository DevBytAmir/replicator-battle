package simu.model;

import java.util.Map;

/**
 * A single replicator in the population.
 *
 * See issue #5.
 */
public class Replicator {

    private final int id;
    private int speciesId;
    private int parentSpeciesId;

    /** The specific individual this one was cloned from (Arena avoids pairing a replicator against this). */
    private int parentId;

    private int generation;
    private double birthTime;

    private Map<TraitType, Double> traits;

    public Replicator() {
        throw new UnsupportedOperationException("Not implemented");
    }
}
