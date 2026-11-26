package simu.model;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class MutationStationTest {

    @Test
    void mutationRateOf100AlwaysMutatesAttackDefenseAndHp() {
        Replicator replicator = new Replicator(0, -1, -1, 0, 0.5, 100.0, 0.1, 10.0, 10.0, 10.0);
        List<Replicator> population = List.of(replicator);

        new MutationStation().process(population, SimulationConfig.getInstance());

        assertNotEquals(10.0, replicator.getAttack());
        assertNotEquals(10.0, replicator.getDefense());
        assertNotEquals(10.0, replicator.getHp());
    }
}
