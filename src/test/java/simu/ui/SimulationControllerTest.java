package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import simu.data.SqliteSimulationRepository;
import simu.framework.Clock;
import simu.framework.Trace;
import simu.model.LineageRegistry;
import simu.model.MyEngine;
import simu.model.SimulationConfig;
import simu.model.SimulationEvent;
import simu.model.SpeciesStats;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SimulationControllerTest {

    private final List<SimulationSnapshot> received = new CopyOnWriteArrayList<>();
    private SimulationController controller;

    @BeforeEach
    void setUp() {
        Clock.getInstance().setClock(0);
        SimulationConfig.getInstance().setTickInterval(1.0);
        SimulationConfig.getInstance().setSimulationSpeed(10.0);
        Trace.setTraceLevel(Trace.Level.WAR);

        // Run listener callbacks inline so tests don't need the JavaFX toolkit.
        controller = new SimulationController(new MyEngine(), Runnable::run);
        controller.addListener(received::add);
    }

    @AfterEach
    void restoreDefaults() {
        SimulationConfig.getInstance().setSeedMutationRate(0.5);
        SimulationConfig.getInstance().setMaxTicks(0);
        SimulationConfig.getInstance().setSimulationSpeed(10.0);
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5_000;
        while (!condition.getAsBoolean()) {
            assertTrue(System.currentTimeMillis() < deadline, "timed out");
            Thread.sleep(10);
        }
    }

    @Test
    void stepAdvancesExactlyOneEvent() throws InterruptedException {
        controller.step();
        waitUntil(() -> !received.isEmpty());
        controller.pause();

        assertEquals(1.0, received.get(0).getSimulatedTime(), 1e-9);
        assertEquals(1.0, Clock.getInstance().getClock(), 1e-9);

        int before = received.size();
        controller.step();
        waitUntil(() -> received.size() > before);
        controller.stop();

        assertEquals(2.0, received.get(received.size() - 1).getSimulatedTime(), 1e-9);
    }

    @Test
    void runningPublishesSnapshotsAndPauseHalts() throws InterruptedException {
        controller.start();
        waitUntil(() -> !received.isEmpty());

        controller.pause();
        Thread.sleep(200); // let any in-flight slice finish
        double frozenAt = Clock.getInstance().getClock();
        Thread.sleep(200);

        assertEquals(frozenAt, Clock.getInstance().getClock(), 1e-9,
            "clock must not advance while paused");
        controller.stop();
    }

    @Test
    void resumeContinuesFromCurrentTime() throws InterruptedException {
        controller.start();
        waitUntil(() -> Clock.getInstance().getClock() >= 1.0);
        controller.pause();
        Thread.sleep(200);
        double pausedAt = Clock.getInstance().getClock();

        controller.resume();
        waitUntil(() -> Clock.getInstance().getClock() > pausedAt);
        controller.stop();

        assertTrue(Clock.getInstance().getClock() > pausedAt);
    }

    @Test
    void eventsAndSpeciesStatsAreDelivered() throws InterruptedException {
        List<SimulationEvent> events = new CopyOnWriteArrayList<>();
        List<Map<Integer, SpeciesStats>> stats = new CopyOnWriteArrayList<>();
        controller.addListener(new Recorder() {
            @Override
            public void onEvent(SimulationEvent event) {
                events.add(event);
            }

            @Override
            public void onSpeciesStats(Map<Integer, SpeciesStats> s) {
                stats.add(s);
            }
        });
        SimulationConfig.getInstance().setSeedMutationRate(100);

        controller.start();
        waitUntil(() -> !stats.isEmpty() && !events.isEmpty());
        controller.stop();

        assertTrue(stats.get(0).values().stream().allMatch(s -> s.count() > 0));
        assertTrue(events.stream().anyMatch(e -> e.type() == SimulationEvent.Type.MUTATION));
    }

    @Test
    void extinctSpeciesAreReportedOnce() throws InterruptedException {
        List<SimulationEvent> events = new CopyOnWriteArrayList<>();
        controller.addListener(new Recorder() {
            @Override
            public void onEvent(SimulationEvent event) {
                events.add(event);
            }
        });
        SimulationConfig.getInstance().setSeedMutationRate(100);

        controller.start();
        waitUntil(() -> Clock.getInstance().getClock() >= 5.0);
        controller.stop();

        long extinctions = events.stream().filter(e -> e.type() == SimulationEvent.Type.EXTINCTION).count();
        long distinct = events.stream().filter(e -> e.type() == SimulationEvent.Type.EXTINCTION)
            .map(SimulationEvent::speciesId).distinct().count();
        assertEquals(distinct, extinctions);
    }

    @Test
    void finishRunSavesTheRunThenClearsEverything(@TempDir Path dir) throws InterruptedException {
        try (SqliteSimulationRepository repo = new SqliteSimulationRepository(dir.resolve("a.db").toString())) {
            SimulationController saving = new SimulationController(new MyEngine(), Runnable::run, repo);
            AtomicInteger resets = new AtomicInteger();
            saving.addListener(new Recorder() {
                @Override
                public void onReset() {
                    resets.incrementAndGet();
                }
            });
            saving.start();
            waitUntil(() -> Clock.getInstance().getClock() >= 2.0);

            saving.finishRun();

            assertEquals(1, repo.listRunIds().size());
            assertEquals(1, resets.get());
            assertEquals(0.0, Clock.getInstance().getClock(), 1e-9);
            assertEquals(1, LineageRegistry.getInstance().getLineageMap().size());
        }
    }

    @Test
    void resetDiscardsTheRunWithoutSavingIt(@TempDir Path dir) throws InterruptedException {
        try (SqliteSimulationRepository repo = new SqliteSimulationRepository(dir.resolve("b.db").toString())) {
            SimulationController discarding = new SimulationController(new MyEngine(), Runnable::run, repo);
            discarding.start();
            waitUntil(() -> Clock.getInstance().getClock() >= 2.0);

            discarding.reset();

            assertTrue(repo.listRunIds().isEmpty());
            assertEquals(0.0, Clock.getInstance().getClock(), 1e-9);
            assertTrue(discarding.snapshotSamples().isEmpty());
        }
    }

    @Test
    void saveNowKeepsTheRunGoing(@TempDir Path dir) throws InterruptedException {
        try (SqliteSimulationRepository repo = new SqliteSimulationRepository(dir.resolve("c.db").toString())) {
            SimulationController saving = new SimulationController(new MyEngine(), Runnable::run, repo);
            saving.start();
            waitUntil(() -> Clock.getInstance().getClock() >= 2.0);

            assertTrue(saving.saveNow());
            double savedAt = Clock.getInstance().getClock();
            waitUntil(() -> Clock.getInstance().getClock() > savedAt);
            saving.stop();

            assertEquals(1, repo.listRunIds().size(), "the checkpoint and the final save are the same run");
        }
    }

    @Test
    void nothingCanBeSavedBeforeTheSimulationHasRun(@TempDir Path dir) {
        try (SqliteSimulationRepository repo = new SqliteSimulationRepository(dir.resolve("d.db").toString())) {
            SimulationController idle = new SimulationController(new MyEngine(), Runnable::run, repo);

            assertFalse(idle.saveState("empty"));
            assertTrue(repo.listStateNames().isEmpty());
        }
    }

    @Test
    void savedStateRestoresPausedAtTheSavedTimeAndKeepsRunning(@TempDir Path dir) throws InterruptedException {
        try (SqliteSimulationRepository repo = new SqliteSimulationRepository(dir.resolve("e.db").toString())) {
            SimulationController original = new SimulationController(new MyEngine(), Runnable::run, repo);
            original.start();
            waitUntil(() -> Clock.getInstance().getClock() >= 5.0);
            original.pause();
            Thread.sleep(200);
            assertTrue(original.saveState("slot"));
            double savedAt = Clock.getInstance().getClock();
            original.finishRun();

            List<SimulationSnapshot> shown = new CopyOnWriteArrayList<>();
            SimulationController restored = new SimulationController(new MyEngine(), Runnable::run, repo);
            restored.addListener(shown::add);
            restored.restoreState(repo.loadState("slot"));

            assertEquals(savedAt, Clock.getInstance().getClock(), 1e-9);
            assertFalse(shown.isEmpty(), "the restored population is shown without having to run");
            assertTrue(shown.stream().allMatch(s -> s.getSimulatedTime() == savedAt && s.getLiveCount() > 0));

            restored.resume();
            waitUntil(() -> Clock.getInstance().getClock() > savedAt);
            restored.stop();
        }
    }

    @Test
    void speedIsTicksPerSecondEvenBelowTwentyTicksPerSecond() throws InterruptedException {
        double slow = ticksIn(2, 1_000);
        double fast = ticksIn(10, 1_000);

        assertEquals(2.0, slow, 1.5, "2 ticks/s should give about 2 ticks in a second");
        assertEquals(10.0, fast, 3.0, "10 ticks/s should give about 10 ticks in a second");
    }

    @Test
    void theSlowestSpeedStillAdvancesOneTickPerSecond() throws InterruptedException {
        double ticks = ticksIn(1, 2_600);

        assertEquals(2.0, ticks, 1.0, "at 1 tick/s about two ticks fit in 2.6 seconds");
    }

    private double ticksIn(double ticksPerSecond, long millis) throws InterruptedException {
        SimulationConfig.getInstance().setSimulationSpeed(ticksPerSecond);
        Clock.getInstance().setClock(0);
        SimulationController timed = new SimulationController(new MyEngine(), Runnable::run);
        timed.start();
        Thread.sleep(millis);
        timed.stop();
        return Clock.getInstance().getClock();
    }

    @Test
    void theRunPausesItselfAtTheTickLimitAndSaysSo() throws InterruptedException {
        SimulationConfig.getInstance().setSimulationSpeed(50);
        SimulationConfig.getInstance().setMaxTicks(12);
        AtomicInteger limitReached = new AtomicInteger();
        controller.addListener(new Recorder() {
            @Override
            public void onRunLimitReached() {
                limitReached.incrementAndGet();
            }
        });

        controller.start();
        waitUntil(() -> limitReached.get() > 0);
        Thread.sleep(300);
        controller.stop();

        assertEquals(12.0, Clock.getInstance().getClock(), 1e-9, "it stops exactly at the limit");
        assertEquals(1, limitReached.get());
        SimulationConfig.getInstance().setMaxTicks(0);
    }

    @Test
    void listenersReceiveOneEntryPerLiveReplicator() throws InterruptedException {
        List<Integer> totals = new CopyOnWriteArrayList<>();
        List<Integer> sizes = new CopyOnWriteArrayList<>();
        controller.addListener(new Recorder() {
            @Override
            public void onReplicators(List<simu.model.ReplicatorInfo> replicators, int total) {
                sizes.add(replicators.size());
                totals.add(total);
            }
        });
        SimulationConfig.getInstance().setSeedReproductionRate(100);

        controller.start();
        waitUntil(() -> totals.stream().anyMatch(t -> t >= 8));
        controller.stop();
        SimulationConfig.getInstance().setSeedReproductionRate(1);

        for (int i = 0; i < sizes.size(); i++) {
            assertEquals(totals.get(i), sizes.get(i), "a small population is sent whole");
        }
    }

    @Test
    void theSampleBufferStaysBoundedOverALongRunWithoutLosingAnything(@TempDir Path dir) throws InterruptedException {
        SimulationConfig.getInstance().setSimulationSpeed(200);
        SimulationConfig.getInstance().setSeedReproductionRate(30);
        try (SqliteSimulationRepository repo = new SqliteSimulationRepository(dir.resolve("f.db").toString())) {
            SimulationController bounded = new SimulationController(new MyEngine(), Runnable::run, repo);
            bounded.setFlushThreshold(40);
            AtomicInteger delivered = new AtomicInteger();
            AtomicInteger peakBuffered = new AtomicInteger();
            bounded.addListener(new Recorder() {
                @Override
                public void onSnapshot(SimulationSnapshot snapshot) {
                    delivered.incrementAndGet();
                    peakBuffered.accumulateAndGet(bounded.bufferedSamples(), Math::max);
                }
            });

            bounded.start();
            waitUntil(() -> delivered.get() > 400);
            List<simu.data.PopulationSample> midRun = bounded.snapshotSamples();
            bounded.stop();

            assertTrue(peakBuffered.get() < 40 + 60, "buffer peaked at " + peakBuffered.get() + " for a threshold of 40");
            assertTrue(midRun.size() >= 400, "the export still sees the whole run so far");
            String runId = repo.listRunIds().get(0);
            assertEquals(delivered.get(), repo.loadRun(runId).size(), "every sample made it to the repository");
        }
        SimulationConfig.getInstance().setSeedReproductionRate(1);
    }

    @Test
    void resetAlsoRemovesTheCurrentRunsAlreadyWrittenPart(@TempDir Path dir) throws InterruptedException {
        SimulationConfig.getInstance().setSimulationSpeed(200);
        try (SqliteSimulationRepository repo = new SqliteSimulationRepository(dir.resolve("g.db").toString())) {
            SimulationController flushing = new SimulationController(new MyEngine(), Runnable::run, repo);
            flushing.setFlushThreshold(5);
            flushing.start();
            waitUntil(() -> !repo.listRunIds().isEmpty());

            flushing.reset();

            assertTrue(repo.listRunIds().isEmpty());
            assertTrue(flushing.snapshotSamples().isEmpty());
        }
    }

    private static class Recorder implements SimulationListener {
        @Override
        public void onSnapshot(SimulationSnapshot snapshot) {
        }
    }

    @Test
    void wipingShrinksThePopulationAtOnceAndTellsListeners() throws InterruptedException {
        SimulationConfig.getInstance().setSeedReproductionRate(100);
        SimulationConfig.getInstance().setSimulationSpeed(50);
        List<simu.model.SimulationEvent> events = new CopyOnWriteArrayList<>();
        List<Integer> totals = new CopyOnWriteArrayList<>();
        controller.addListener(new Recorder() {
            @Override
            public void onEvent(simu.model.SimulationEvent event) {
                events.add(event);
            }

            @Override
            public void onReplicators(List<simu.model.ReplicatorInfo> replicators, int total) {
                totals.add(total);
            }
        });
        controller.start();
        waitUntil(() -> !totals.isEmpty() && totals.get(totals.size() - 1) >= 20);
        controller.pause();
        Thread.sleep(250);
        int before = totals.get(totals.size() - 1);

        int removed = controller.wipe(0.5);

        assertTrue(removed > 0);
        assertEquals(before - removed, totals.get(totals.size() - 1), "listeners see the smaller population straight away");
        assertEquals(removed, events.stream().filter(e -> e.type() == simu.model.SimulationEvent.Type.WIPE).count());
        controller.stop();
        SimulationConfig.getInstance().setSeedReproductionRate(1);
    }
}
