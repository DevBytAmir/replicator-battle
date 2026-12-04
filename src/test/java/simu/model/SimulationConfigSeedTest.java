package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SimulationConfigSeedTest {

    @Test
    void percentSettingsAreClampedToZeroAndHundred() {
        SimulationConfig config = SimulationConfig.getInstance();
        config.setSeedMutationRate(150);
        assertEquals(100, config.getSeedMutationRate(), 1e-9);
        config.setSeedDeathRate(-5);
        assertEquals(0, config.getSeedDeathRate(), 1e-9);
    }

    @Test
    void statsAreFlooredAtZero() {
        SimulationConfig config = SimulationConfig.getInstance();
        config.setSeedAttack(-3);
        assertEquals(0, config.getSeedAttack(), 1e-9);
        config.setSeedAttack(4.5);
        assertEquals(4.5, config.getSeedAttack(), 1e-9);
    }

    @Test
    void speedIgnoresZeroAndNegativeValues() {
        SimulationConfig config = SimulationConfig.getInstance();
        config.setSimulationSpeed(20);
        config.setSimulationSpeed(0);
        config.setSimulationSpeed(-1);
        assertEquals(20, config.getSimulationSpeed(), 1e-9);
    }
}
