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

    /** Who ArenaStation is allowed to pair against whom. */
    public enum PairingMode {
        /** Any two replicators can fight, including a parent and its child. */
        ANY,
        /** A replicator never fights its own parent or child. */
        NO_PARENT_CHILD
    }

    private static SimulationConfig instance;
    private MutationMode mutationMode;
    private PairingMode pairingMode = PairingMode.NO_PARENT_CHILD;
    /** Simulated time between two consecutive TICK events. */
    private double tickInterval = 1.0;
    /** Population size above which ArenaStation runs a round of fights. */
    private int carryingCapacity = 100;
    /** Simulated time units advanced per wall-clock second while running. */
    private double simulationSpeed = 10.0;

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

    public double getSimulationSpeed() {
        return simulationSpeed;
    }

    public void setSimulationSpeed(double simulationSpeed) {
        this.simulationSpeed = simulationSpeed;
    }

    public int getCarryingCapacity() {
        return carryingCapacity;
    }

    public void setCarryingCapacity(int carryingCapacity) {
        this.carryingCapacity = carryingCapacity;
    }

    public PairingMode getPairingMode() {
        return pairingMode;
    }

    public void setPairingMode(PairingMode pairingMode) {
        this.pairingMode = pairingMode;
    }
}
