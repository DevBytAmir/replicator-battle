package simu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import simu.framework.Clock;

/**
 * Station 4 of 5. In the RANDOM_CULL and WEAKEST_FIRST_CULL ceiling modes, removes just enough
 * replicators to bring the population back to the carrying capacity: chosen at random, or the
 * lowest {@link ArenaFormula} scores first (ties broken at random). A no-op in every other mode.
 */
public class CullStation implements Station {

    private final ArenaFormula formula;
    private final Random random;
    private EventSink sink = event -> { };

    /**
     * Creates a cull station that ranks replicators with {@code formula}.
     *
     * @param formula the formula that scores a replicator in a fight
     */
    public CullStation(ArenaFormula formula) {
        this(formula, new Random());
    }

    CullStation(ArenaFormula formula, Random random) {
        this.formula = formula;
        this.random = random;
    }

    @Override
    public void setEventSink(EventSink sink) {
        this.sink = sink;
    }

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        SimulationConfig.CeilingMode mode = config.getCeilingMode();
        int excess = population.size() - config.getCarryingCapacity();
        if (excess <= 0 || (mode != SimulationConfig.CeilingMode.RANDOM_CULL
            && mode != SimulationConfig.CeilingMode.WEAKEST_FIRST_CULL)) {
            return population;
        }

        List<Replicator> order = new ArrayList<>(population);
        Collections.shuffle(order, random);
        if (mode == SimulationConfig.CeilingMode.WEAKEST_FIRST_CULL) {
            order.sort(Comparator.comparingDouble(formula::score));
        }

        List<Replicator> culled = order.subList(0, excess);
        for (Replicator r : culled) {
            sink.onEvent(new SimulationEvent(Clock.getInstance().getClock(),
                SimulationEvent.Type.CULL, r.getSpeciesId(), -1, r.getId(), -1));
        }
        population.removeAll(culled);
        return population;
    }
}
