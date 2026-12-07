package simu.data;

import java.util.Map;

/**
 * A saved set of {@code simu.model.SimulationConfig} values, keyed by
 * parameter name.
 */
public final class ConfigSnapshot {

    private final Map<String, Double> values;

    /**
     * Creates a snapshot holding a copy of {@code values}.
     *
     * @param values the settings, keyed by name
     */
    public ConfigSnapshot(Map<String, Double> values) {
        this.values = values;
    }

    /**
     * Returns the saved settings, keyed by name.
     *
     * @return the settings, keyed by name
     */
    public Map<String, Double> getValues() {
        return values;
    }
}
