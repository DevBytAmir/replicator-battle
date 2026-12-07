package simu.data;

import java.util.List;

import simu.model.EngineState;

/**
 * External data repository for the simulation: persists population
 * history per run, and the last-used configuration so it survives
 * between launches.
 */
public interface SimulationRepository {

    /**
     * Saves a run's samples under {@code runId}.
     *
     * @param runId the run's identifier
     * @param samples the samples to write
     */
    void saveRun(String runId, List<PopulationSample> samples);

    /**
     * Adds samples to the end of a run, creating the run if it doesn't exist yet. Lets a long run be written in
     * pieces instead of held in memory until it ends.
     *
     * @param runId the run's identifier
     * @param samples the samples to add
     */
    void appendRunSamples(String runId, List<PopulationSample> samples);

    /**
     * Removes a run and its samples; does nothing if there is no such run.
     *
     * @param runId the run's identifier
     */
    void deleteRun(String runId);

    /**
     * Returns the ids of the saved runs.
     *
     * @return the run ids
     */
    List<String> listRunIds();

    /**
     * Returns the samples of a saved run.
     *
     * @param runId the run's identifier
     * @return the samples, or an empty list if there is no such run
     */
    List<PopulationSample> loadRun(String runId);

    /**
     * Saves the settings, so they are restored on the next launch.
     *
     * @param config the current settings
     */
    void saveLastConfig(ConfigSnapshot config);

    /**
     * Returns the last saved settings, or null if there are none.
     *
     * @return the settings, or null
     */
    ConfigSnapshot loadLastConfig();

    /**
     * Saves a full, resumable simulation state under {@code name}, replacing any state with that name.
     *
     * @param name the name to save the state under, replacing any state with that name
     * @param state the state to save
     */
    void saveState(String name, EngineState state);

    /**
     * Names of saved states, newest first.
     *
     * @return the names, newest first
     */
    List<String> listStateNames();

    /**
     * The state saved under {@code name}, or null if there is none.
     *
     * @param name the name the state was saved under
     * @return the state, or null
     */
    EngineState loadState(String name);
}
