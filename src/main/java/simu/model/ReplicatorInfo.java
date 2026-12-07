package simu.model;

/**
 * A read-only view of one living replicator, for drawing it.
 *
 * @param id the replicator's id
 * @param speciesId its species
 * @param parentId the individual it was cloned from, or -1 for the seed
 * @param attack its attack
 * @param defense its defense
 * @param hp its hp
 * @param generation how many clonings separate it from the seed
 */
public record ReplicatorInfo(int id, int speciesId, int parentId, double attack, double defense, double hp,
        int generation) {

    /**
     * The combined score the Arena formula compares: attack plus defense plus hp.
     *
     * @return attack plus defense plus HP
     */
    public double strength() {
        return attack + defense + hp;
    }
}
