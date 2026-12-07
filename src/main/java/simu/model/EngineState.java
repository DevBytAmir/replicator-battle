package simu.model;

import java.util.List;
import java.util.Map;

/**
 * A full, restorable snapshot of a simulation: the clock, every living replicator, the species
 * lineage (with colors) and the id counters, so a saved run can be resumed exactly.
 *
 * @param clock the simulated time of the snapshot
 * @param nextReplicatorId the id the next new replicator gets
 * @param nextSpeciesId the id the next mutation gets
 * @param lineage species id to parent species id
 * @param colors species id to "#RRGGBB"
 * @param replicators every living replicator
 */
public record EngineState(double clock, int nextReplicatorId, int nextSpeciesId,
        Map<Integer, Integer> lineage, Map<Integer, String> colors, List<ReplicatorState> replicators) {

    /**
     * Copies the maps and the list, so a state can never change after it has been created.
     */
    public EngineState {
        lineage = Map.copyOf(lineage);
        colors = Map.copyOf(colors);
        replicators = List.copyOf(replicators);
    }

    /**
     * One replicator's complete state.
     *
     * @param id the replicator's id
     * @param speciesId its species
     * @param parentSpeciesId the species it mutated from
     * @param parentId the individual it was cloned from
     * @param generation its generation number
     * @param birthTime when it was created
     * @param reproductionRate reproduction rate (%)
     * @param mutationRate mutation rate (%)
     * @param deathRate death rate (%)
     * @param attack attack
     * @param defense defense
     * @param hp hp
     */
    public record ReplicatorState(int id, int speciesId, int parentSpeciesId, int parentId, int generation,
            double birthTime, double reproductionRate, double mutationRate, double deathRate,
            double attack, double defense, double hp) {
    }
}
