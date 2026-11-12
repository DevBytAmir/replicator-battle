package simu.model;

/**
 * Singleton holding every tunable simulation parameter.
 *
 * See issue #15.
 */
public final class SimulationConfig {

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
