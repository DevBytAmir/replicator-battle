package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import simu.framework.Clock;
import simu.framework.Trace;
import simu.model.SimulationConfig.CeilingMode;

class CeilingModesTest {

    private final SimulationConfig config = SimulationConfig.getInstance();

    @BeforeEach
    void setUp() {
        Clock.getInstance().setClock(0);
        config.setTickInterval(1.0);
        config.setCarryingCapacity(10);
        config.setCeilingMode(CeilingMode.ARENA_CULLING);
        Trace.setTraceLevel(Trace.Level.WAR);
    }

    @AfterEach
    void restoreDefaults() {
        config.setCarryingCapacity(100);
        config.setCeilingMode(CeilingMode.ARENA_CULLING);
        config.setSeedReproductionRate(1);
    }

    private static Replicator of(double reproduction, double deathRate, double strength) {
        return new Replicator(0, -1, -1, 0, reproduction, 0, deathRate, strength, 0, 0);
    }

    private static List<Replicator> population(int size, double reproduction, double deathRate) {
        List<Replicator> list = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            list.add(of(reproduction, deathRate, i + 1));
        }
        return list;
    }

    @Test
    void arenaDoesNothingInTheOtherModes() {
        for (CeilingMode mode : EnumSet.complementOf(EnumSet.of(CeilingMode.ARENA_CULLING))) {
            config.setCeilingMode(mode);
            List<Replicator> crowd = population(20, 0, 0);

            new ArenaStation(new StrengthFormula(), new Random(1)).process(crowd, config);

            assertEquals(20, crowd.size(), mode + " must leave the Arena idle");
        }
    }

    @Test
    void spawnIsUnchangedByDefault() {
        List<Replicator> crowd = population(10, 100, 0);

        new SpawnStation(new Random(1)).process(crowd, config);

        assertEquals(20, crowd.size(), "every replicator reproduces; the Arena mode doesn't limit births");
    }

    @Test
    void throttleStopsBirthsAtCapacityAndAllowsThemWellBelowIt() {
        config.setCeilingMode(CeilingMode.REPRODUCTION_THROTTLE);

        List<Replicator> full = population(10, 100, 0);
        new SpawnStation(new Random(1)).process(full, config);
        assertEquals(10, full.size());

        config.setCarryingCapacity(1000);
        List<Replicator> sparse = population(10, 100, 0);
        new SpawnStation(new Random(1)).process(sparse, config);
        assertTrue(sparse.size() > 10, "a nearly empty arena still grows");
    }

    @Test
    void hardCapNeverLetsSpawningExceedCapacity() {
        config.setCeilingMode(CeilingMode.HARD_CAP);

        List<Replicator> room = population(8, 100, 0);
        new SpawnStation(new Random(1)).process(room, config);
        assertEquals(10, room.size(), "only the free slots are filled");

        List<Replicator> full = population(10, 100, 0);
        new SpawnStation(new Random(1)).process(full, config);
        assertEquals(10, full.size());
    }

    @Test
    void randomCullTrimsToCapacityAndReportsEachCull() {
        config.setCeilingMode(CeilingMode.RANDOM_CULL);
        List<SimulationEvent> events = new ArrayList<>();
        CullStation cull = new CullStation(new StrengthFormula(), new Random(1));
        cull.setEventSink(events::add);
        List<Replicator> crowd = population(14, 0, 0);

        cull.process(crowd, config);

        assertEquals(10, crowd.size());
        assertEquals(4, events.size());
        assertTrue(events.stream().allMatch(e -> e.type() == SimulationEvent.Type.CULL));
    }

    @Test
    void weakestFirstCullRemovesTheLowestStrengths() {
        config.setCeilingMode(CeilingMode.WEAKEST_FIRST_CULL);
        List<Replicator> crowd = population(13, 0, 0);

        new CullStation(new StrengthFormula(), new Random(1)).process(crowd, config);

        assertEquals(10, crowd.size());
        assertEquals(4.0, crowd.stream().mapToDouble(Replicator::getAttack).min().orElseThrow(), 1e-9,
            "strengths 1, 2 and 3 were removed");
    }

    @Test
    void cullingIsIdleUnderCapacityAndInOtherModes() {
        config.setCeilingMode(CeilingMode.RANDOM_CULL);
        List<Replicator> fits = population(10, 0, 0);
        new CullStation(new StrengthFormula(), new Random(1)).process(fits, config);
        assertEquals(10, fits.size());

        config.setCeilingMode(CeilingMode.HARD_CAP);
        List<Replicator> crowd = population(20, 0, 0);
        new CullStation(new StrengthFormula(), new Random(1)).process(crowd, config);
        assertEquals(20, crowd.size());
    }

    @Test
    void densityDependentDeathClimbsToTheReproductionRateAtCapacity() {
        config.setCarryingCapacity(20);

        List<Replicator> byDefault = population(20, 100, 0);
        new DeathStation(new Random(1)).process(byDefault, config);
        assertEquals(20, byDefault.size(), "with a 0% death rate nobody dies in the other modes");

        config.setCeilingMode(CeilingMode.DENSITY_DEPENDENT_DEATH);
        List<Replicator> crowded = population(20, 100, 0);
        new DeathStation(new Random(1)).process(crowded, config);
        assertTrue(crowded.isEmpty(), "at capacity the death rate has risen to the 100% reproduction rate");
    }

    @Test
    void effectiveDeathRateScalesWithCrowdingAndNeverPunishesTheAlreadyDoomed() {
        Replicator breeder = of(60, 20, 1);
        assertEquals(20.0, DeathStation.effectiveDeathRate(breeder, 0), 1e-9);
        assertEquals(40.0, DeathStation.effectiveDeathRate(breeder, 0.5), 1e-9);
        assertEquals(60.0, DeathStation.effectiveDeathRate(breeder, 1), 1e-9);

        Replicator doomed = of(10, 50, 1);
        assertEquals(50.0, DeathStation.effectiveDeathRate(doomed, 1), 1e-9);
        assertEquals(100.0, DeathStation.effectiveDeathRate(of(100, 90, 1), 5), 1e-9, "capped at 100%");
    }

    @Test
    void densityDependentDeathSettlesAWholeSimulationNearCapacityInsteadOfRunningAway() {
        config.setCarryingCapacity(50);
        config.setCeilingMode(CeilingMode.DENSITY_DEPENDENT_DEATH);
        AtomicInteger peak = new AtomicInteger();
        AtomicInteger last = new AtomicInteger();
        Clock.getInstance().setClock(0);
        MyEngine engine = new MyEngine();
        engine.addObserver((time, counts) -> {
            int total = counts.values().stream().mapToInt(Integer::intValue).sum();
            peak.accumulateAndGet(total, Math::max);
            last.set(total);
        });
        // Start from a founding population: a lone founder can die out by chance before it ever breeds.
        engine.setSimulationTime(1);
        engine.run();
        engine.getPopulation().clear();
        for (int i = 0; i < 40; i++) {
            engine.getPopulation().add(new Replicator(0, -1, -1, 0, 25, 0, 1, 1, 1, 1));
        }
        engine.setSimulationTime(400);

        engine.run();

        assertTrue(peak.get() < 50 * 3, "peaked at " + peak.get() + " for a capacity of 50");
        assertTrue(last.get() > 10, "the population survives, near the capacity (ended at " + last.get() + ")");
    }

    @Test
    void ceilingModeSurvivesASaveAndLoadOfTheConfig() {
        config.setCeilingMode(CeilingMode.WEAKEST_FIRST_CULL);
        var saved = config.toMap();

        config.setCeilingMode(CeilingMode.ARENA_CULLING);
        config.applyMap(saved);

        assertEquals(CeilingMode.WEAKEST_FIRST_CULL, config.getCeilingMode());
    }

    @Test
    void cappingModesKeepAWholeSimulationAtOrNearCapacity() {
        config.setSeedReproductionRate(60);
        config.setSeedDeathRate(0);
        for (CeilingMode mode : List.of(CeilingMode.ARENA_CULLING, CeilingMode.REPRODUCTION_THROTTLE,
            CeilingMode.HARD_CAP, CeilingMode.RANDOM_CULL, CeilingMode.WEAKEST_FIRST_CULL)) {
            config.setCeilingMode(mode);
            Clock.getInstance().setClock(0);
            AtomicInteger peak = new AtomicInteger();
            MyEngine engine = new MyEngine();
            engine.addObserver((time, counts) ->
                peak.accumulateAndGet(counts.values().stream().mapToInt(Integer::intValue).sum(), Math::max));
            engine.setSimulationTime(60);

            engine.run();

            assertTrue(peak.get() > 1, mode + " should let the population grow");
            if (mode == CeilingMode.HARD_CAP || mode == CeilingMode.RANDOM_CULL
                || mode == CeilingMode.WEAKEST_FIRST_CULL) {
                assertTrue(peak.get() <= 10, mode + " exceeded capacity at " + peak.get());
            } else if (mode == CeilingMode.REPRODUCTION_THROTTLE) {
                // Each birth is a chance roll, so a tick can overshoot by a few; it must stay close.
                assertTrue(peak.get() <= 15, mode + " overshot to " + peak.get());
            }
        }
        config.setSeedDeathRate(0.1);
    }

    @Test
    void runLimitAndDominanceSettingsSurviveASaveAndLoadOfTheConfig() {
        config.setMaxTicks(25000);
        config.setEndOnDominance(false);
        var saved = config.toMap();

        config.setMaxTicks(0);
        config.setEndOnDominance(true);
        config.applyMap(saved);

        assertEquals(25000, config.getMaxTicks());
        assertFalse(config.isEndOnDominance());
        config.setMaxTicks(0);
        config.setEndOnDominance(true);
    }

    @Test
    void aNegativeTickLimitMeansNoLimit() {
        config.setMaxTicks(-5);

        assertEquals(0, config.getMaxTicks());
    }
}
