package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import simu.framework.Clock;
import simu.framework.Trace;
import simu.model.MyEngine;
import simu.model.SimulationConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
}
