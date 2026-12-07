
package simu.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class SpawnStationTest {

    @Test
    void successfulRollCreatesCloneWithIdenticalTraits() {
        Random random = new Random() {
            @Override
            public double nextDouble() {
                return 0.0;
            }
        };

        SpawnStation station = new SpawnStation(random);

        Replicator parent = new Replicator(
            1, 2, -1, 3,
            80.0, 10.0, 5.0,
            20.0, 30.0, 100.0
        );

        // Simulate traits already changed by MutationStation.
        parent.setReproductionRate(75.0);
        parent.setMutationRate(15.0);
        parent.setDeathRate(8.0);
        parent.setAttack(25.0);
        parent.setDefense(35.0);
        parent.setHp(90.0);

        List<Replicator> population = new ArrayList<>();
        population.add(parent);

        station.process(population, SimulationConfig.getInstance());

        assertEquals(2, population.size());

        Replicator clone = population.get(1);

        assertNotEquals(parent.getId(), clone.getId());
        assertEquals(parent.getId(), clone.getParentId());

        assertEquals(parent.getSpeciesId(), clone.getSpeciesId());
        assertEquals(parent.getParentSpeciesId(), clone.getParentSpeciesId());

        assertEquals(parent.getReproductionRate(), clone.getReproductionRate());
        assertEquals(parent.getMutationRate(), clone.getMutationRate());
        assertEquals(parent.getDeathRate(), clone.getDeathRate());
        assertEquals(parent.getAttack(), clone.getAttack());
        assertEquals(parent.getDefense(), clone.getDefense());
        assertEquals(parent.getHp(), clone.getHp());

        assertEquals(parent.getGeneration() + 1, clone.getGeneration());
    }

    @Test
    void failedRollDoesNotCreateClone() {
        Random random = new Random() {
            @Override
            public double nextDouble() {
                return 0.99;
            }
        };

        SpawnStation station = new SpawnStation(random);

        Replicator parent = new Replicator(
            1, 2, -1, 0,
            50.0, 10.0, 5.0,
            20.0, 30.0, 100.0
        );

        List<Replicator> population = new ArrayList<>();
        population.add(parent);

        station.process(population, SimulationConfig.getInstance());

        assertEquals(1, population.size());
        assertSame(parent, population.get(0));
    }
}
