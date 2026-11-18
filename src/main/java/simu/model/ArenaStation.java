package simu.model;

import java.util.List;

/**
 * Station 3 of 4. A no-op unless population exceeds carrying capacity. When
 * over capacity, shuffles the whole population and pairs it up at random
 * (never a replicator against its own {@code parentId}), one leftover (if
 * the count is odd) survives untouched. Each pair resolves via
 * {@link ArenaFormula}, the loser is removed. One round per tick, not a
 * repeat-until-under-capacity loop, the engine's normal tick cadence
 * provides the repetition: a severe overshoot crashes the population over
 * several ticks rather than trimming back to exactly the cap in one step.
 *
 * See issue #10.
 */
public class ArenaStation implements Station {

    private final ArenaFormula formula;

    public ArenaStation(ArenaFormula formula) {
        this.formula = formula;
    }

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
