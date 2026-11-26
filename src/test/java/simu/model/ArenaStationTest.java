package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ArenaStationTest {

    private final SimulationConfig config = SimulationConfig.getInstance();

    @BeforeEach
    void setCapacity() {
        config.setCarryingCapacity(4);
        config.setPairingMode(SimulationConfig.PairingMode.NO_PARENT_CHILD);
    }

    @AfterEach
    void restoreDefaults() {
        config.setCarryingCapacity(100);
        config.setPairingMode(SimulationConfig.PairingMode.NO_PARENT_CHILD);
    }

    /** A replicator with the given attack; all other stats are fixed. */
    private static Replicator fighter(double attack) {
        return new Replicator(0, -1, -1, 0, 0.5, 0.0, 0.1, attack, 0, 0);
    }

    private static List<Replicator> unrelated(int count) {
        List<Replicator> population = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            population.add(fighter(i + 1));
        }
        return population;
    }

    @Test
    void atCapacityNothingIsRemoved() {
        List<Replicator> population = unrelated(4);

        new ArenaStation(new StrengthFormula(), new Random(1)).process(population, config);

        assertEquals(4, population.size());
    }

    @Test
    void overCapacityEachPairLosesOneReplicator() {
        // 8 replicators, 4 pairs fight, so 4 survive: the population halves.
        List<Replicator> population = unrelated(8);

        new ArenaStation(new StrengthFormula(), new Random(1)).process(population, config);

        assertEquals(4, population.size());
    }

    @Test
    void oddLeftoverSurvivesUntouched() {
        // 5 replicators: 2 pairs fight, the 5th sits the round out. 5 - 2 = 3 survive.
        List<Replicator> population = unrelated(5);

        new ArenaStation(new StrengthFormula(), new Random(1)).process(population, config);

        assertEquals(3, population.size());
    }

    @Test
    void strongerReplicatorWinsTheFight() {
        config.setCarryingCapacity(1);
        Replicator strong = fighter(10);
        Replicator weak = fighter(1);
        List<Replicator> population = new ArrayList<>(List.of(weak, strong));

        new ArenaStation(new StrengthFormula(), new Random(1)).process(population, config);

        assertEquals(1, population.size());
        assertTrue(population.contains(strong));
    }

    @Test
    void parentAndChildNeverFightEachOther() {
        config.setCarryingCapacity(1);
        Replicator parent = fighter(5);
        // Child is a clone of parent: its parentId points at the parent.
        Replicator child = new Replicator(0, -1, parent.getId(), 1, 0.5, 0.0, 0.1, 5, 0, 0);
        List<Replicator> population = new ArrayList<>(List.of(parent, child));

        new ArenaStation(new StrengthFormula(), new Random(1)).process(population, config);

        // The only possible pair is related, so no fight happens.
        assertEquals(2, population.size());
    }

    @Test
    void anyModeLetsParentAndChildFight() {
        config.setCarryingCapacity(1);
        config.setPairingMode(SimulationConfig.PairingMode.ANY);
        Replicator parent = fighter(5);
        Replicator child = new Replicator(0, -1, parent.getId(), 1, 0.5, 0.0, 0.1, 5, 0, 0);
        List<Replicator> population = new ArrayList<>(List.of(parent, child));

        new ArenaStation(new StrengthFormula(), new Random(1)).process(population, config);

        // The pair fights, so one of the two is removed.
        assertEquals(1, population.size());
    }

    @Test
    void severeOvershootResolvesOverSeveralTicks() {
        // 240 against a capacity of 100: each round halves the population, so
        // it takes two rounds (240 -> 120 -> 60) to settle below the cap.
        config.setCarryingCapacity(100);
        List<Replicator> population = unrelated(240);
        ArenaStation station = new ArenaStation(new StrengthFormula(), new Random(1));

        station.process(population, config);
        assertEquals(120, population.size());

        station.process(population, config);
        assertEquals(60, population.size());
    }
}
