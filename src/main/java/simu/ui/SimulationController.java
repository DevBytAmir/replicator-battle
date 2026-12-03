package simu.ui;

import javafx.application.Platform;
import simu.framework.Clock;
import simu.model.MyEngine;
import simu.model.SimulationConfig;

import simu.data.ConfigSnapshot;
import simu.data.PopulationSample;
import simu.data.SimulationRepository;
import java.util.ArrayList;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;

/**
 * Bridges {@code MyEngine} (background thread) and the JavaFX views.
 *
 * The engine's run() has no pause hook, so the worker calls it repeatedly
 * for short time slices and checks the control flags between slices. The
 * slice length is read from {@link SimulationConfig#getSimulationSpeed()}
 * on every iteration, so speed changes apply on the next slice.
 *
 * Only the worker thread touches the engine. Snapshots are queued and
 * delivered to listeners on the UI executor (JavaFX thread by default).
 *
 * See issue #25.
 */
public class SimulationController {

    /** Wall-clock length of one slice, in seconds, before applying speed. */
    private static final double SLICE_WALL_SECONDS = 0.05;

    private final MyEngine engine;
    private final Executor uiExecutor;
    private final List<SimulationListener> listeners = new CopyOnWriteArrayList<>();
    private final ConcurrentLinkedQueue<SimulationSnapshot> pending = new ConcurrentLinkedQueue<>();

    // Worker-thread only: species seen so far, so extinct species get a 0 point once.
    private final Set<Integer> knownSpecies = new HashSet<>();

    private final SimulationRepository repo;

    // Filled on the worker thread, read in stop() only after the worker has been joined.
    private final List<PopulationSample> samples = new ArrayList<>();
    private String runId = "run-" + System.currentTimeMillis();


    private volatile boolean paused = true;
    private volatile boolean stepRequested = false;
    private volatile Thread worker;

    public SimulationController(MyEngine engine) {
        this(engine, Platform::runLater, null);
    }

    public SimulationController(MyEngine engine, SimulationRepository repo) {
        this(engine, Platform::runLater, repo);
    }

    public SimulationController(MyEngine engine, Executor uiExecutor) {
        this(engine, uiExecutor, null);
    }

    /** @param uiExecutor runs listener notifications; the UI thread in the app. */
    public SimulationController(MyEngine engine, Executor uiExecutor, SimulationRepository repo) {
        this.engine = engine;
        this.uiExecutor = uiExecutor;
        this.repo = repo;
        engine.addObserver(this::onPopulation);
    }

    public void addListener(SimulationListener listener) {
        listeners.add(listener);
    }

    /** Starts (or resumes) the simulation from its current time. */
    public synchronized void start() {
        paused = false;
        ensureWorker();
    }

    public void pause() {
        paused = true;
    }

    public void resume() {
        start();
    }

    /** Stops the worker. The next start() continues from the current simulated time. */
    public synchronized void stop() {
        Thread old = worker;
        worker = null;
        if (old != null) {
            try {
                old.join();// wait out the current slice so two threads never drive the engine
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        persist();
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
        while (Thread.currentThread() == worker) {
            if (stepRequested) {
                stepRequested = false;
                engine.setSimulationTime(engine.nextEventTime());
                engine.run();
            } else if (paused) {
                sleep(50);
                continue;
            } else {
                double speed = SimulationConfig.getInstance().getSimulationSpeed();
                engine.setSimulationTime(
                    Clock.getInstance().getClock() + speed * SLICE_WALL_SECONDS);
                engine.run();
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
        for (Integer id : knownSpecies) {
            if (!liveCounts.containsKey(id)) {
                pending.add(new SimulationSnapshot(time, id, 0));
                samples.add(new PopulationSample(time, id, 0));
            }
        }
    }

    private void publishPending() {
        if (!pending.isEmpty()) {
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
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void persist() {
        if (repo == null) {
            return;
        }
        try {
            if (!samples.isEmpty()) {
                repo.saveRun(runId, new ArrayList<>(samples));
                samples.clear();
                runId = "run-" + System.currentTimeMillis(); // next Start becomes a new run
            }
            repo.saveLastConfig(new ConfigSnapshot(SimulationConfig.getInstance().toMap()));
        } catch (Exception e) {
            e.printStackTrace(); // never block closing the window because of the database
        }
    }

    public void fastForward() {
        SimulationConfig.getInstance().setSimulationSpeed(1000.0); //placeholder value, can be changed later
    }
}
