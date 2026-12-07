package simu.model;

/**
 * Something that happened to a species during a tick: used by the UI's event log.
 *
 * @param time the simulated time it happened
 * @param type what kind of event it is
 * @param speciesId the actor: the killer, the species that died, or the new species
 * @param otherSpeciesId the victim for a KILL, the parent for a MUTATION, otherwise -1
 */
public record SimulationEvent(double time, Type type, int speciesId, int otherSpeciesId) {

    /** What kind of event this is. */
    public enum Type {
        /** A replicator of {@code speciesId} beat and removed one of {@code otherSpeciesId} in the Arena. */
        KILL,
        /** A replicator of {@code speciesId} died of natural causes. */
        DEATH,
        /** {@code speciesId} was created by a mutation of {@code otherSpeciesId}. */
        MUTATION,
        /** A replicator of {@code speciesId} was removed for exceeding the carrying capacity. */
        CULL,
        /** The last living replicator of {@code speciesId} is gone. */
        EXTINCTION
    }
}
