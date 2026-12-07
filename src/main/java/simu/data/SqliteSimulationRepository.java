package simu.data;

import java.util.List;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import simu.model.EngineState;


/**
 * {@link SimulationRepository} backed by an embedded SQLite database
 * (via {@code org.xerial:sqlite-jdbc}): a single file, no server, works
 * the same on every machine.
 */
public class SqliteSimulationRepository implements SimulationRepository, AutoCloseable {
    private final Connection connection;

    /**
     * Opens, and if need be creates, the database file.
     *
     * @param databaseFilePath the path of the SQLite file
     */
    public SqliteSimulationRepository(String databaseFilePath) {
        Connection conn = null;
        try {
            conn = DriverManager.getConnection("jdbc:sqlite:" + databaseFilePath);
            try (Statement statement = conn.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS runs (
                        run_id TEXT PRIMARY KEY
                    )
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS run_samples (
                        run_id TEXT NOT NULL,
                        sample_index INTEGER NOT NULL,
                        time REAL NOT NULL,
                        species_id INTEGER NOT NULL,
                        live_count INTEGER NOT NULL,
                        PRIMARY KEY (run_id, sample_index),
                        FOREIGN KEY (run_id)
                            REFERENCES runs(run_id)
                            ON DELETE CASCADE
                    )
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS last_config (
                        config_key TEXT PRIMARY KEY,
                        config_value REAL NOT NULL
                    )
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS saved_states (
                        name TEXT PRIMARY KEY,
                        saved_at INTEGER NOT NULL,
                        clock REAL NOT NULL,
                        next_replicator_id INTEGER NOT NULL,
                        next_species_id INTEGER NOT NULL
                    )
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS saved_replicators (
                        state_name TEXT NOT NULL,
                        id INTEGER NOT NULL,
                        species_id INTEGER NOT NULL,
                        parent_species_id INTEGER NOT NULL,
                        parent_id INTEGER NOT NULL,
                        generation INTEGER NOT NULL,
                        birth_time REAL NOT NULL,
                        reproduction_rate REAL NOT NULL,
                        mutation_rate REAL NOT NULL,
                        death_rate REAL NOT NULL,
                        attack REAL NOT NULL,
                        defense REAL NOT NULL,
                        hp REAL NOT NULL,
                        FOREIGN KEY (state_name) REFERENCES saved_states(name) ON DELETE CASCADE
                    )
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS saved_species (
                        state_name TEXT NOT NULL,
                        species_id INTEGER NOT NULL,
                        parent_species_id INTEGER NOT NULL,
                        color TEXT NOT NULL,
                        FOREIGN KEY (state_name) REFERENCES saved_states(name) ON DELETE CASCADE
                    )
                    """);
            }
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException closeException) {
                    e.addSuppressed(closeException);
                }
            }
            throw new IllegalStateException("Could not open SQLite database", e);
        }
        connection = conn;
    }

    @Override
    public void saveRun(String runId, List<PopulationSample> samples) {
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM runs WHERE run_id = ?")) {
                delete.setString(1, runId);
                delete.executeUpdate();
            }

            try (PreparedStatement insertRun = connection.prepareStatement(
                "INSERT INTO runs (run_id) VALUES (?)")) {
                insertRun.setString(1, runId);
                insertRun.executeUpdate();
            }

            try (PreparedStatement insertSample = connection.prepareStatement("""
                    INSERT INTO run_samples
                    (run_id, sample_index, time, species_id, live_count)
                    VALUES (?, ?, ?, ?, ?)
                    """)) {

                for (int i = 0; i < samples.size(); i++) {
                    PopulationSample sample = samples.get(i);
                    insertSample.setString(1, runId);
                    insertSample.setInt(2, i);
                    insertSample.setDouble(3, sample.getTime());
                    insertSample.setInt(4, sample.getSpeciesId());
                    insertSample.setInt(5, sample.getLiveCount());
                    insertSample.addBatch();
                }
                insertSample.executeBatch();
            }

            connection.commit();
        } catch (SQLException e) {
            rollback();
            throw new IllegalStateException("Could not save simulation run", e);
        } finally {
            restoreAutoCommit();
        }
    }

    @Override
    public void appendRunSamples(String runId, List<PopulationSample> samples) {
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement insertRun = connection.prepareStatement(
                "INSERT OR IGNORE INTO runs (run_id) VALUES (?)")) {
                insertRun.setString(1, runId);
                insertRun.executeUpdate();
            }
            int next;
            try (PreparedStatement count = connection.prepareStatement(
                "SELECT COALESCE(MAX(sample_index) + 1, 0) FROM run_samples WHERE run_id = ?")) {
                count.setString(1, runId);
                try (ResultSet results = count.executeQuery()) {
                    results.next();
                    next = results.getInt(1);
                }
            }
            try (PreparedStatement insertSample = connection.prepareStatement("""
                    INSERT INTO run_samples
                    (run_id, sample_index, time, species_id, live_count)
                    VALUES (?, ?, ?, ?, ?)
                    """)) {
                for (PopulationSample sample : samples) {
                    insertSample.setString(1, runId);
                    insertSample.setInt(2, next++);
                    insertSample.setDouble(3, sample.getTime());
                    insertSample.setInt(4, sample.getSpeciesId());
                    insertSample.setInt(5, sample.getLiveCount());
                    insertSample.addBatch();
                }
                insertSample.executeBatch();
            }
            connection.commit();
        } catch (SQLException e) {
            rollback();
            throw new IllegalStateException("Could not append to simulation run", e);
        } finally {
            restoreAutoCommit();
        }
    }

    @Override
    public void deleteRun(String runId) {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM runs WHERE run_id = ?")) {
            delete.setString(1, runId);
            delete.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not delete simulation run", e);
        }
    }

    @Override
    public List<String> listRunIds() {
        List<String> runIds = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT run_id FROM runs ORDER BY run_id");
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                runIds.add(results.getString("run_id"));
            }
            return runIds;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list simulation runs", e);
        }
    }

    @Override
    public List<PopulationSample> loadRun(String runId) {
        List<PopulationSample> samples = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT time, species_id, live_count
                FROM run_samples
                WHERE run_id = ?
                ORDER BY sample_index
                """)) {

            statement.setString(1, runId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    samples.add(new PopulationSample(
                        results.getDouble("time"),
                        results.getInt("species_id"),
                        results.getInt("live_count")
                    ));
                }
            }
            return samples;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load simulation run", e);
        }
    }

    @Override
    public void saveLastConfig(ConfigSnapshot config) {
        try {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM last_config");
            }
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO last_config (config_key, config_value)
                    VALUES (?, ?)
                    """)) {
                for (Map.Entry<String, Double> entry
                    : config.getValues().entrySet()) {
                    insert.setString(1, entry.getKey());
                    insert.setDouble(2, entry.getValue());
                    insert.addBatch();
                }
                insert.executeBatch();
            }
            connection.commit();
        } catch (SQLException e) {
            rollback();
            throw new IllegalStateException("Could not save configuration", e);
        } finally {
            restoreAutoCommit();
        }
    }

    @Override
    public ConfigSnapshot loadLastConfig() {
        Map<String, Double> values = new java.util.HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT config_key, config_value FROM last_config");
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                values.put(
                    results.getString("config_key"),
                    results.getDouble("config_value")
                );
            }
            if (values.isEmpty()) {
                return null;
            }
            return new ConfigSnapshot(values);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load configuration", e);
        }
    }

    @Override
    public void saveState(String name, EngineState state) {
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM saved_states WHERE name = ?")) {
                delete.setString(1, name);
                delete.executeUpdate();
            }
            try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO saved_states (name, saved_at, clock, next_replicator_id, next_species_id) "
                    + "VALUES (?, ?, ?, ?, ?)")) {
                insert.setString(1, name);
                insert.setLong(2, System.currentTimeMillis());
                insert.setDouble(3, state.clock());
                insert.setInt(4, state.nextReplicatorId());
                insert.setInt(5, state.nextSpeciesId());
                insert.executeUpdate();
            }
            try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO saved_species (state_name, species_id, parent_species_id, color) VALUES (?, ?, ?, ?)")) {
                for (Map.Entry<Integer, Integer> e : state.lineage().entrySet()) {
                    insert.setString(1, name);
                    insert.setInt(2, e.getKey());
                    insert.setInt(3, e.getValue());
                    insert.setString(4, state.colors().get(e.getKey()));
                    insert.addBatch();
                }
                insert.executeBatch();
            }
            try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO saved_replicators (state_name, id, species_id, parent_species_id, parent_id, "
                    + "generation, birth_time, reproduction_rate, mutation_rate, death_rate, attack, defense, hp) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                for (EngineState.ReplicatorState r : state.replicators()) {
                    insert.setString(1, name);
                    insert.setInt(2, r.id());
                    insert.setInt(3, r.speciesId());
                    insert.setInt(4, r.parentSpeciesId());
                    insert.setInt(5, r.parentId());
                    insert.setInt(6, r.generation());
                    insert.setDouble(7, r.birthTime());
                    insert.setDouble(8, r.reproductionRate());
                    insert.setDouble(9, r.mutationRate());
                    insert.setDouble(10, r.deathRate());
                    insert.setDouble(11, r.attack());
                    insert.setDouble(12, r.defense());
                    insert.setDouble(13, r.hp());
                    insert.addBatch();
                }
                insert.executeBatch();
            }
            connection.commit();
        } catch (SQLException e) {
            rollback();
            throw new IllegalStateException("Could not save simulation state", e);
        } finally {
            restoreAutoCommit();
        }
    }

    @Override
    public List<String> listStateNames() {
        List<String> names = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT name FROM saved_states ORDER BY saved_at DESC, name");
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                names.add(results.getString("name"));
            }
            return names;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list saved states", e);
        }
    }

    @Override
    public EngineState loadState(String name) {
        try {
            double clock;
            int nextReplicatorId;
            int nextSpeciesId;
            try (PreparedStatement statement = connection.prepareStatement(
                "SELECT clock, next_replicator_id, next_species_id FROM saved_states WHERE name = ?")) {
                statement.setString(1, name);
                try (ResultSet results = statement.executeQuery()) {
                    if (!results.next()) {
                        return null;
                    }
                    clock = results.getDouble("clock");
                    nextReplicatorId = results.getInt("next_replicator_id");
                    nextSpeciesId = results.getInt("next_species_id");
                }
            }

            Map<Integer, Integer> lineage = new HashMap<>();
            Map<Integer, String> colors = new HashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(
                "SELECT species_id, parent_species_id, color FROM saved_species WHERE state_name = ?")) {
                statement.setString(1, name);
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        lineage.put(results.getInt("species_id"), results.getInt("parent_species_id"));
                        colors.put(results.getInt("species_id"), results.getString("color"));
                    }
                }
            }

            List<EngineState.ReplicatorState> replicators = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, species_id, parent_species_id, parent_id, generation, birth_time, reproduction_rate, "
                    + "mutation_rate, death_rate, attack, defense, hp FROM saved_replicators WHERE state_name = ? ORDER BY id")) {
                statement.setString(1, name);
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        replicators.add(new EngineState.ReplicatorState(
                            results.getInt("id"), results.getInt("species_id"),
                            results.getInt("parent_species_id"), results.getInt("parent_id"),
                            results.getInt("generation"), results.getDouble("birth_time"),
                            results.getDouble("reproduction_rate"), results.getDouble("mutation_rate"),
                            results.getDouble("death_rate"), results.getDouble("attack"),
                            results.getDouble("defense"), results.getDouble("hp")));
                    }
                }
            }
            return new EngineState(clock, nextReplicatorId, nextSpeciesId, lineage, colors, replicators);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load saved state", e);
        }
    }

    private void rollback() {
        try {
            if (!connection.getAutoCommit()) {
                connection.rollback();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not roll back database change", e);
        }
    }

    private void restoreAutoCommit() {
        try {
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not restore database connection", e);
        }
    }

    @Override
    public synchronized void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not close SQLite database", e);
        }
    }
}
