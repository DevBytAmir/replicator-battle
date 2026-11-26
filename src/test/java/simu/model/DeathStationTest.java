package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeathStationTest {

    private static List<Replicator> population(int size, double deathRate) {
        List<Replicator> population = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            population.add(new Replicator(0, -1, -1, 0, 0.5, 0.0, deathRate, 1, 1, 1));
        }
        return population;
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
}
