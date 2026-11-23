package simu.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Random;
import org.junit.jupiter.api.Test;

class NetGrowthFormulaTest {

    private static final double DELTA = 1e-9;

    private final ArenaFormula formula = new NetGrowthFormula();

    private static Replicator replicator(double reproductionRate, double deathRate) {
        return new Replicator(0, -1, -1, 0, reproductionRate, 0.0, deathRate);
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
    void scoreIsReproductionRateMinusDeathRate() {
        assertEquals(0.7, formula.score(replicator(0.9, 0.2)), DELTA);
        assertEquals(-0.3, formula.score(replicator(0.1, 0.4)), DELTA);
        assertEquals(0.0, formula.score(replicator(0.5, 0.5)), DELTA);
    }

    @Test
    void higherScoreWinsRegardlessOfArgumentOrder() {
        Replicator strong = replicator(0.9, 0.1);
        Replicator weak = replicator(0.3, 0.2);

        assertSame(strong, formula.winner(strong, weak, coin(true)));
        assertSame(strong, formula.winner(weak, strong, coin(true)));
        assertSame(strong, formula.winner(strong, weak, coin(false)));
        assertSame(strong, formula.winner(weak, strong, coin(false)));
    }

    @Test
    void exactTieIsDecidedByTheCoinFlip() {
        Replicator first = replicator(0.5, 0.2);
        Replicator second = replicator(0.6, 0.3);

        assertEquals(formula.score(first), formula.score(second), DELTA);
        assertSame(first, formula.winner(first, second, coin(true)));
        assertSame(second, formula.winner(first, second, coin(false)));
    }
}
