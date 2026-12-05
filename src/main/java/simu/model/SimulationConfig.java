package simu.model;

import java.util.HashMap;
import java.util.Map;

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
    /** Maximum mutation magnitude as a percentage. Default is 25%. */
    private double mutationMagnitudeCap = 25.0;
    private PairingMode pairingMode = PairingMode.NO_PARENT_CHILD;
    /** Simulated time between two consecutive TICK events. */
    private double tickInterval = 1.0;
    /** Population size above which ArenaStation runs a round of fights. */
    private int carryingCapacity = 100;
    /** Simulated time units advanced per wall-clock second while running. */
    private double simulationSpeed = 10.0;

    // Starting stats for the seed replicator. Rates are percentages in [0, 100].
    private double seedReproductionRate = 1;
    private double seedMutationRate = 0.5;
    private double seedDeathRate = 0.1;
    private double seedAttack = 1;
    private double seedDefense = 1;
    private double seedHp = 1;

    private SimulationConfig() {
        mutationMode = MutationMode.ALL_TOGETHER;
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

    public double getMutationMagnitudeCap() {
        return mutationMagnitudeCap;
    }

    /**
     * Sets the maximum mutation magnitude percentage.
     * Accepted range: 0 to 100.
     */
    public void setMutationMagnitudeCap(double mutationMagnitudeCap) {
        this.mutationMagnitudeCap = Math.max(0.0, Math.min(100.0, mutationMagnitudeCap));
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

    /** Values at or below zero are rejected and the speed stays unchanged. */
    public void setSimulationSpeed(double simulationSpeed) {
        if (simulationSpeed > 0) {
            this.simulationSpeed = simulationSpeed;
        }
    }

    public double getSeedReproductionRate() {
        return seedReproductionRate;
    }
    public void setSeedReproductionRate(double v) {
        seedReproductionRate = percent(v);
    }

    public double getSeedMutationRate() {
        return seedMutationRate;
    }
    public void setSeedMutationRate(double v) {
        seedMutationRate = percent(v);
    }

    public double getSeedDeathRate() {
        return seedDeathRate;
    }
    public void setSeedDeathRate(double v) {
        seedDeathRate = percent(v);
    }

    public double getSeedAttack() {
        return seedAttack;
    }
    public void setSeedAttack(double v) {
        seedAttack = nonNegative(v);
    }

    public double getSeedDefense() {
        return seedDefense;
    }
    public void setSeedDefense(double v) {
        seedDefense = nonNegative(v);
    }

    public double getSeedHp() {
        return seedHp;
    }
    public void setSeedHp(double v) {
        seedHp = nonNegative(v);
    }

    /** Clamps a percentage to [0, 100]. */
    private static double percent(double v) {
        return Math.max(0, Math.min(100, v));
    }

    /** Clamps an unbounded stat to >= 0. */
    private static double nonNegative(double v) {
        return Math.max(0, v);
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

    public Map<String, Double> toMap() {
        Map<String, Double> m = new HashMap<>();
        m.put("tickInterval", tickInterval);
        m.put("mutationMode", (double) mutationMode.ordinal());
        m.put("pairingMode", (double) getPairingMode().ordinal());
        m.put("carryingCapacity", (double) getCarryingCapacity());
        return m;
    }

    public void applyMap(Map<String, Double> m) {
        if (m.containsKey("tickInterval")) {
            tickInterval = m.get("tickInterval");
        }
        if (m.containsKey("mutationMode")) {
            mutationMode = MutationMode.values()[m.get("mutationMode").intValue()];
        }
        if (m.containsKey("pairingMode")) {
            pairingMode = PairingMode.values()[m.get("pairingMode").intValue()];
        }
        if (m.containsKey("carryingCapacity")) {
            carryingCapacity = m.get("carryingCapacity").intValue();
        }
    }

}
