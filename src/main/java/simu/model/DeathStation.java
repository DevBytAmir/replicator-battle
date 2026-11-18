package simu.model;

import java.util.List;

/**
 * Station 4 of 4. Rolls each replicator's death rate, independent of
 * everything else, models old age/instability, not combat.
 *
 * See issue #14.
 */
public class DeathStation implements Station {

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
