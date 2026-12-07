package simu.model;

/**
 * Default {@link ArenaFormula}: a replicator's end strength is the sum of its
 * attack, defense and hp, all weighted equally. The higher strength wins the
 * fight.
 */
public class StrengthFormula implements ArenaFormula {

    /** Creates the formula. */
    public StrengthFormula() {
    }

    @Override
    public double score(Replicator replicator) {
        return replicator.getAttack() + replicator.getDefense() + replicator.getHp();
    }
}
