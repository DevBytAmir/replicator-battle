package simu.model;

import java.util.List;
import java.util.Random;

import simu.framework.Clock;

/**
 * Station 5 of 5. Rolls each replicator's death rate, independent of
 * everything else, models old age/instability, not combat. In the
 * DENSITY_DEPENDENT_DEATH ceiling mode the rate grows with crowding until it matches the reproduction rate
 * at capacity.
 */
public class DeathStation implements Station {

    private final Random random;
    private EventSink sink = event -> { };

    /**
     * Creates a death station.
     */
    public DeathStation() {
        this(new Random());
    }

    DeathStation(Random random) {
        this.random = random;
    }

    /**
     * The death rate rises from its own value toward the reproduction rate as crowding goes from 0 to 1, so at
     * capacity births and deaths balance and the population settles there. A replicator that already dies
     * faster than it reproduces is left alone.
     */
    static double effectiveDeathRate(Replicator replicator, double crowding) {
        double death = replicator.getDeathRate();
        double extra = Math.max(0, replicator.getReproductionRate() - death) * crowding;
        return Math.min(100, death + extra);
    }

    private boolean willDie(double deathRate) {
        double roll = random.nextDouble() * 100;
        return deathRate >= roll;
    }

    @Override
    public void setEventSink(EventSink sink) {
        this.sink = sink;
    }

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        boolean density = config.getCeilingMode() == SimulationConfig.CeilingMode.DENSITY_DEPENDENT_DEATH;
        double crowding = density ? (double) population.size() / config.getCarryingCapacity() : 0;
        population.removeIf(replicator -> {
            if (!willDie(effectiveDeathRate(replicator, crowding))) {
                return false;
            }
            sink.onEvent(new SimulationEvent(Clock.getInstance().getClock(),
                SimulationEvent.Type.DEATH, replicator.getSpeciesId(), -1, replicator.getId(), -1));
            return true;
        });
        return population;
    }
}
