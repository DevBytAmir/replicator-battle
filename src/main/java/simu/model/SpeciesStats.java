package simu.model;

/**
 * Immutable per-species aggregate: live count plus the average of every trait.
 *
 * @param speciesId the species
 * @param count live replicators of the species
 * @param reproductionRate average reproduction rate (%)
 * @param mutationRate average mutation rate (%)
 * @param deathRate average death rate (%)
 * @param attack average attack
 * @param defense average defense
 * @param hp average hp
 * @param generation average generation number
 */
public record SpeciesStats(int speciesId, int count, double reproductionRate, double mutationRate,
        double deathRate, double attack, double defense, double hp, double generation) {
}
