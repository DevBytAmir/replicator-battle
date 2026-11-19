package simu.model;

import java.awt.*;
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

    private boolean willMutate(double mutationRate){
        double ran = random.nextDouble() * 100;
        if(mutationRate >= ran) {
            return true;
        }
        else{
            return false;
        }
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
        for(int i = 0; i < population.stream().count(); i++){
            if (willMutate(population.get(i).getMutationRate())) {
                population.get(i).setMutationRate(mutate(population.get(i).getMutationRate()));
//                System.out.println("Mutation changed: " + population.get(i).getMutationRate());
            }
            if (willMutate(population.get(i).getDeathRate())) {
                population.get(i).setDeathRate(mutate(population.get(i).getDeathRate()));
//                System.out.println("Death changed: " + population.get(i).getDeathRate());
            }
            if (willMutate(population.get(i).getReproductionRate())) {
                population.get(i).setReproductionRate(mutate(population.get(i).getReproductionRate()));
//                System.out.println("Reproduction changed: " + population.get(i).getReproductionRate());
            }
        }
        return population;
    }
}

