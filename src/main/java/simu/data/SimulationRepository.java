package simu.data;

import java.util.List;

import simu.model.EngineState;

/**
 * External data repository for the simulation: persists population
 * history per run, and the last-used configuration so it survives
 * between launches.
 *
 * See issue #27.
 */
public interface SimulationRepository {

    void saveRun(String runId, List<PopulationSample> samples);

    /**
     * Adds samples to the end of a run, creating the run if it doesn't exist yet. Lets a long run be written in
     * pieces instead of held in memory until it ends.
     */
    void appendRunSamples(String runId, List<PopulationSample> samples);

    /** Removes a run and its samples; does nothing if there is no such run. */
    void deleteRun(String runId);

    List<String> listRunIds();

    List<PopulationSample> loadRun(String runId);

    void saveLastConfig(ConfigSnapshot config);

    ConfigSnapshot loadLastConfig();

    /** Saves a full, resumable simulation state under {@code name}, replacing any state with that name. */
    void saveState(String name, EngineState state);

    /** Names of saved states, newest first. */
    List<String> listStateNames();

    /** The state saved under {@code name}, or null if there is none. */
    EngineState loadState(String name);
}
