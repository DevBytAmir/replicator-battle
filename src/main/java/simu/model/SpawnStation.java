package simu.model;

import java.util.List;
import java.util.Random;
import java.util.ArrayList;
/**
 * Station 2 of 4. Rolls each replicator's reproduction rate. On success,
 * clones it with its current (post-mutation) traits. Reproduction is fully
 * decoupled from combat, any replicator can reproduce regardless of
 * whether it ever fights. A clone is eligible for this same tick's Arena
 * and Death, no grace period.
 * See issue #7.
 */
public class SpawnStation implements Station {

    private final Random random;

    public SpawnStation() {
        this(new Random());
    }

    // random
    SpawnStation(Random random) {
        this.random = random;
    }
    // roll
    private boolean willReproduce(double reproductionRate) {
        double roll = random.nextDouble() * 100;
        return reproductionRate >= roll;
    }
    //clone
    private Replicator cloneReplicator(Replicator parent) {
        return new Replicator(
            parent.getSpeciesId(),
            parent.getParentSpeciesId(),
            parent.getId(),
            parent.getGeneration() + 1,
            parent.getReproductionRate(),
            parent.getMutationRate(),
            parent.getDeathRate(),
            parent.getAttack(),
            parent.getDefense(),
            parent.getHp()
        );
    }

    @Override
    public List<Replicator> process(
        List<Replicator> population,
        SimulationConfig config) {

        // clones array
        List<Replicator> clones = new ArrayList<>();

        // process the population
        for (Replicator replicator : population) {
            if (willReproduce(replicator.getReproductionRate())) {
                clones.add(cloneReplicator(replicator));
            }
        }

        population.addAll(clones);
        return population;
    }
}
