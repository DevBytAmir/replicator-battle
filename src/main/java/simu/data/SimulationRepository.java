package simu.data;

import java.util.List;

/**
 * External data repository for the simulation: persists population
 * history per run, and the last-used configuration so it survives
 * between launches.
 *
 * See issue #27.
 */
public interface SimulationRepository {

    void saveRun(String runId, List<PopulationSample> samples);

    List<String> listRunIds();

    List<PopulationSample> loadRun(String runId);

    void saveLastConfig(ConfigSnapshot config);

    ConfigSnapshot loadLastConfig();
}
