package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import simu.framework.Clock;
import simu.framework.Trace;

class SimulationEventsTest {

    private final SimulationConfig config = SimulationConfig.getInstance();
    private final List<SimulationEvent> events = new ArrayList<>();

    @BeforeEach
    void setUp() {
        Clock.getInstance().setClock(0);
        config.setTickInterval(1.0);
        config.setCarryingCapacity(2);
        Trace.setTraceLevel(Trace.Level.WAR);
    }

    @AfterEach
    void restore() {
        config.setCarryingCapacity(100);
    }

    private static Replicator of(int species, double attack, double deathRate) {
        return new Replicator(species, -1, -1, 0, 0.0, 0.0, deathRate, attack, 0, 0);
    }

    @Test
    void arenaReportsWhichSpeciesKilledWhich() {
        ArenaStation arena = new ArenaStation(new StrengthFormula(), new Random(1));
        arena.setEventSink(events::add);
        List<Replicator> population = new ArrayList<>(List.of(
            of(1, 1000, 0), of(2, 1, 0), of(1, 1000, 0), of(2, 1, 0)));

        arena.process(population, config);

        assertEquals(2, events.size());
        for (SimulationEvent e : events) {
            assertEquals(SimulationEvent.Type.KILL, e.type());
            assertEquals(1, e.speciesId());
            assertEquals(2, e.otherSpeciesId());
        }
    }

    @Test
    void deathStationReportsNaturalDeathsOnly() {
        DeathStation death = new DeathStation(new Random(1));
        death.setEventSink(events::add);
        List<Replicator> population = new ArrayList<>(List.of(of(3, 1, 100), of(4, 1, 0)));

        death.process(population, config);

        assertEquals(1, events.size());
        assertEquals(SimulationEvent.Type.DEATH, events.get(0).type());
        assertEquals(3, events.get(0).speciesId());
    }

    @Test
    void mutationReportsNewSpeciesAndItsParent() {
        MutationStation mutation = new MutationStation(new Random(1));
        mutation.setEventSink(events::add);
        Replicator mutant = new Replicator(0, -1, -1, 0, 50, 100, 10, 10, 10, 10);

        mutation.process(new ArrayList<>(List.of(mutant)), config);

        assertEquals(1, events.size());
        assertEquals(SimulationEvent.Type.MUTATION, events.get(0).type());
        assertEquals(mutant.getSpeciesId(), events.get(0).speciesId());
        assertEquals(0, events.get(0).otherSpeciesId());
    }

    @Test
    void speciesStatsAverageEachTrait() {
        MyEngine engine = new MyEngine(List.of());
        engine.setSimulationTime(1);
        engine.run();
        engine.getPopulation().clear();
        engine.getPopulation().add(of(7, 10, 0));
        engine.getPopulation().add(of(7, 30, 0));
        engine.getPopulation().add(of(8, 5, 0));

        SpeciesStats seven = engine.speciesStats().get(7);

        assertEquals(2, seven.count());
        assertEquals(20.0, seven.attack(), 1e-9);
        assertEquals(1, engine.speciesStats().get(8).count());
    }

    @Test
    void capturedStateRestoresPopulationClockAndLineage() {
        MyEngine engine = new MyEngine();
        engine.setSimulationTime(5);
        engine.run();
        EngineState saved = engine.captureState();
        assertNotNull(saved);
        assertFalse(saved.replicators().isEmpty());

        MyEngine restored = new MyEngine();
        Clock.getInstance().setClock(0);
        restored.restoreState(saved);

        assertEquals(saved.clock(), Clock.getInstance().getClock(), 1e-9);
        assertEquals(saved.replicators(), restored.captureState().replicators());
        assertEquals(saved.lineage(), restored.captureState().lineage());

        restored.setSimulationTime(saved.clock() + 3);
        restored.run();
        assertTrue(Clock.getInstance().getClock() > saved.clock(), "a restored engine keeps ticking");
    }

    @Test
    void engineThatNeverRanHasNothingToCapture() {
        assertEquals(null, new MyEngine().captureState());
    }

    @Test
    void savedStateIsACopyThatLaterChangesCannotAlter() {
        MyEngine engine = new MyEngine();
        engine.setSimulationTime(3);
        engine.run();
        EngineState saved = engine.captureState();
        int before = saved.replicators().size();

        engine.getPopulation().clear();

        assertEquals(before, saved.replicators().size());
        assertThrows(UnsupportedOperationException.class, () -> saved.lineage().put(99, 0));
    }

    @Test
    void runUntilProcessesEveryEventUpToTheTargetAndNoneAfterIt() {
        MyEngine engine = new MyEngine(List.of());
        List<Double> reported = new ArrayList<>();
        engine.addObserver((time, counts) -> reported.add(time));

        assertTrue(engine.runUntil(2.9));
        assertEquals(2.0, Clock.getInstance().getClock(), 1e-9, "the tick at 3.0 is after the target");
        assertFalse(engine.runUntil(2.95), "nothing left before the target");
        assertTrue(engine.runUntil(3.0));
        assertEquals(3.0, Clock.getInstance().getClock(), 1e-9);
        assertEquals(List.of(2.0, 3.0), reported, "observers hear once per call that did something");
    }

    @Test
    void eventsNameTheIndividualsInvolved() {
        ArenaStation arena = new ArenaStation(new StrengthFormula(), new Random(1));
        arena.setEventSink(events::add);
        Replicator strong = of(1, 1000, 0);
        Replicator weak = of(2, 1, 0);
        arena.process(new ArrayList<>(List.of(strong, weak, of(1, 1000, 0), of(2, 1, 0))), config);

        SimulationEvent kill = events.get(0);
        assertEquals(1, kill.speciesId());
        assertTrue(kill.replicatorId() >= 0 && kill.otherReplicatorId() >= 0);
        assertTrue(kill.replicatorId() != kill.otherReplicatorId());

        events.clear();
        DeathStation death = new DeathStation(new Random(1));
        death.setEventSink(events::add);
        Replicator doomed = of(3, 1, 100);
        death.process(new ArrayList<>(List.of(doomed)), config);
        assertEquals(doomed.getId(), events.get(0).replicatorId());
        assertEquals(-1, events.get(0).otherReplicatorId());
    }

    @Test
    void replicatorsListsEveryLivingReplicatorWithItsSpecies() {
        MyEngine engine = new MyEngine(List.of());
        engine.setSimulationTime(1);
        engine.run();
        engine.getPopulation().clear();
        Replicator a = of(7, 10, 0);
        Replicator b = of(8, 5, 0);
        engine.getPopulation().add(a);
        engine.getPopulation().add(b);

        List<ReplicatorInfo> infos = engine.replicators();

        assertEquals(2, infos.size());
        assertEquals(a.getId(), infos.get(0).id());
        assertEquals(7, infos.get(0).speciesId());
        assertEquals(8, infos.get(1).speciesId());
        assertEquals(10.0, infos.get(0).strength(), 1e-9);
    }

    @Test
    void aHugePopulationIsSampledEvenlyAndTheSameIndividualsEachTime() {
        MyEngine engine = new MyEngine(List.of());
        engine.setSimulationTime(1);
        engine.run();
        engine.getPopulation().clear();
        for (int i = 0; i < 1200; i++) {
            engine.getPopulation().add(of(0, 0, 1));
        }

        List<ReplicatorInfo> sample = engine.replicators(500);

        assertEquals(1200, engine.livePopulation());
        assertTrue(sample.size() <= 500 && sample.size() >= 300, "got " + sample.size());
        int stride = 3;
        assertTrue(sample.stream().allMatch(r -> r.id() % stride == 0));
        assertEquals(sample, engine.replicators(500), "the same individuals every time");
        assertEquals(1200, engine.replicators(5000).size(), "everything is sent when it fits");
    }

    private MyEngine engineWith(int replicators) {
        MyEngine engine = new MyEngine(List.of());
        engine.setSimulationTime(1);
        engine.run();
        engine.getPopulation().clear();
        for (int i = 0; i < replicators; i++) {
            engine.getPopulation().add(of(i % 3, 1, 0));
        }
        return engine;
    }

    @Test
    void wipeRemovesTheRequestedShareAndReportsEachOne() {
        MyEngine engine = engineWith(10);
        engine.addEventSink(events::add);

        int removed = engine.wipe(0.5, new Random(1));

        assertEquals(5, removed);
        assertEquals(5, engine.livePopulation());
        assertEquals(5, events.size());
        assertTrue(events.stream().allMatch(e -> e.type() == SimulationEvent.Type.WIPE && e.replicatorId() >= 0));
        assertEquals(5, events.stream().map(SimulationEvent::replicatorId).distinct().count());
    }

    @Test
    void wipeNeverRemovesTheLastReplicatorAndIgnoresNothingToDo() {
        MyEngine all = engineWith(6);
        assertEquals(5, all.wipe(1.0, new Random(1)), "even a full wipe leaves one alive");
        assertEquals(1, all.livePopulation());

        assertEquals(0, all.wipe(1.0, new Random(1)), "a lone replicator is safe");
        assertEquals(0, engineWith(8).wipe(0, new Random(1)));
        assertEquals(0, engineWith(0).wipe(0.5, new Random(1)));
        assertEquals(0, engineWith(8).wipe(-3, new Random(1)));
    }
}
