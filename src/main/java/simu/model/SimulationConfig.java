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

    /** How the population is kept near {@code carryingCapacity}. Read every tick, so it can change mid-run. */
    public enum CeilingMode {
        /** Over capacity, everyone is paired off and each fight's loser is removed. Births are unchecked. */
        ARENA_CULLING("Arena fights"),
        /** The reproduction rate shrinks as the population nears capacity, reaching zero at it. */
        REPRODUCTION_THROTTLE("Reproduction throttle"),
        /** Spawning stops at capacity, so the population never exceeds it. */
        HARD_CAP("Hard cap"),
        /** Over capacity, random replicators are removed until the population fits. */
        RANDOM_CULL("Random cull"),
        /** Over capacity, the weakest replicators (by the Arena formula) are removed until it fits. */
        WEAKEST_FIRST_CULL("Weakest-first cull"),
        /** The death rate rises toward the reproduction rate with crowding, so births and deaths balance at capacity. */
        DENSITY_DEPENDENT_DEATH("Density-dependent death");

        private final String label;

        CeilingMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Whether and how rarer species are helped to coexist with the dominant one. Read every tick. */
    public enum DiversityMode {
        /** No help: the strongest lineage tends to take over. */
        OFF("Off"),
        /**
         * In an Arena fight the loser is spared with a probability that falls as its species grows, so a rare
         * species rarely loses a member while a dominant one pays the full price.
         */
        PROTECT_RARE_SPECIES("Protect rare species");

        private final String label;

        DiversityMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static SimulationConfig instance;
    private MutationMode mutationMode;
    /** Maximum mutation magnitude as a percentage. Default is 25%. */
    private double mutationMagnitudeCap = 25.0;
    private PairingMode pairingMode = PairingMode.NO_PARENT_CHILD;
    /** Simulated time between two consecutive TICK events. */
    private double tickInterval = 1.0;
    /** The population size the {@link CeilingMode} works to stay at or under. */
    private int carryingCapacity = 100;
    private CeilingMode ceilingMode = CeilingMode.ARENA_CULLING;
    private DiversityMode diversityMode = DiversityMode.OFF;
    /** Ticks simulated per wall-clock second while running. */
    private double simulationSpeed = 10.0;
    /** Tick at which a running simulation stops by itself; 0 means no limit. */
    private int maxTicks = 0;
    /** Whether a run pauses itself once one species has dominated the population for a long stretch. */
    private boolean endOnDominance = true;

    /** Soft ceiling for attack, defense and HP; 0 means off. */
    private double softCeiling = 0.0;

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

    public CeilingMode getCeilingMode() {
        return ceilingMode;
    }

    public DiversityMode getDiversityMode() {
        return diversityMode;
    }

    public void setDiversityMode(DiversityMode diversityMode) {
        this.diversityMode = diversityMode;
    }

    public void setCeilingMode(CeilingMode ceilingMode) {
        this.ceilingMode = ceilingMode;
    }

    public boolean isEndOnDominance() {
        return endOnDominance;
    }

    public void setEndOnDominance(boolean endOnDominance) {
        this.endOnDominance = endOnDominance;
    }

    public int getMaxTicks() {
        return maxTicks;
    }

    /** Negative values are treated as 0 (no limit). */
    public void setMaxTicks(int maxTicks) {
        this.maxTicks = Math.max(0, maxTicks);
    }

    public double getSoftCeiling() {
        return softCeiling;
    }

    /** Negative values are treated as 0 (off). */
    public void setSoftCeiling(double softCeiling) {
        this.softCeiling = nonNegative(softCeiling);
    }

    public Map<String, Double> toMap() {
        Map<String, Double> m = new HashMap<>();
        m.put("softCeiling", softCeiling);
        m.put("mutationMagnitudeCap", mutationMagnitudeCap);
        m.put("tickInterval", tickInterval);
        m.put("mutationMode", (double) mutationMode.ordinal());
        m.put("pairingMode", (double) getPairingMode().ordinal());
        m.put("carryingCapacity", (double) getCarryingCapacity());
        m.put("ceilingMode", (double) ceilingMode.ordinal());
        m.put("diversityMode", (double) diversityMode.ordinal());
        m.put("maxTicks", (double) maxTicks);
        m.put("endOnDominance", endOnDominance ? 1.0 : 0.0);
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
        if (m.containsKey("endOnDominance")) {
            endOnDominance = m.get("endOnDominance") != 0.0;
        }
        if (m.containsKey("maxTicks")) {
            maxTicks = Math.max(0, m.get("maxTicks").intValue());
        }
        if (m.containsKey("ceilingMode")) {
            ceilingMode = CeilingMode.values()[m.get("ceilingMode").intValue()];
        }
        if (m.containsKey("mutationMagnitudeCap")) {
            setMutationMagnitudeCap(m.get("mutationMagnitudeCap"));
        }
        if (m.containsKey("diversityMode")) {
            DiversityMode[] modes = DiversityMode.values();
            int index = m.get("diversityMode").intValue();
            diversityMode = modes[Math.max(0, Math.min(modes.length - 1, index))];
        }
        if (m.containsKey("softCeiling")) {
            setSoftCeiling(m.get("softCeiling"));
        }
    }

}
