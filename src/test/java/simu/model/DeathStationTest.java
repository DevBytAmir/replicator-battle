package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class DeathStationTest {

    private static List<Replicator> population(int size, double deathRate) {
        List<Replicator> population = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            population.add(new Replicator(0, -1, -1, 0, 0.5, 0.0, deathRate, 1, 1, 1));
        }
        return population;
    }

    /** Random whose roll is always 40 (nextDouble() * 100). */
    private static Random rollOf40() {
        return new Random() {
            @Override
            public double nextDouble() {
                return 0.4;
            }
        };
    }

    @Test
    void deathRateOf100RemovesEveryReplicator() {
        List<Replicator> population = population(5, 100.0);

        new DeathStation().process(population, SimulationConfig.getInstance());

        assertEquals(0, population.size());
    }

    @Test
    void deathRateOf0RemovesNoReplicators() {
        List<Replicator> population = population(5, 0.0);

        new DeathStation().process(population, SimulationConfig.getInstance());

        assertEquals(5, population.size());
    }

    @Test
    void deathRollIgnoresEveryOtherTrait() {
        // Same roll for both. Only the death rate decides; attack, defense, hp and
        // reproduction are deliberately varied and must not change the outcome.
        Replicator dies = new Replicator(0, -1, -1, 0, 0.0, 0.0, 50.0, 100, 100, 100);
        Replicator survives = new Replicator(0, -1, -1, 0, 99.0, 0.0, 30.0, 0, 0, 0);
        List<Replicator> population = new ArrayList<>(List.of(dies, survives));

        new DeathStation(rollOf40()).process(population, SimulationConfig.getInstance());

        assertEquals(1, population.size());
        assertSame(survives, population.get(0));
    }
}
