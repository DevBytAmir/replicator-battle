package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MutationStationTest {

    private static final double DELTA = 1e-9;

    private final SimulationConfig config = SimulationConfig.getInstance();

    @AfterEach
    void restoreMode() {
        config.setMutationMode(SimulationConfig.MutationMode.PER_STAT_INDEPENDENT);
    }

    @Test
    void mutationRateOf100AlwaysMutatesAttackDefenseAndHp() {
        Replicator replicator = new Replicator(0, -1, -1, 0, 0.5, 100.0, 0.1, 10.0, 10.0, 10.0);
        List<Replicator> population = List.of(replicator);

        new MutationStation(new Random(1)).process(population, config);

        assertNotEquals(10.0, replicator.getAttack());
        assertNotEquals(10.0, replicator.getDefense());
        assertNotEquals(10.0, replicator.getHp());
    }

    @Test
    void perStatRatesStayWithinZeroToOneHundred() {
        config.setMutationMode(SimulationConfig.MutationMode.PER_STAT_INDEPENDENT);
        Replicator replicator = new Replicator(0, -1, -1, 0, 99.0, 100.0, 99.0, 5, 5, 5);
        MutationStation station = new MutationStation(new Random(7));

        for (int tick = 0; tick < 500; tick++) {
            station.process(List.of(replicator), config);
            assertRate(replicator.getMutationRate());
            assertRate(replicator.getDeathRate());
            assertRate(replicator.getReproductionRate());
        }
    }

    @Test
    void perStatStatsNeverGoNegative() {
        config.setMutationMode(SimulationConfig.MutationMode.PER_STAT_INDEPENDENT);
        Replicator replicator = new Replicator(0, -1, -1, 0, 0.5, 100.0, 0.1, 0.5, 0.5, 0.5);
        MutationStation station = new MutationStation(new Random(3));

        for (int tick = 0; tick < 500; tick++) {
            station.process(List.of(replicator), config);
            assertTrue(replicator.getAttack() >= 0, "attack " + replicator.getAttack());
            assertTrue(replicator.getDefense() >= 0, "defense " + replicator.getDefense());
            assertTrue(replicator.getHp() >= 0, "hp " + replicator.getHp());
        }
    }

    @Test
    void allTogetherMutatesEveryTraitIndependently() {
        config.setMutationMode(SimulationConfig.MutationMode.ALL_TOGETHER);

        Replicator replicator = new Replicator(
            0, -1, -1, 0,
            50.0, 100.0, 50.0,
            10.0, 20.0, 30.0
        );

        new MutationStation(new Random(5)).process(
            List.of(replicator), config
        );

        // All traits should change after a successful ALL_TOGETHER roll.
        assertNotEquals(100.0, replicator.getMutationRate());
        assertNotEquals(50.0, replicator.getDeathRate());
        assertNotEquals(50.0, replicator.getReproductionRate());

        assertNotEquals(10.0, replicator.getAttack());
        assertNotEquals(20.0, replicator.getDefense());
        assertNotEquals(30.0, replicator.getHp());

        // Different random magnitudes mean the original ratios
        // should no longer be preserved.
        assertNotEquals(
            0.5,
            replicator.getAttack() / replicator.getDefense(),
            DELTA
        );
    }

    @Test
    void allTogetherRatesStayWithinZeroToOneHundred() {
        config.setMutationMode(SimulationConfig.MutationMode.ALL_TOGETHER);
        Replicator replicator = new Replicator(0, -1, -1, 0, 99.0, 100.0, 99.0, 5, 5, 5);
        MutationStation station = new MutationStation(new Random(11));

        for (int tick = 0; tick < 500; tick++) {
            station.process(List.of(replicator), config);
            assertRate(replicator.getReproductionRate());
            assertRate(replicator.getDeathRate());
            assertRate(replicator.getMutationRate());
        }
    }

    private static void assertRate(double rate) {
        assertTrue(rate >= MutationStation.MIN_RATE && rate <= MutationStation.MAX_RATE,
            "rate out of range: " + rate);
    }
}
