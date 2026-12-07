package simu.data;

import java.util.List;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Map;


/**
 * {@link SimulationRepository} backed by an embedded SQLite database
 * (via {@code org.xerial:sqlite-jdbc}): a single file, no server, works
 * the same on every machine.
 *
 * See issue #29.
 */
public class SqliteSimulationRepository implements SimulationRepository, AutoCloseable {
    private final Connection connection;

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
