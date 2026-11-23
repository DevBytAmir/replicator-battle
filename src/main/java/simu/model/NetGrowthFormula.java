package simu.model;

/**
 * Default {@link ArenaFormula}: a replicator's score is its net growth rate,
 * {@code reproductionRate - deathRate}. A replicator that reproduces faster
 * than it dies out scores higher and wins the fight.
 *
 * See issue #30.
 */
public class NetGrowthFormula implements ArenaFormula {

    @Override
    public double score(Replicator replicator) {
        return replicator.getReproductionRate() - replicator.getDeathRate();
    }
}
