package simu.model;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class SoftCeilingTest {

    @Test
    void softCeilingShrinksGainsOnlyWhenSet() {
        assertEquals(92.25, MutationStation.applySoftCeiling(90, 112.5, 100), 1e-9); // on
        assertEquals(112.5, MutationStation.applySoftCeiling(90, 112.5, 0), 1e-9);   // off
        assertEquals(70, MutationStation.applySoftCeiling(90, 70, 100), 1e-9);       // loss unchanged
    }
}
