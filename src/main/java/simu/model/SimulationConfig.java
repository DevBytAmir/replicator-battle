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

    private SimulationConfig() {
        throw new UnsupportedOperationException("Not implemented");
    }

    public static SimulationConfig getInstance() {
        if (instance == null) {
            instance = new SimulationConfig();
        }
        return instance;
    }
}
