package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class StrengthFormulaTest {

    private static final double DELTA = 1e-9;

    private final ArenaFormula formula = new StrengthFormula();

    private static Replicator replicator(double attack, double defense, double hp) {
        return new Replicator(0, -1, -1, 0, 0.5, 0.0, 0.1, attack, defense, hp);
    }

    /** Random whose coin flip is fixed, so the tie-break can be exercised explicitly. */
    private static Random coin(boolean result) {
        return new Random() {
            @Override
            public boolean nextBoolean() {
                return result;
            }
        };
    }

    @Test
    void scoreIsSumOfAttackDefenseAndHp() {
        assertEquals(12.0, formula.score(replicator(5.0, 4.0, 3.0)), DELTA);
        assertEquals(0.0, formula.score(replicator(0.0, 0.0, 0.0)), DELTA);
    }

    @Test
    void higherStrengthWinsRegardlessOfArgumentOrder() {
        Replicator strong = replicator(9.0, 8.0, 7.0);
        Replicator weak = replicator(1.0, 2.0, 3.0);

        assertSame(strong, formula.winner(strong, weak, coin(true)));
        assertSame(strong, formula.winner(weak, strong, coin(true)));
        assertSame(strong, formula.winner(strong, weak, coin(false)));
        assertSame(strong, formula.winner(weak, strong, coin(false)));
    }

    @Test
    void exactTieIsDecidedByTheCoinFlip() {
        Replicator first = replicator(5.0, 5.0, 5.0);
        Replicator second = replicator(6.0, 4.0, 5.0);

        assertEquals(formula.score(first), formula.score(second), DELTA);
        assertSame(first, formula.winner(first, second, coin(true)));
        assertSame(second, formula.winner(first, second, coin(false)));
    }
}
