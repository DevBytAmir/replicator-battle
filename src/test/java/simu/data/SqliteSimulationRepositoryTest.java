
package simu.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SqliteSimulationRepositoryTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void savesAndLoadsRunSamples() {
        String databasePath = temporaryDirectory
            .resolve("simulation.db").toString();

        List<PopulationSample> original = List.of(
            new PopulationSample(1.0, 0, 10),
            new PopulationSample(2.0, 0, 15),
            new PopulationSample(2.0, 1, 5)
        );

        try (SqliteSimulationRepository repository =
                 new SqliteSimulationRepository(databasePath)) {

            repository.saveRun("run-1", original);

            List<PopulationSample> loaded = repository.loadRun("run-1");

            assertEquals(3, loaded.size());

            for (int i = 0; i < original.size(); i++) {
                assertSampleEquals(original.get(i), loaded.get(i));
            }

            assertEquals(List.of("run-1"), repository.listRunIds());
        }
    }

    @Test
    void keepsDifferentRunsSeparate() {
        String databasePath = temporaryDirectory
            .resolve("separate-runs.db").toString();

        try (SqliteSimulationRepository repository =
                 new SqliteSimulationRepository(databasePath)) {

            repository.saveRun(
                "run-1",
                List.of(new PopulationSample(1.0, 0, 10))
            );

            repository.saveRun(
                "run-2",
                List.of(new PopulationSample(2.0, 1, 20))
            );

            assertEquals(List.of("run-1", "run-2"),
                repository.listRunIds());

            assertEquals(10, repository.loadRun("run-1")
                .get(0).getLiveCount());

            assertEquals(20, repository.loadRun("run-2")
                .get(0).getLiveCount());
        }
    }

    @Test
    void replacesSamplesWhenSavingAnExistingRunId() {
        String databasePath = temporaryDirectory
            .resolve("replace-run.db").toString();

        try (SqliteSimulationRepository repository =
                 new SqliteSimulationRepository(databasePath)) {

            repository.saveRun(
                "run-1",
                List.of(new PopulationSample(1.0, 0, 10))
            );

            List<PopulationSample> replacement = List.of(
                new PopulationSample(3.0, 1, 30),
                new PopulationSample(4.0, 1, 40)
            );

            repository.saveRun("run-1", replacement);

            List<PopulationSample> loaded = repository.loadRun("run-1");

            assertEquals(2, loaded.size());

            for (int i = 0; i < replacement.size(); i++) {
                assertSampleEquals(replacement.get(i), loaded.get(i));
            }
        }
    }

    @Test
    void savesConfigurationAndLoadsItAfterReopeningDatabase() {
        String databasePath = temporaryDirectory
            .resolve("configuration.db").toString();

        Map<String, Double> originalValues = Map.of(
            "tickInterval", 1.5,
            "simulationSpeed", 10.0,
            "carryingCapacity", 100.0
        );

        try (SqliteSimulationRepository repository =
                 new SqliteSimulationRepository(databasePath)) {
            repository.saveLastConfig(new ConfigSnapshot(originalValues));
        }

        try (SqliteSimulationRepository repository =
                 new SqliteSimulationRepository(databasePath)) {

            ConfigSnapshot loaded = repository.loadLastConfig();

            assertNotNull(loaded);
            assertEquals(originalValues, loaded.getValues());
        }
    }

    @Test
    void returnsNullWhenNoConfigurationHasBeenSaved() {
        String databasePath = temporaryDirectory
            .resolve("empty-config.db").toString();

        try (SqliteSimulationRepository repository =
                 new SqliteSimulationRepository(databasePath)) {

            assertNull(repository.loadLastConfig());
        }
    }

    private void assertSampleEquals(
        PopulationSample expected, PopulationSample actual) {

        assertEquals(expected.getTime(), actual.getTime());
        assertEquals(expected.getSpeciesId(), actual.getSpeciesId());
        assertEquals(expected.getLiveCount(), actual.getLiveCount());
    }

    @Test
    void savesAndLoadsAFullSimulationState() {
        String databasePath = temporaryDirectory.resolve("state.db").toString();
        simu.model.EngineState state = new simu.model.EngineState(
            12.5, 40, 3,
            Map.of(0, -1, 1, 0, 2, 1),
            Map.of(0, "#112233", 1, "#445566", 2, "#778899"),
            List.of(new simu.model.EngineState.ReplicatorState(
                7, 2, 1, 5, 4, 3.0, 50, 10, 5, 12, 8, 30)));

        try (SqliteSimulationRepository repository = new SqliteSimulationRepository(databasePath)) {
            repository.saveState("first", state);
            assertEquals(List.of("first"), repository.listStateNames());
        }

        try (SqliteSimulationRepository reopened = new SqliteSimulationRepository(databasePath)) {
            assertEquals(state, reopened.loadState("first"));
            assertNull(reopened.loadState("missing"));
        }
    }

    @Test
    void appendedSamplesExtendARunInOrderAndCreateItIfNeeded() {
        String databasePath = temporaryDirectory.resolve("append.db").toString();

        try (SqliteSimulationRepository repository = new SqliteSimulationRepository(databasePath)) {
            repository.appendRunSamples("run-a", List.of(new PopulationSample(1.0, 0, 5), new PopulationSample(2.0, 0, 6)));
            repository.appendRunSamples("run-a", List.of(new PopulationSample(3.0, 1, 2)));

            List<PopulationSample> loaded = repository.loadRun("run-a");

            assertEquals(3, loaded.size());
            assertEquals(3.0, loaded.get(2).getTime(), 1e-9);
            assertEquals(1, loaded.get(2).getSpeciesId());
            assertEquals(List.of("run-a"), repository.listRunIds());
        }
    }

    @Test
    void deletingARunRemovesItAndItsSamplesAndIgnoresUnknownRuns() {
        String databasePath = temporaryDirectory.resolve("delete.db").toString();

        try (SqliteSimulationRepository repository = new SqliteSimulationRepository(databasePath)) {
            repository.appendRunSamples("gone", List.of(new PopulationSample(1.0, 0, 5)));
            repository.appendRunSamples("kept", List.of(new PopulationSample(1.0, 0, 9)));

            repository.deleteRun("gone");
            repository.deleteRun("never-existed");

            assertEquals(List.of("kept"), repository.listRunIds());
            assertEquals(0, repository.loadRun("gone").size());
            assertEquals(1, repository.loadRun("kept").size());
        }
    }
}
