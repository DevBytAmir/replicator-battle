package simu.model;

import java.util.List;
import java.util.Random;

import simu.framework.Clock;

/**
 * Station 1 of 5. Rolls each replicator's mutation rate once per tick (not
 * per trait). On success, shifts traits by a random amount up to a
 * configurable magnitude cap, then clamps to each trait's valid range.
 * Two modes: all traits together, or each trait independently (see
 * {@code SimulationConfig.getMutationMode()}).
 */
public class MutationStation implements Station {

    /** Rates are percentages, so they stay within [0, 100]. */
    static final double MIN_RATE = 0.0;
    static final double MAX_RATE = 100.0;
    /** Stats have no upper bound, but can never go negative. */
    static final double MIN_STAT = 0.0;

    private final Random random;
    private EventSink sink = event -> { };

    /**
     * Creates a mutation station.
     */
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
    private double mutate(double originalValue, double magnitudeCap) {
        double percentage = random.nextDouble() * magnitudeCap / 100.0;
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
    public void setEventSink(EventSink sink) {
        this.sink = sink;
    }

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        double magnitudeCap = config.getMutationMagnitudeCap();
        double softCeiling = config.getSoftCeiling();
        for (Replicator replicator : population) {
            double mutationRate = replicator.getMutationRate();
            boolean changed;
            if (config.getMutationMode()
                == SimulationConfig.MutationMode.ALL_TOGETHER) {
                changed = mutateTogether(replicator, mutationRate, magnitudeCap, softCeiling);
            } else {
                changed = mutatePerStat(replicator, mutationRate, magnitudeCap, softCeiling);
            }
            // A new species is created only if a trait actually changed.
            if (changed) {
                int previousSpeciesId = replicator.getSpeciesId();
                int newSpeciesId = LineageRegistry.getInstance().registerMutation(previousSpeciesId);

                replicator.setParentSpeciesId(previousSpeciesId);
                replicator.setSpeciesId(newSpeciesId);
                sink.onEvent(new SimulationEvent(Clock.getInstance().getClock(),
                    SimulationEvent.Type.MUTATION, newSpeciesId, previousSpeciesId, replicator.getId(), -1));
            }
        }
        return population;
    }

    /** Each trait rolls on its own. */
    private boolean mutatePerStat(Replicator r, double mutationRate, double magnitudeCap, double softCeiling) {
        boolean changed = false;

        if (willMutate(mutationRate)) {
            double oldValue = r.getMutationRate();
            double newValue = clamp(mutate(oldValue, magnitudeCap), MIN_RATE, MAX_RATE);
            r.setMutationRate(newValue);
            changed |= oldValue != newValue;
        }

        if (willMutate(mutationRate)) {
            double oldValue = r.getDeathRate();
            double newValue = clamp(mutate(oldValue, magnitudeCap), MIN_RATE, MAX_RATE);
            r.setDeathRate(newValue);
            changed |= oldValue != newValue;
        }

        if (willMutate(mutationRate)) {
            double oldValue = r.getReproductionRate();
            double newValue = clamp(mutate(oldValue, magnitudeCap), MIN_RATE, MAX_RATE);
            r.setReproductionRate(newValue);
            changed |= oldValue != newValue;
        }

        if (willMutate(mutationRate)) {
            double oldValue = r.getAttack();
            double newValue = mutateStat(oldValue, magnitudeCap, softCeiling);
            r.setAttack(newValue);
            changed |= oldValue != newValue;
        }

        if (willMutate(mutationRate)) {
            double oldValue = r.getDefense();
            double newValue = mutateStat(oldValue, magnitudeCap, softCeiling);
            r.setDefense(newValue);
            changed |= oldValue != newValue;
        }

        if (willMutate(mutationRate)) {
            double oldValue = r.getHp();
            double newValue = mutateStat(oldValue, magnitudeCap, softCeiling);
            r.setHp(newValue);
            changed |= oldValue != newValue;
        }

        return changed;
    }

    /** One roll decides, and every trait is scaled by the same signed factor. */
    private boolean mutateTogether(Replicator r, double mutationRate, double magnitudeCap, double softCeiling) {
        if (!willMutate(mutationRate)) {
            return false;
        }
        boolean changed = false;

        double oldMutationRate = r.getMutationRate();
        double newMutationRate = clamp(mutate(oldMutationRate, magnitudeCap), MIN_RATE, MAX_RATE);
        r.setMutationRate(newMutationRate);
        changed |= oldMutationRate != newMutationRate;

        double oldDeathRate = r.getDeathRate();
        double newDeathRate = clamp(mutate(oldDeathRate, magnitudeCap), MIN_RATE, MAX_RATE);
        r.setDeathRate(newDeathRate);
        changed |= oldDeathRate != newDeathRate;

        double oldReproductionRate = r.getReproductionRate();
        double newReproductionRate = clamp(mutate(oldReproductionRate, magnitudeCap), MIN_RATE, MAX_RATE);
        r.setReproductionRate(newReproductionRate);
        changed |= oldReproductionRate != newReproductionRate;

        double oldAttack = r.getAttack();
        double newAttack = mutateStat(oldAttack, magnitudeCap, softCeiling);
        r.setAttack(newAttack);
        changed |= oldAttack != newAttack;

        double oldDefense = r.getDefense();
        double newDefense = mutateStat(oldDefense, magnitudeCap, softCeiling);
        r.setDefense(newDefense);
        changed |= oldDefense != newDefense;

        double oldHp = r.getHp();
        double newHp = mutateStat(oldHp, magnitudeCap, softCeiling);
        r.setHp(newHp);
        changed |= oldHp != newHp;

        return changed;
    }

    /** Mutates attack, defense or HP: never negative, gains shrink near the ceiling. */
    private double mutateStat(double oldValue, double magnitudeCap, double softCeiling) {
        double newValue = Math.max(MIN_STAT, mutate(oldValue, magnitudeCap));
        return applySoftCeiling(oldValue, newValue, softCeiling);
    }

    static double applySoftCeiling(double oldValue, double newValue, double ceiling) {
        if (ceiling <= 0 || newValue <= oldValue) {
            return newValue;
        }
        double room = Math.max(0, 1 - oldValue / ceiling);
        return oldValue + (newValue - oldValue) * room;
    }
}
