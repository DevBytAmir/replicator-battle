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

    /** Rates are percentages, so they stay within [0, 100]. */
    static final double MIN_RATE = 0.0;
    static final double MAX_RATE = 100.0;
    /** Stats have no upper bound, but can never go negative. */
    static final double MIN_STAT = 0.0;

    private final Random random;

    public MutationStation() {
        this(new Random());
    }

    MutationStation(Random random) {
        this.random = random;
    }

    private boolean willMutate(double mutationRate) {
        double roll = random.nextDouble() * 100;
        return mutationRate >= roll;
    }

    /** Shift by a random signed amount of up to 25% of the original value. */
    private double mutate(double originalValue) {
        double percentage = random.nextDouble(25) / 100;
        double change = originalValue * percentage;

        if (random.nextBoolean()) {
            return originalValue + change;
        } else {
            return originalValue - change;
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        boolean together = config.getMutationMode() == SimulationConfig.MutationMode.ALL_TOGETHER;
        for (Replicator replicator : population) {
            double mutationRate = replicator.getMutationRate();
            if (together) {
                mutateTogether(replicator, mutationRate);
            } else {
                mutatePerStat(replicator, mutationRate);
            }
        }
        return population;
    }

    /** Each trait rolls on its own. */
    private void mutatePerStat(Replicator r, double mutationRate) {
        if (willMutate(mutationRate)) {
            r.setMutationRate(clamp(mutate(r.getMutationRate()), MIN_RATE, MAX_RATE));
        }
        if (willMutate(r.getDeathRate())) {
            r.setDeathRate(clamp(mutate(r.getDeathRate()), MIN_RATE, MAX_RATE));
        }
        if (willMutate(r.getReproductionRate())) {
            r.setReproductionRate(clamp(mutate(r.getReproductionRate()), MIN_RATE, MAX_RATE));
        }
        if (willMutate(mutationRate)) {
            r.setAttack(Math.max(MIN_STAT, mutate(r.getAttack())));
        }
        if (willMutate(mutationRate)) {
            r.setDefense(Math.max(MIN_STAT, mutate(r.getDefense())));
        }
        if (willMutate(mutationRate)) {
            r.setHp(Math.max(MIN_STAT, mutate(r.getHp())));
        }
    }

    /** One roll decides, and every trait is scaled by the same signed factor. */
    private void mutateTogether(Replicator r, double mutationRate) {
        if (!willMutate(mutationRate)) {
            return;
        }
        double magnitude = random.nextDouble(25) / 100;
        double factor = random.nextBoolean() ? 1 + magnitude : 1 - magnitude;

        r.setMutationRate(clamp(r.getMutationRate() * factor, MIN_RATE, MAX_RATE));
        r.setDeathRate(clamp(r.getDeathRate() * factor, MIN_RATE, MAX_RATE));
        r.setReproductionRate(clamp(r.getReproductionRate() * factor, MIN_RATE, MAX_RATE));
        r.setAttack(Math.max(MIN_STAT, r.getAttack() * factor));
        r.setDefense(Math.max(MIN_STAT, r.getDefense() * factor));
        r.setHp(Math.max(MIN_STAT, r.getHp() * factor));
    }
}
