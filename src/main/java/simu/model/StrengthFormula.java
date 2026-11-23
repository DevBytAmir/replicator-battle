package simu.model;

/**
 * Default {@link ArenaFormula}: a replicator's end strength is the sum of its
 * attack, defense and hp, all weighted equally. The higher strength wins the
 * fight.
 *
 * See issue #30.
 */
public class StrengthFormula implements ArenaFormula {

    @Override
    public double score(Replicator replicator) {
        return replicator.getAttack() + replicator.getDefense() + replicator.getHp();
    }
}
