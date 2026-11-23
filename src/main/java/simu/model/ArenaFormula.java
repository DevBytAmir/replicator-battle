package simu.model;

import java.util.Random;

/**
 * Scores a replicator for Arena combat: given two paired replicators, the
 * higher score wins. Kept as a small, swappable interface so the actual
 * formula (which traits feed in, and how) can change without touching
 * {@code ArenaStation}.
 *
 * See issue #30.
 */
public interface ArenaFormula {

    /** Higher score wins. */
    double score(Replicator replicator);

    /**
     * Picks the winner of a fight between {@code a} and {@code b}. The higher
     * score wins; on an exact tie the winner is decided by a coin flip drawn
     * from {@code random}, so the result is reproducible for a seeded source.
     */
    default Replicator winner(Replicator a, Replicator b, Random random) {
        double scoreA = score(a);
        double scoreB = score(b);
        if (scoreA > scoreB) {
            return a;
        }
        if (scoreB > scoreA) {
            return b;
        }
        return random.nextBoolean() ? a : b;
    }
}
