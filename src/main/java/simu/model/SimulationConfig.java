package simu.model;

/**
 * Singleton holding every tunable simulation parameter.
 *
 * See issue #15.
 */
public final class SimulationConfig {

    public enum MutationMode {
        ALL_TOGETHER,
        PER_STAT_INDEPENDENT
    }

    private static SimulationConfig instance;
    private MutationMode mutationMode;
    /** Simulated time between two consecutive TICK events. */
    private double tickInterval = 1.0;
    /** Population size above which ArenaStation runs a round of fights. */
    private int carryingCapacity = 100;

    private SimulationConfig() {
        mutationMode = MutationMode.PER_STAT_INDEPENDENT;
    }

    public static SimulationConfig getInstance() {
        if (instance == null) {
            instance = new SimulationConfig();
        }
        return instance;
    }

    public MutationMode getMutationMode() {
        return mutationMode;
    }

    public void setMutationMode(MutationMode mutationMode) {
        this.mutationMode = mutationMode;
    }

    public double getTickInterval() {
        return tickInterval;
    }

    public void setTickInterval(double tickInterval) {
        this.tickInterval = tickInterval;
    }

    public int getCarryingCapacity() {
        return carryingCapacity;
    }

    public void setCarryingCapacity(int carryingCapacity) {
        this.carryingCapacity = carryingCapacity;
    }
}
