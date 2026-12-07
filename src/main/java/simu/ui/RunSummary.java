package simu.ui;

import java.util.List;

import simu.model.SpeciesStats;

/**
 * What a run came to: its totals, the winning species and a few standouts.
 *
 * @param ticks the last tick reached
 * @param speciesCreated every species that ever lived, including the seed species
 * @param speciesAlive species still alive
 * @param kills Arena kills
 * @param culls removals for exceeding the carrying capacity
 * @param wiped replicators removed by soap
 * @param naturalDeaths deaths of natural causes
 * @param mutations mutations that created a new species
 * @param winner the species that came out on top
 * @param ranking up to five species, the winner first
 * @param awards the species that did best at each stat, in display order
 */
public record RunSummary(long ticks, int speciesCreated, int speciesAlive, int kills, int culls, int wiped, int naturalDeaths,
        int mutations, SpeciesLine winner, List<SpeciesLine> ranking, List<Award> awards) {

    /**
     * The species that did best at one thing.
     *
     * @param category what it was best at, e.g. "Strongest attack"
     * @param species the species
     * @param value the figure that earned it, already formatted
     */
    public record Award(String category, SpeciesLine species, String value) {
    }

    /**
     * One species' record over the run.
     *
     * @param speciesId the species
     * @param alive whether it is still alive
     * @param population its live count now (0 once extinct)
     * @param peakPopulation its largest live count
     * @param firstTick the tick it first appeared
     * @param lastTick the tick it went extinct, or the last tick reached if still alive
     * @param kills Arena kills by its members
     * @param lost members killed in the Arena or culled
     * @param naturalDeaths members that died of natural causes
     * @param offspring species that mutated from it
     * @param traits the average traits of its members when last seen alive, or null if never measured
     */
    public record SpeciesLine(int speciesId, boolean alive, int population, int peakPopulation, long firstTick,
            long lastTick, int kills, int lost, int naturalDeaths, int offspring, SpeciesStats traits) {

        /**
         * How many ticks the species existed for.
         *
         * @return the number of ticks
         */
        public long lifespan() {
            return lastTick - firstTick;
        }
    }
}
