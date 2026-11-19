package simu.data;

import java.util.List;

/**
 * {@link SimulationRepository} backed by an embedded SQLite database
 * (via {@code org.xerial:sqlite-jdbc}): a single file, no server, works
 * the same on every machine.
 *
 * See issue #29.
 */
public class SqliteSimulationRepository implements SimulationRepository {

    public SqliteSimulationRepository(String databaseFilePath) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public void saveRun(String runId, List<PopulationSample> samples) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public List<String> listRunIds() {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public List<PopulationSample> loadRun(String runId) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public void saveLastConfig(ConfigSnapshot config) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public ConfigSnapshot loadLastConfig() {
        throw new UnsupportedOperationException("Not implemented");
    }
}
