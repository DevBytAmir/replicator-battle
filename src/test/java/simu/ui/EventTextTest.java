package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import simu.model.SimulationEvent;
import simu.model.SimulationEvent.Type;

class EventTextTest {

    private static String describe(Type type, int species, int other) {
        return EventText.describe(new SimulationEvent(1.0, type, species, other));
    }

    @Test
    void killNamesKillerAndVictim() {
        assertEquals("Species 3 killed Species 7", describe(Type.KILL, 3, 7));
    }

    @Test
    void killWithinASpeciesIsSaidSo() {
        assertEquals("Species 3 killed one of its own kind", describe(Type.KILL, 3, 3));
    }

    @Test
    void deathMutationAndExtinctionAreDescribed() {
        assertEquals("Species 4 died of natural causes", describe(Type.DEATH, 4, -1));
        assertEquals("Species 9 mutated from Species 4", describe(Type.MUTATION, 9, 4));
        assertEquals("Species 4 went extinct", describe(Type.EXTINCTION, 4, -1));
        assertEquals("Species 4 was culled for exceeding capacity", describe(Type.CULL, 4, -1));
    }

    @Test
    void wipeSaysSoapDidIt() {
        assertEquals("Species 4 was wiped away by soap", describe(Type.WIPE, 4, -1));
    }
}
