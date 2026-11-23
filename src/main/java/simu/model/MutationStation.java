package simu.model;

import java.util.List;
import java.util.Random;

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

    private final Random random = new Random();

    private boolean willMutate(double mutationRate) {
        double roll = random.nextDouble() * 100;
        return mutationRate >= roll;
    }

    private double mutate(double originalValue) {
        double percentage = random.nextDouble(25) / 100;
        double change = originalValue * percentage;

        if (random.nextBoolean()) {
            return originalValue + change;
        } else {
            return originalValue - change;
        }
    }

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        for (int i = 0; i < population.size(); i++) {
            Replicator replicator = population.get(i);

            if (willMutate(replicator.getMutationRate())) {
                replicator.setMutationRate(mutate(replicator.getMutationRate()));
            }
            if (willMutate(replicator.getDeathRate())) {
                replicator.setDeathRate(mutate(replicator.getDeathRate()));
            }
            if (willMutate(replicator.getReproductionRate())) {
                replicator.setReproductionRate(mutate(replicator.getReproductionRate()));
            }
            if (willMutate(replicator.getMutationRate())) {
                replicator.setAttack(mutate(replicator.getAttack()));
            }
            if (willMutate(replicator.getMutationRate())) {
                replicator.setDefense(mutate(replicator.getDefense()));
            }
            if (willMutate(replicator.getMutationRate())) {
                replicator.setHp(mutate(replicator.getHp()));
            }
        }
        return population;
    }
}
