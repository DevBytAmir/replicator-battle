package simu.model;

import java.util.List;
import java.util.Random;
import java.util.ArrayList;
import java.util.Collections;
/**
 * Station 2 of 5. Rolls each replicator's reproduction rate. On success,
 * clones it with its current (post-mutation) traits. Reproduction is fully
 * decoupled from combat, any replicator can reproduce regardless of
 * whether it ever fights. A clone is eligible for this same tick's Arena
 * and Death, no grace period.
 */
public class SpawnStation implements Station {

    private final Random random;

    /**
     * Creates a spawn station.
     */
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

        SimulationConfig.CeilingMode mode = config.getCeilingMode();
        double headroom = Math.max(0, 1.0 - (double) population.size() / config.getCarryingCapacity());

        List<Replicator> clones = new ArrayList<>();
        for (Replicator replicator : population) {
            double rate = mode == SimulationConfig.CeilingMode.REPRODUCTION_THROTTLE
                ? replicator.getReproductionRate() * headroom
                : replicator.getReproductionRate();
            if (willReproduce(rate)) {
                clones.add(cloneReplicator(replicator));
            }
        }

        if (mode == SimulationConfig.CeilingMode.HARD_CAP) {
            int room = Math.max(0, config.getCarryingCapacity() - population.size());
            if (clones.size() > room) {
                Collections.shuffle(clones, random);
                clones = new ArrayList<>(clones.subList(0, room));
            }
        }

        population.addAll(clones);
        return population;
    }
}
