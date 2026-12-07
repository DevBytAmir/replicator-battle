package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import simu.model.SimulationConfig;
import simu.model.SimulationEvent;
import simu.model.SimulationEvent.Type;
import simu.model.SpeciesStats;

class RunStatisticsTest {

    private final SimulationConfig config = SimulationConfig.getInstance();
    private final RunStatistics stats = new RunStatistics();
    private final List<RunStatistics.End> ends = new ArrayList<>();

    @BeforeEach
    void setUp() {
        config.setTickInterval(1.0);
        config.setCarryingCapacity(100);
        config.setEndOnDominance(true);
        config.setMaxTicks(0);
        stats.setOnEnd(ends::add);
    }

    @AfterEach
    void restore() {
        config.setEndOnDominance(true);
        config.setMaxTicks(0);
    }

    private static SpeciesStats stat(int species, int count) {
        return new SpeciesStats(species, count, 1, 1, 1, 5, 5, 5, 2);
    }

    private void slice(int tick, Map<Integer, Integer> counts) {
        counts.forEach((id, n) -> stats.onSnapshot(new SimulationSnapshot(tick, id, n)));
        Map<Integer, SpeciesStats> alive = new java.util.TreeMap<>();
        counts.forEach((id, n) -> {
            if (n > 0) {
                alive.put(id, stat(id, n));
            }
        });
        stats.onSpeciesStats(alive);
    }

    private void event(int tick, Type type, int species, int other) {
        stats.onEvent(new SimulationEvent(tick, type, species, other));
    }

    @Test
    void nothingRecordedMeansNoSummary() {
        assertNull(stats.summarize());
        assertFalse(stats.hasData());
    }

    @Test
    void theLargestLivingSpeciesWinsAndTotalsAreCounted() {
        slice(10, Map.of(0, 5, 1, 12, 2, 3));
        event(10, Type.KILL, 1, 2);
        event(10, Type.KILL, 1, 0);
        event(10, Type.CULL, 0, -1);
        event(10, Type.DEATH, 2, -1);
        event(10, Type.MUTATION, 1, 0);

        RunSummary s = stats.summarize();

        assertEquals(1, s.winner().speciesId());
        assertEquals(12, s.winner().population());
        assertEquals(10, s.ticks());
        assertEquals(3, s.speciesCreated());
        assertEquals(3, s.speciesAlive());
        assertEquals(2, s.kills());
        assertEquals(1, s.culls());
        assertEquals(1, s.naturalDeaths());
        assertEquals(1, s.mutations());
        assertEquals(1, award(s, "Most Arena kills").species().speciesId());
        assertEquals(0, award(s, "Most species spawned").species().speciesId());
        assertEquals(List.of(1, 0, 2), s.ranking().stream().map(RunSummary.SpeciesLine::speciesId).toList());
    }

    private static RunSummary.Award award(RunSummary s, String category) {
        return s.awards().stream().filter(a -> a.category().equals(category)).findFirst().orElse(null);
    }

    private static SpeciesStats traits(int species, int count, double attack, double defense, double hp, double death) {
        return new SpeciesStats(species, count, 1, 1, death, attack, defense, hp, 1);
    }

    @Test
    void eachTraitAwardGoesToTheBestEstablishedSpeciesWithItsValue() {
        for (int species : new int[] {1, 2, 3}) {
            stats.onSnapshot(new SimulationSnapshot(10, species, 5));
        }
        stats.onSnapshot(new SimulationSnapshot(10, 4, 1));
        stats.onSpeciesStats(Map.of(
            1, traits(1, 5, 9, 2, 3, 0.5),
            2, traits(2, 5, 4, 8, 3, 0.1),
            3, traits(3, 5, 4, 2, 7, 0.9),
            4, traits(4, 1, 999, 999, 999, 0.0)));

        RunSummary s = stats.summarize();

        assertEquals(1, award(s, "Strongest attack").species().speciesId(), "a lone mutant with a huge attack doesn't count");
        assertEquals("9.00", award(s, "Strongest attack").value());
        assertEquals(2, award(s, "Toughest defense").species().speciesId());
        assertEquals(3, award(s, "Most HP").species().speciesId());
        assertEquals(2, award(s, "Hardiest (lowest death rate)").species().speciesId());
        assertEquals("0.10%", award(s, "Hardiest (lowest death rate)").value());
    }

    @Test
    void ifNoSpeciesEverGrewTheTraitAwardsFallBackToWhoeverWasMeasured() {
        stats.onSnapshot(new SimulationSnapshot(3, 0, 1));
        stats.onSpeciesStats(Map.of(0, traits(0, 1, 6, 1, 1, 1)));

        assertEquals(0, award(stats.summarize(), "Strongest attack").species().speciesId());
    }

    @Test
    void countAwardsAreLeftOutWhenNobodyEarnedThem() {
        slice(5, Map.of(0, 4));

        assertNull(award(stats.summarize(), "Most Arena kills"));
        assertNull(award(stats.summarize(), "Most species spawned"));
        assertEquals(0, award(stats.summarize(), "Largest population").species().speciesId());
    }

    @Test
    void theOlderSpeciesWinsATieOnPopulation() {
        slice(1, Map.of(0, 4));
        slice(5, Map.of(0, 4, 7, 4));

        assertEquals(0, stats.summarize().winner().speciesId());
    }

    @Test
    void whenEveryoneIsExtinctTheLastToDieWinsWithItsLastKnownTraits() {
        slice(3, Map.of(0, 2, 1, 2));
        slice(8, Map.of(0, 0, 1, 2));
        event(8, Type.EXTINCTION, 0, -1);
        slice(20, Map.of(0, 0, 1, 0));
        event(20, Type.EXTINCTION, 1, -1);

        RunSummary s = stats.summarize();

        assertEquals(1, s.winner().speciesId());
        assertFalse(s.winner().alive());
        assertEquals(20, s.winner().lastTick());
        assertNotNull(s.winner().traits(), "traits are kept after extinction");
        assertEquals(0, s.speciesAlive());
    }

    @Test
    void everythingDyingOutIsReportedOnceAndOnlyAfterLifeWasSeen() {
        stats.onSpeciesStats(Map.of());
        assertTrue(ends.isEmpty(), "an empty start is not an extinction");

        slice(5, Map.of(0, 3));
        slice(6, Map.of(0, 0));
        slice(7, Map.of(0, 0));

        assertEquals(1, ends.size());
        assertEquals(RunStatistics.EndKind.EXTINCTION, ends.get(0).kind());
    }

    @Test
    void holdingNinetyPercentFor250TicksEndsTheRunOnce() {
        for (int tick = 0; tick < 250; tick += 10) {
            slice(tick, Map.of(1, 95, 2, 5));
        }
        assertTrue(ends.isEmpty(), "not long enough yet");

        slice(250, Map.of(1, 95, 2, 5));
        slice(260, Map.of(1, 95, 2, 5));

        assertEquals(1, ends.size());
        assertEquals(RunStatistics.EndKind.DOMINANCE, ends.get(0).kind());
        assertTrue(ends.get(0).message().contains("Species 1"));
    }

    @Test
    void aDipBelowTheShareRestartsTheClock() {
        for (int tick = 0; tick < 200; tick += 10) {
            slice(tick, Map.of(1, 95, 2, 5));
        }
        slice(200, Map.of(1, 60, 2, 40));
        for (int tick = 210; tick < 400; tick += 10) {
            slice(tick, Map.of(1, 95, 2, 5));
        }

        assertTrue(ends.isEmpty());
    }

    @Test
    void dominanceIsIgnoredWhenSwitchedOffOrThePopulationIsTiny() {
        config.setEndOnDominance(false);
        for (int tick = 0; tick <= 400; tick += 10) {
            slice(tick, Map.of(1, 95, 2, 5));
        }
        assertTrue(ends.isEmpty());

        config.setEndOnDominance(true);
        RunStatistics tiny = new RunStatistics();
        tiny.setOnEnd(ends::add);
        for (int tick = 0; tick <= 400; tick += 10) {
            tiny.onSnapshot(new SimulationSnapshot(tick, 0, 1));
            tiny.onSpeciesStats(Map.of(0, stat(0, 1)));
        }
        assertTrue(ends.isEmpty(), "one replicator is not dominance");
    }

    @Test
    void reachingTheTickLimitIsReported() {
        config.setMaxTicks(500);

        stats.onRunLimitReached();

        assertEquals(RunStatistics.EndKind.LIMIT, ends.get(0).kind());
        assertTrue(ends.get(0).message().contains("500"));
    }

    @Test
    void resetForgetsTheRunAndLetsEndingsFireAgain() {
        slice(5, Map.of(0, 3));
        slice(6, Map.of(0, 0));
        assertEquals(1, ends.size());

        stats.onReset();
        assertNull(stats.summarize());
        slice(5, Map.of(0, 3));
        slice(6, Map.of(0, 0));

        assertEquals(2, ends.size());
    }

    @Test
    void wipesAreCountedSeparatelyAndCountAsLostMembers() {
        slice(5, Map.of(0, 6, 1, 3));
        event(6, Type.WIPE, 1, -1);
        event(6, Type.WIPE, 1, -1);
        event(6, Type.CULL, 0, -1);

        RunSummary s = stats.summarize();

        assertEquals(2, s.wiped());
        assertEquals(1, s.culls());
        assertEquals(2, s.ranking().stream().filter(l -> l.speciesId() == 1).findFirst().orElseThrow().lost());
    }
}
