package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import simu.framework.Clock;
import simu.framework.Trace;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MyEngineTest {

    @BeforeEach
    void resetSharedState() {
        // Clock is a shared singleton; each run starts from time 0.
        Clock.getInstance().setClock(0);
        SimulationConfig.getInstance().setTickInterval(1.0);
        // Engine tracing is only printed at INFO, so WAR keeps the test output quiet.
        Trace.setTraceLevel(Trace.Level.WAR);
    }

    /** A station that records its name each time it runs. */
    private static Station recorder(String name, List<String> log) {
        return (population, config) -> {
            log.add(name);
            return population;
        };
    }

    @Test
    void stationsRunInTheConfiguredOrderEveryTick() {
        List<String> log = new ArrayList<>();
        List<Station> stations = List.of(
            recorder("mutate", log),
            recorder("spawn", log),
            recorder("arena", log),
            recorder("death", log));
        MyEngine engine = new MyEngine(stations);
        engine.setSimulationTime(10);

        engine.run();

        assertFalse(log.isEmpty());
        assertEquals(0, log.size() % 4, "stations must run as whole ticks");
        for (int i = 0; i < log.size(); i += 4) {
            assertEquals(List.of("mutate", "spawn", "arena", "death"), log.subList(i, i + 4));
        }
    }

    @Test
    void populationStaysBoundedOverALongRun() {
        int capacity = SimulationConfig.getInstance().getCarryingCapacity();
        // Seeded stations so the run is repeatable.
        MyEngine engine = new MyEngine(List.of(
            new MutationStation(new Random(1)),
            new SpawnStation(new Random(2)),
            new ArenaStation(new StrengthFormula(), new Random(3)),
            new DeathStation(new Random(4))));
        engine.setSimulationTime(200);

        engine.run();

        int size = engine.getPopulation().size();
        assertTrue(size > 0, "population died out");
        // The arena caps growth: after 200 ticks the population must sit near
        // the carrying capacity, not grow without limit.
        assertTrue(size <= 2 * capacity, "population unbounded: " + size);
    }
}
