package simu.data;

import java.util.Map;

/**
 * A saved set of {@code simu.model.SimulationConfig} values, keyed by
 * parameter name.
 *
 * See issue #27.
 */
public final class ConfigSnapshot {

    private final Map<String, Double> values;

    public ConfigSnapshot(Map<String, Double> values) {
        this.values = values;
    }

    public Map<String, Double> getValues() {
        return values;
    }
}
