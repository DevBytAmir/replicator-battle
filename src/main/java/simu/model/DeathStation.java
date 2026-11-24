package simu.model;

import java.awt.*;
import java.util.List;
import java.util.Random;

/**
 * Station 4 of 4. Rolls each replicator's death rate, independent of
 * everything else, models old age/instability, not combat.
 *
 * See issue #14.
 */
public class DeathStation implements Station {

    private final Random random = new Random();

    private boolean willDie(double deathRate) {
        double roll = random.nextDouble() * 100;
        return deathRate >= roll;
    }

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        for (int i = 0; i < population.stream().count(); i++) {
            if (willDie(population.get(i).getDeathRate())) {
                System.out.println("Death");
                population.remove(i);
            }
        }
            return population;
    }
}
