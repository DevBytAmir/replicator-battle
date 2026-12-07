package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SoftCeilingTest {

    private static final double DELTA = 1e-9;
    private static final double CEILING = 50.0;

    private final SimulationConfig config = SimulationConfig.getInstance();

    @AfterEach
    void restoreConfig() {
        config.setSoftCeiling(0);
        config.setMutationMagnitudeCap(25.0);
        config.setMutationMode(SimulationConfig.MutationMode.PER_STAT_INDEPENDENT);
    }

    @Test
    void softCeilingShrinksGainsOnlyWhenSet() {
        assertEquals(92.25, MutationStation.applySoftCeiling(90, 112.5, 100), DELTA); // on
        assertEquals(112.5, MutationStation.applySoftCeiling(90, 112.5, 0), DELTA);   // off
        assertEquals(70, MutationStation.applySoftCeiling(90, 70, 100), DELTA);       // loss unchanged
    }

    @Test
    void aTraitAlreadyAtOrAboveTheCeilingStopsGrowing() {
        assertEquals(60, MutationStation.applySoftCeiling(60, 70, CEILING), DELTA);
        assertEquals(CEILING, MutationStation.applySoftCeiling(CEILING, 55, CEILING), DELTA);
    }

    @Test
    void itIsOffByDefault() {
        assertEquals(0.0, config.getSoftCeiling(), DELTA);
    }

    @Test
    void negativeValuesMeanOff() {
        config.setSoftCeiling(-5);
        assertEquals(0.0, config.getSoftCeiling(), DELTA);
    }

    @Test
    void theSettingSurvivesSavingAndLoading() {
        config.setSoftCeiling(CEILING);
        Map<String, Double> saved = config.toMap();
        config.setSoftCeiling(0);

        config.applyMap(saved);

        assertEquals(CEILING, config.getSoftCeiling(), DELTA);
    }

    @Test
    void anOldSaveWithoutTheSettingLeavesItAlone() {
        config.setSoftCeiling(CEILING);
        config.applyMap(Map.of("tickInterval", 1.0));
        assertEquals(CEILING, config.getSoftCeiling(), DELTA);
    }

    /** Largest trait after one guaranteed mutation of a replicator sitting just under the ceiling. */
    private double largestTraitAfterOneMutation(long seed) {
        Replicator replicator = new Replicator(0, -1, -1, 0, 0.5, 100.0, 0.1, 49.0, 49.0, 49.0);
        new MutationStation(new Random(seed)).process(List.of(replicator), config);
        return Math.max(replicator.getAttack(), Math.max(replicator.getDefense(), replicator.getHp()));
    }

    @Test
    void traitsStayUnderTheCeilingInBothMutationModes() {
        for (SimulationConfig.MutationMode mode : SimulationConfig.MutationMode.values()) {
            config.setMutationMode(mode);

            // Without a ceiling, some of these mutations push a trait past 50: the test would be vacuous otherwise.
            config.setSoftCeiling(0);
            boolean someExceed = false;
            for (long seed = 0; seed < 50; seed++) {
                someExceed |= largestTraitAfterOneMutation(seed) > CEILING;
            }
            assertTrue(someExceed, mode + ": no mutation exceeded the ceiling even with it off");

            config.setSoftCeiling(CEILING);
            for (long seed = 0; seed < 50; seed++) {
                double largest = largestTraitAfterOneMutation(seed);
                assertTrue(largest <= CEILING + DELTA, mode + " seed " + seed + ": " + largest);
            }
        }
    }

    @Test
    void oneMutationNeverMovesATraitByMoreThanTheMagnitudeCap() {
        config.setMutationMagnitudeCap(10.0);
        config.setSoftCeiling(CEILING);
        MutationStation station = new MutationStation(new Random(5));
        Replicator replicator = new Replicator(0, -1, -1, 0, 0.5, 100.0, 0.1, 30.0, 30.0, 30.0);

        for (int tick = 0; tick < 500; tick++) {
            double attack = replicator.getAttack();
            double defense = replicator.getDefense();
            double hp = replicator.getHp();
            station.process(List.of(replicator), config);
            assertTrue(Math.abs(replicator.getAttack() - attack) <= attack * 0.10 + DELTA);
            assertTrue(Math.abs(replicator.getDefense() - defense) <= defense * 0.10 + DELTA);
            assertTrue(Math.abs(replicator.getHp() - hp) <= hp * 0.10 + DELTA);
        }
    }
}
