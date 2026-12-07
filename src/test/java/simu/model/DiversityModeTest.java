package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DiversityModeTest {

    private static final int COMMON = 1;
    private static final int RARE = 2;
    private static final int RUNS = 40;
    private static final int TICKS = 150;

    private final SimulationConfig config = SimulationConfig.getInstance();

    @BeforeEach
    void setUp() {
        config.setCeilingMode(SimulationConfig.CeilingMode.ARENA_CULLING);
        config.setPairingMode(SimulationConfig.PairingMode.ANY);
        config.setCarryingCapacity(60);
    }

    @AfterEach
    void restoreDefaults() {
        config.setDiversityMode(SimulationConfig.DiversityMode.OFF);
        config.setCarryingCapacity(100);
        config.setPairingMode(SimulationConfig.PairingMode.NO_PARENT_CHILD);
    }

    private static Replicator member(int species, double attack) {
        return new Replicator(species, -1, -1, 0, 30.0, 0.0, 1.0, attack, 0, 0);
    }

    /** True if the weak, rare species is still alive after a whole run of births, fights and deaths. */
    private boolean rareSpeciesSurvives(long seed) {
        List<Replicator> population = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            population.add(member(COMMON, 10));
        }
        for (int i = 0; i < 5; i++) {
            population.add(member(RARE, 5));
        }
        Random random = new Random(seed);
        SpawnStation spawn = new SpawnStation(random);
        ArenaStation arena = new ArenaStation(new StrengthFormula(), random);
        DeathStation death = new DeathStation(random);
        for (int tick = 0; tick < TICKS; tick++) {
            population = spawn.process(population, config);
            population = arena.process(population, config);
            population = death.process(population, config);
        }
        return population.stream().anyMatch(r -> r.getSpeciesId() == RARE);
    }

    private int survivingRuns() {
        int survived = 0;
        for (long seed = 0; seed < RUNS; seed++) {
            if (rareSpeciesSurvives(seed)) {
                survived++;
            }
        }
        return survived;
    }

    @Test
    void withoutProtectionTheWeakRareSpeciesIsWipedOut() {
        config.setDiversityMode(SimulationConfig.DiversityMode.OFF);
        assertTrue(survivingRuns() <= RUNS / 4, "survived in " + survivingRuns() + " of " + RUNS);
    }

    @Test
    void withProtectionTheWeakRareSpeciesPersists() {
        config.setDiversityMode(SimulationConfig.DiversityMode.PROTECT_RARE_SPECIES);
        assertTrue(survivingRuns() >= RUNS * 3 / 4, "survived in " + survivingRuns() + " of " + RUNS);
    }

    @Test
    void protectionDoesNotChangeHowManyDiePerFight() {
        for (SimulationConfig.DiversityMode mode : SimulationConfig.DiversityMode.values()) {
            config.setDiversityMode(mode);
            List<Replicator> population = new ArrayList<>();
            for (int i = 0; i < 70; i++) {
                population.add(member(i % 7 == 0 ? RARE : COMMON, i % 7 == 0 ? 5 : 10));
            }
            int before = population.size();

            ArenaStation arena = new ArenaStation(new StrengthFormula(), new Random(3));
            int after = arena.process(population, config).size();

            assertEquals(before - before / 2, after, mode + " removed a different number");
        }
    }

    @Test
    void theSpareChanceFallsAsASpeciesGrows() {
        assertEquals(0.98, ArenaStation.spareChance(2, 100), 1e-9);
        assertEquals(0.10, ArenaStation.spareChance(90, 100), 1e-9);
        assertEquals(0.0, ArenaStation.spareChance(100, 100), 1e-9);
    }

    @Test
    void itIsOffByDefaultAndSurvivesSavingAndLoading() {
        assertEquals(SimulationConfig.DiversityMode.OFF, config.getDiversityMode());

        config.setDiversityMode(SimulationConfig.DiversityMode.PROTECT_RARE_SPECIES);
        var saved = config.toMap();
        config.setDiversityMode(SimulationConfig.DiversityMode.OFF);
        config.applyMap(saved);

        assertEquals(SimulationConfig.DiversityMode.PROTECT_RARE_SPECIES, config.getDiversityMode());
    }
}
