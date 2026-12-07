package simu.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Singleton holding every tunable simulation parameter.
 */
public final class SimulationConfig {

    /**
     * How a mutating replicator's traits change.
     */
    public enum MutationMode {
        /** One roll decides whether a replicator mutates, and then all of its traits change together. */
        ALL_TOGETHER,
        /** Each trait rolls for mutation on its own. */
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

    /**
     * Returns the single configuration.
     *
     * @return the configuration
     */
    public static SimulationConfig getInstance() {
        if (instance == null) {
            instance = new SimulationConfig();
        }
        return instance;
    }

    /**
     * Returns how a mutating replicator's traits change.
     *
     * @return the mutation mode
     */
    public MutationMode getMutationMode() {
        return mutationMode;
    }

    /**
     * Sets how a mutating replicator's traits change.
     *
     * @param mutationMode the mode
     */
    public void setMutationMode(MutationMode mutationMode) {
        this.mutationMode = mutationMode;
    }

    /**
     * Returns the most a single mutation can change a trait, as a percentage of its value.
     *
     * @return the mutation magnitude cap
     */
    public double getMutationMagnitudeCap() {
        return mutationMagnitudeCap;
    }

    /**
     * Sets the maximum mutation magnitude percentage.
     * Accepted range: 0 to 100.
     *
     * @param mutationMagnitudeCap the largest change, in percent
     */
    public void setMutationMagnitudeCap(double mutationMagnitudeCap) {
        this.mutationMagnitudeCap = Math.max(0.0, Math.min(100.0, mutationMagnitudeCap));
    }

    /**
     * Returns the simulated time between two ticks.
     *
     * @return the tick interval
     */
    public double getTickInterval() {
        return tickInterval;
    }

    /**
     * Sets the simulated time between two ticks.
     *
     * @param tickInterval the simulated time per tick, used to give each row its tick number
     */
    public void setTickInterval(double tickInterval) {
        this.tickInterval = tickInterval;
    }

    /**
     * Returns how many ticks are simulated per real second.
     *
     * @return the simulation speed
     */
    public double getSimulationSpeed() {
        return simulationSpeed;
    }

    /**
     * Values at or below zero are rejected and the speed stays unchanged.
     *
     * @param simulationSpeed ticks per real second
     */
    public void setSimulationSpeed(double simulationSpeed) {
        if (simulationSpeed > 0) {
            this.simulationSpeed = simulationSpeed;
        }
    }

    /**
     * Returns the starting reproduction rate, as a percentage.
     *
     * @return the seed reproduction rate
     */
    public double getSeedReproductionRate() {
        return seedReproductionRate;
    }
    /**
     * Sets the starting reproduction rate, clamped to 0 to 100.
     *
     * @param v the requested value
     */
    public void setSeedReproductionRate(double v) {
        seedReproductionRate = percent(v);
    }

    /**
     * Returns the starting mutation rate, as a percentage.
     *
     * @return the seed mutation rate
     */
    public double getSeedMutationRate() {
        return seedMutationRate;
    }
    /**
     * Sets the starting mutation rate, clamped to 0 to 100.
     *
     * @param v the requested value
     */
    public void setSeedMutationRate(double v) {
        seedMutationRate = percent(v);
    }

    /**
     * Returns the starting death rate, as a percentage.
     *
     * @return the seed death rate
     */
    public double getSeedDeathRate() {
        return seedDeathRate;
    }
    /**
     * Sets the starting death rate, clamped to 0 to 100.
     *
     * @param v the requested value
     */
    public void setSeedDeathRate(double v) {
        seedDeathRate = percent(v);
    }

    /**
     * Returns the attack the seed replicator starts with.
     *
     * @return the seed attack
     */
    public double getSeedAttack() {
        return seedAttack;
    }
    /**
     * Sets the starting attack, floored at 0.
     *
     * @param v the requested value
     */
    public void setSeedAttack(double v) {
        seedAttack = nonNegative(v);
    }

    /**
     * Returns the defense the seed replicator starts with.
     *
     * @return the seed defense
     */
    public double getSeedDefense() {
        return seedDefense;
    }
    /**
     * Sets the starting defense, floored at 0.
     *
     * @param v the requested value
     */
    public void setSeedDefense(double v) {
        seedDefense = nonNegative(v);
    }

    /**
     * Returns the HP the seed replicator starts with.
     *
     * @return the seed hp
     */
    public double getSeedHp() {
        return seedHp;
    }
    /**
     * Sets the starting HP, floored at 0.
     *
     * @param v the requested value
     */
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

    /**
     * Returns the population size the ceiling mode keeps the simulation at or under.
     *
     * @return the carrying capacity
     */
    public int getCarryingCapacity() {
        return carryingCapacity;
    }

    /**
     * Sets the population size the ceiling mode keeps the simulation at or under.
     *
     * @param carryingCapacity the population size to hold
     */
    public void setCarryingCapacity(int carryingCapacity) {
        this.carryingCapacity = carryingCapacity;
    }

    /**
     * Returns how replicators are matched against each other in the Arena.
     *
     * @return the pairing mode
     */
    public PairingMode getPairingMode() {
        return pairingMode;
    }

    /**
     * Sets how replicators are matched against each other in the Arena.
     *
     * @param pairingMode the mode
     */
    public void setPairingMode(PairingMode pairingMode) {
        this.pairingMode = pairingMode;
    }

    /**
     * Returns how the population is kept at the carrying capacity.
     *
     * @return the ceiling mode
     */
    public CeilingMode getCeilingMode() {
        return ceilingMode;
    }

    /**
     * Returns whether and how rarer species are helped to coexist.
     *
     * @return the diversity mode
     */
    public DiversityMode getDiversityMode() {
        return diversityMode;
    }

    /**
     * Sets whether and how rarer species are helped to coexist. Takes effect on the next tick.
     *
     * @param diversityMode the mode
     */
    public void setDiversityMode(DiversityMode diversityMode) {
        this.diversityMode = diversityMode;
    }

    /**
     * Sets how the population is kept at the carrying capacity. Takes effect on the next tick.
     *
     * @param ceilingMode the mode
     */
    public void setCeilingMode(CeilingMode ceilingMode) {
        this.ceilingMode = ceilingMode;
    }

    /**
     * Returns whether a run pauses itself once one species has dominated for a long stretch.
     *
     * @return true if it does
     */
    public boolean isEndOnDominance() {
        return endOnDominance;
    }

    /**
     * Sets whether a run pauses itself once one species has dominated for a long stretch.
     *
     * @param endOnDominance the end on dominance
     */
    public void setEndOnDominance(boolean endOnDominance) {
        this.endOnDominance = endOnDominance;
    }

    /**
     * Returns the tick at which a run ends by itself; 0 means no limit.
     *
     * @return the max ticks
     */
    public int getMaxTicks() {
        return maxTicks;
    }

    /**
     * Negative values are treated as 0 (no limit).
     *
     * @param maxTicks the tick limit
     */
    public void setMaxTicks(int maxTicks) {
        this.maxTicks = Math.max(0, maxTicks);
    }

    /**
     * Returns the soft ceiling for attack, defense and HP; 0 means off.
     *
     * @return the soft ceiling
     */
    public double getSoftCeiling() {
        return softCeiling;
    }

    /**
     * Negative values are treated as 0 (off).
     *
     * @param softCeiling the ceiling
     */
    public void setSoftCeiling(double softCeiling) {
        this.softCeiling = nonNegative(softCeiling);
    }

    /**
     * Returns every setting as numbers, ready to be saved.
     *
     * @return the settings, keyed by name
     */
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

    /**
     * Applies saved settings; keys that are missing leave the current value alone.
     *
     * @param m the m
     */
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
