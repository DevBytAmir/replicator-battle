package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArenaEffectTest {

    @Test
    void everythingIsOnByDefaultExceptExplosions() {
        assertFalse(ArenaEffect.defaults().contains(ArenaEffect.EXPLOSIONS));
        assertEquals(ArenaEffect.values().length - 1, ArenaEffect.defaults().size());
    }

    @Test
    void everyEffectHasADistinctMenuLabel() {
        Set<String> labels = new HashSet<>();
        for (ArenaEffect effect : ArenaEffect.values()) {
            assertTrue(!effect.label().isBlank());
            labels.add(effect.label());
        }
        assertEquals(ArenaEffect.values().length, labels.size());
    }
}
