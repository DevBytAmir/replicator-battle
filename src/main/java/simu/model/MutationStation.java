package simu.model;

import java.util.List;

/**
 * Station 1 of 4. Rolls each replicator's mutation rate once per tick (not
 * per trait). On success, shifts traits by a random amount up to a
 * configurable magnitude cap, then clamps to each trait's valid range.
 * Two modes: all traits together, or each trait independently (see
 * {@code SimulationConfig.getMutationMode()}).
 *
 * See issue #8.
 */
public class MutationStation implements Station {

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
