package simu.ui;

import javafx.application.Platform;
import simu.framework.Clock;
import simu.model.EngineState;
import simu.model.LineageRegistry;
import simu.model.MyEngine;
import simu.model.ReplicatorInfo;
import simu.model.SimulationConfig;
import simu.model.SimulationEvent;
import simu.model.SpeciesStats;

import simu.data.ConfigSnapshot;
import simu.data.PopulationSample;
import simu.data.SimulationRepository;
import java.util.ArrayList;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Bridges {@code MyEngine} (background thread) and the JavaFX views.
 *
 * The engine's run() has no pause hook, so the worker calls it repeatedly
 * for short time slices and checks the control flags between slices. The
 * slice length is read from {@link SimulationConfig#getSimulationSpeed()}
 * on every iteration, so speed changes apply on the next slice.
 *
 * Engine slices run under {@code runLock}, which save, export and restore also take, so they
 * only ever see the engine and sample list between slices. Snapshots, events and stats are
 * queued by the worker and delivered to listeners on the UI executor (the JavaFX thread by
 * default).
 */
public class SimulationController {

    /** Most replicators sent to listeners per slice; larger populations are sampled evenly. */
    static final int MAX_REPLICATORS = 500;

    private record ReplicatorSample(List<ReplicatorInfo> replicators, int total) {
    }

    /** Samples held in memory before they are written to the repository. */
    static final int DEFAULT_FLUSH_THRESHOLD = 5000;

    /** Wall-clock pause between slices, in seconds. */
    private static final double SLICE_WALL_SECONDS = 0.04;
    /** After a stall the simulation catches up at most this many wall-clock seconds' worth of ticks at once (never less than one tick). */
    private static final double MAX_LAG_SECONDS = 0.5;

    private MyEngine engine;
    private final Executor uiExecutor;
    private final List<SimulationListener> listeners = new CopyOnWriteArrayList<>();
    private final ConcurrentLinkedQueue<SimulationSnapshot> pending = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<SimulationEvent> pendingEvents = new ConcurrentLinkedQueue<>();
    private final AtomicReference<Map<Integer, SpeciesStats>> pendingStats = new AtomicReference<>();
    private final AtomicReference<ReplicatorSample> pendingReplicators = new AtomicReference<>();

    private final Object runLock = new Object();

    // Guarded by runLock. Species with a live count so far; each gets a final 0 once it dies out.
    private final Set<Integer> knownSpecies = new HashSet<>();
    // Guarded by runLock.
    private final List<PopulationSample> samples = new ArrayList<>();
    // Guarded by runLock. Once the buffer holds this many samples it is appended to the repository and emptied.
    private int flushThreshold = DEFAULT_FLUSH_THRESHOLD;
    // Guarded by runLock. Whether part of the current run is already in the repository.
    private boolean flushedAny = false;

    private final SimulationRepository repo;
    private String runId = "run-" + System.currentTimeMillis();

    private volatile boolean paused = true;
    private volatile boolean stepRequested = false;
    private volatile boolean resync = true;
    private volatile Thread worker;

    /**
     * Creates a controller that notifies listeners on the JavaFX thread and does not save anything.
     *
     * @param engine the engine to run
     */
    public SimulationController(MyEngine engine) {
        this(engine, Platform::runLater, null);
    }

    /**
     * Creates a controller with the given persistence, notifying listeners on the JavaFX thread.
     *
     * @param engine the engine to run
     * @param repo where runs and saves are persisted, or null for none
     */
    public SimulationController(MyEngine engine, SimulationRepository repo) {
        this(engine, Platform::runLater, repo);
    }

    /**
     * Creates a controller with the given persistence, notifying listeners on the JavaFX thread.
     *
     * @param engine the engine to run
     * @param uiExecutor runs listener notifications; the UI thread in the app
     */
    public SimulationController(MyEngine engine, Executor uiExecutor) {
        this(engine, uiExecutor, null);
    }

    /**
     * Creates a controller.
     *
     * @param engine the engine to run
     * @param uiExecutor runs listener notifications; the UI thread in the app
     * @param repo where runs and saves are persisted, or null for none
     */
    public SimulationController(MyEngine engine, Executor uiExecutor, SimulationRepository repo) {
        this.engine = engine;
        this.uiExecutor = uiExecutor;
        this.repo = repo;
        wire(engine);
    }

    private void wire(MyEngine target) {
        target.addObserver(this::onPopulation);
        target.addEventSink(pendingEvents::add);
    }

    /**
     * Registers a listener for snapshots, events and statistics.
     *
     * @param listener the listener
     */
    public void addListener(SimulationListener listener) {
        listeners.add(listener);
    }

    /** Starts (or resumes) the simulation from its current time. */
    public synchronized void start() {
        resync = true;
        paused = false;
        ensureWorker();
    }

    /**
     * Pauses the run; nothing is saved.
     */
    public void pause() {
        paused = true;
    }

    /**
     * Continues a paused run.
     */
    public void resume() {
        start();
    }

    /** Stops the worker. The next start() continues from the current simulated time. */
    public synchronized void stop() {
        stopWorker();
        persist();
    }

    private void stopWorker() {
        Thread old = worker;
        worker = null;
        if (old != null) {
            try {
                old.join(); // wait out the current slice so two threads never drive the engine
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** While paused (or before the first start), advances exactly one event. */
    public synchronized void step() {
        paused = true;
        stepRequested = true;
        ensureWorker();
    }

    private void ensureWorker() {
        if (worker == null) {
            Thread t = new Thread(this::loop, "simulation-worker");
            t.setDaemon(true);
            worker = t;
            t.start();
        }
    }

    /** Worker-thread body. Exits when stop() clears {@code worker}. */
    private void loop() {
        long lastWall = System.nanoTime();
        double target = 0;
        while (Thread.currentThread() == worker) {
            if (stepRequested) {
                stepRequested = false;
                synchronized (runLock) {
                    engine.setSimulationTime(engine.nextEventTime());
                    engine.run();
                }
            } else if (paused) {
                sleep(50);
                continue;
            } else {
                long now = System.nanoTime();
                if (resync) {
                    resync = false;
                    lastWall = now;
                    target = Clock.getInstance().getClock();
                }
                SimulationConfig config = SimulationConfig.getInstance();
                double timePerSecond = config.getSimulationSpeed() * config.getTickInterval();
                target += timePerSecond * (now - lastWall) / 1e9;
                lastWall = now;

                boolean limitReached;
                synchronized (runLock) {
                    double clock = Clock.getInstance().getClock();
                    double maxLead = Math.max(timePerSecond * MAX_LAG_SECONDS, config.getTickInterval());
                    target = Math.min(target, clock + maxLead);
                    double limit = config.getMaxTicks() * config.getTickInterval();
                    if (config.getMaxTicks() > 0) {
                        target = Math.min(target, limit);
                    }
                    engine.runUntil(target);
                    limitReached = config.getMaxTicks() > 0 && Clock.getInstance().getClock() >= limit;
                }
                if (limitReached) {
                    paused = true;
                    uiExecutor.execute(() -> listeners.forEach(SimulationListener::onRunLimitReached));
                }
                sleep((long) (SLICE_WALL_SECONDS * 1000));
            }
            publishPending();
        }
    }

    /** Called on the worker thread at the end of every slice. */
    private void onPopulation(double time, Map<Integer, Integer> liveCounts) {
        for (Map.Entry<Integer, Integer> entry : liveCounts.entrySet()) {
            pending.add(new SimulationSnapshot(time, entry.getKey(), entry.getValue()));
            samples.add(new PopulationSample(time, entry.getKey(), entry.getValue()));
            knownSpecies.add(entry.getKey());
        }
        // Dropping a species after its final 0 keeps this from re-reporting every species that ever existed.
        knownSpecies.removeIf(id -> {
            if (liveCounts.containsKey(id)) {
                return false;
            }
            pending.add(new SimulationSnapshot(time, id, 0));
            samples.add(new PopulationSample(time, id, 0));
            pendingEvents.add(new SimulationEvent(time, SimulationEvent.Type.EXTINCTION, id, -1));
            return true;
        });
        pendingStats.set(engine.speciesStats());
        pendingReplicators.set(new ReplicatorSample(engine.replicators(MAX_REPLICATORS), engine.livePopulation()));
        if (repo != null && samples.size() >= flushThreshold) {
            flushSamples();
        }
    }

    // Caller holds runLock. Keeps the samples in memory if the repository refuses them.
    private boolean flushSamples() {
        if (repo == null) {
            return false;
        }
        try {
            if (!samples.isEmpty()) {
                repo.appendRunSamples(runId, new ArrayList<>(samples));
                samples.clear();
                flushedAny = true;
            }
            return true;
        } catch (IllegalStateException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Caller holds runLock. Throws away the current run, including any part already written.
    private void discardRun() {
        if (flushedAny && repo != null) {
            try {
                repo.deleteRun(runId);
            } catch (IllegalStateException e) {
                e.printStackTrace();
            }
        }
        samples.clear();
        flushedAny = false;
    }

    /** Package-private for tests: how many samples are waiting in memory. */
    int bufferedSamples() {
        synchronized (runLock) {
            return samples.size();
        }
    }

    /** Package-private for tests: how many samples to hold before writing them out. */
    void setFlushThreshold(int threshold) {
        synchronized (runLock) {
            flushThreshold = threshold;
        }
    }

    private void publishPending() {
        if (!pending.isEmpty() || !pendingEvents.isEmpty() || pendingStats.get() != null
            || pendingReplicators.get() != null) {
            uiExecutor.execute(this::dispatchPending);
        }
    }

    private void dispatchPending() {
        SimulationSnapshot snapshot;
        while ((snapshot = pending.poll()) != null) {
            for (SimulationListener listener : listeners) {
                listener.onSnapshot(snapshot);
            }
        }
        SimulationEvent event;
        while ((event = pendingEvents.poll()) != null) {
            for (SimulationListener listener : listeners) {
                listener.onEvent(event);
            }
        }
        Map<Integer, SpeciesStats> stats = pendingStats.getAndSet(null);
        if (stats != null) {
            for (SimulationListener listener : listeners) {
                listener.onSpeciesStats(stats);
            }
        }
        ReplicatorSample replicators = pendingReplicators.getAndSet(null);
        if (replicators != null) {
            for (SimulationListener listener : listeners) {
                listener.onReplicators(replicators.replicators(), replicators.total());
            }
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Ends the run: stops the worker, saves the run to the repository, then clears to a fresh state at time 0. */
    public synchronized void finishRun() {
        stop();
        clearEngineAndNotify();
    }

    /** Stops any running worker, discards the current run (without saving), and starts clean from time 0. */
    public synchronized void reset() {
        stopWorker();
        synchronized (runLock) {
            discardRun();
        }
        runId = "run-" + System.currentTimeMillis();
        clearEngineAndNotify();
    }

    private void clearEngineAndNotify() {
        paused = true;
        synchronized (runLock) {
            knownSpecies.clear();
            pending.clear();
            pendingEvents.clear();
            pendingStats.set(null);
            pendingReplicators.set(null);

            engine = new MyEngine();
            wire(engine);
            Clock.getInstance().setClock(0);
            LineageRegistry.getInstance().reset();
        }

        uiExecutor.execute(() -> {
            for (SimulationListener listener : listeners) {
                listener.onReset();
            }
        });
    }

    /**
     * Checkpoints the current run and config to disk without ending the run: unlike
     * {@link #stop()}, this keeps the run ID, so the run carries on and later samples are added to it.
     * Safe while running: it waits for the current slice to finish first.
     *
     * @return true if the run was saved; false if there is no repository or saving failed
     */
    public synchronized boolean saveNow() {
        if (repo == null) {
            return false;
        }
        try {
            synchronized (runLock) {
                if (!flushSamples()) {
                    return false;
                }
            }
            repo.saveLastConfig(new ConfigSnapshot(SimulationConfig.getInstance().toMap()));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Saves a full, resumable snapshot under {@code name} (plus the run history and config, as
     * {@link #saveNow()} does). Returns false if there is no repository or nothing has run yet.
     *
     * @param name the name to save the state under
     * @return true if the state was saved
     */
    public synchronized boolean saveState(String name) {
        if (repo == null) {
            return false;
        }
        EngineState state;
        synchronized (runLock) {
            state = engine.captureState();
        }
        if (state == null) {
            return false;
        }
        try {
            repo.saveState(name, state);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
        return saveNow();
    }

    /**
     * Replaces the simulation with a saved state, paused at its saved time. Views are cleared and
     * then shown the restored population; press Resume to carry on.
     *
     * @param state the state to restore
     */
    public synchronized void restoreState(EngineState state) {
        stopWorker();
        paused = true;
        MyEngine fresh;
        synchronized (runLock) {
            discardRun();
            knownSpecies.clear();
            pending.clear();
            pendingEvents.clear();
            runId = "run-" + System.currentTimeMillis();

            fresh = new MyEngine();
            wire(fresh);
            fresh.restoreState(state);
            engine = fresh;

            double time = state.clock();
            for (Map.Entry<Integer, Integer> entry : fresh.liveCountsBySpecies().entrySet()) {
                pending.add(new SimulationSnapshot(time, entry.getKey(), entry.getValue()));
                knownSpecies.add(entry.getKey());
            }
            pendingStats.set(fresh.speciesStats());
            pendingReplicators.set(new ReplicatorSample(fresh.replicators(MAX_REPLICATORS), fresh.livePopulation()));
        }
        uiExecutor.execute(() -> {
            for (SimulationListener listener : listeners) {
                listener.onReset();
            }
        });
        uiExecutor.execute(this::dispatchPending);
    }

    /**
     * Removes about {@code fraction} of the living replicators at random (never the last one) and shows the result at
     * once. Works whether or not the simulation is running.
     *
     * @param fraction the share of the living replicators to remove, from 0 to 1
     * @return how many were removed
     */
    public int wipe(double fraction) {
        int removed;
        synchronized (runLock) {
            removed = engine.wipe(fraction, new Random());
            if (removed > 0) {
                onPopulation(Clock.getInstance().getClock(), engine.liveCountsBySpecies());
            }
        }
        if (removed > 0) {
            publishPending();
        }
        return removed;
    }

    /**
     * Whether the simulation is currently advancing by itself.
     *
     * @return true while running
     */
    public boolean isRunning() {
        return worker != null && !paused;
    }

    /**
     * The whole current run's population history: the part already written plus what is still buffered.
     *
     * @return the samples
     */
    public List<PopulationSample> snapshotSamples() {
        synchronized (runLock) {
            List<PopulationSample> all = new ArrayList<>();
            if (flushedAny && repo != null) {
                all.addAll(repo.loadRun(runId));
            }
            all.addAll(samples);
            return all;
        }
    }

    private void persist() {
        if (repo == null) {
            return;
        }
        try {
            synchronized (runLock) {
                if (flushSamples() && flushedAny) {
                    runId = "run-" + System.currentTimeMillis(); // next Start becomes a new run
                    flushedAny = false;
                }
            }
            repo.saveLastConfig(new ConfigSnapshot(SimulationConfig.getInstance().toMap()));
        } catch (Exception e) {
            e.printStackTrace(); // never block closing the window because of the database
        }
    }
}
