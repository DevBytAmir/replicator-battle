package simu.model;

import java.util.List;
import java.util.Random;

import simu.framework.Clock;

/**
 * Station 5 of 5. Rolls each replicator's death rate, independent of
 * everything else, models old age/instability, not combat. In the
 * DENSITY_DEPENDENT_DEATH ceiling mode the rate grows with crowding.
 *
 * See issue #14.
 */
public class DeathStation implements Station {

    private final Random random;
    private EventSink sink = event -> { };

    public DeathStation() {
        this(new Random());
    }

    DeathStation(Random random) {
        this.random = random;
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
        double crowding = config.getCeilingMode() == SimulationConfig.CeilingMode.DENSITY_DEPENDENT_DEATH
            ? (double) population.size() / config.getCarryingCapacity()
            : 0;
        population.removeIf(replicator -> {
            if (!willDie(Math.min(100, replicator.getDeathRate() * (1 + crowding)))) {
                return false;
            }
            sink.onEvent(new SimulationEvent(Clock.getInstance().getClock(),
                SimulationEvent.Type.DEATH, replicator.getSpeciesId(), -1, replicator.getId(), -1));
            return true;
        });
        return population;
    }
}
