package simu.model;

import java.util.List;
import java.util.Random;

/**
 * Station 4 of 4. Rolls each replicator's death rate, independent of
 * everything else, models old age/instability, not combat.
 *
 * See issue #14.
 */
public class DeathStation implements Station {

    private final Random random;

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
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        population.removeIf(replicator -> willDie(replicator.getDeathRate()));
        return population;
    }
}
