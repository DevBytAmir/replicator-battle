package simu.model;

/**
 * Central registry of every heritable trait. Adding a trait means adding
 * one entry here; Mutation, the UI sliders, and persistence all iterate
 * over whatever traits exist rather than referencing named fields.
 *
 * See issue #5.
 */
public enum TraitType {
    REPRODUCTION_RATE(true),
    MUTATION_RATE(true),
    DEATH_RATE(true);

    private final boolean probability;

    TraitType(boolean probability) {
        this.probability = probability;
    }

    /** Probability traits are clamped to [0,1] and never user-configurable. */
    public boolean isProbability() {
        return probability;
    }
}
