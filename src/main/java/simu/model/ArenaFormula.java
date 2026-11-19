package simu.model;

/**
 * Scores a replicator for Arena combat: given two paired replicators, the
 * higher score wins. Kept as a small, swappable interface so the actual
 * formula (which traits feed in, and how) can change without touching
 * {@code ArenaStation}.
 *
 * See issue #30.
 */
public interface ArenaFormula {
    double score(Replicator replicator);
}
