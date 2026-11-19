package simu.model;

import java.util.List;

/**
 * Station 2 of 4. Rolls each replicator's reproduction rate. On success,
 * clones it with its current (post-mutation) traits. Reproduction is fully
 * decoupled from combat, any replicator can reproduce regardless of
 * whether it ever fights. A clone is eligible for this same tick's Arena
 * and Death, no grace period.
 *
 * See issue #7.
 */
public class SpawnStation implements Station {

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
