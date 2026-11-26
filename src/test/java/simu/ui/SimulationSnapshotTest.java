package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SimulationSnapshotTest {

    @Test
    void gettersReturnTheValuesItWasBuiltWith() {
        SimulationSnapshot snapshot = new SimulationSnapshot(12.5, 3, 40);

        assertEquals(12.5, snapshot.getSimulatedTime());
        assertEquals(3, snapshot.getSpeciesId());
        assertEquals(40, snapshot.getLiveCount());
    }

    @Test
    void zeroLiveCountIsAllowed() {
        assertEquals(0, new SimulationSnapshot(0.0, 0, 0).getLiveCount());
    }

    @Test
    void negativeLiveCountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SimulationSnapshot(1.0, 0, -1));
    }
}
