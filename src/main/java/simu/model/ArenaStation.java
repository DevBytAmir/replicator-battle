package simu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import simu.framework.Clock;

/**
 * Station 3 of 5. Only runs in the ARENA_CULLING ceiling mode, and is a no-op unless population exceeds carrying capacity. When
 * over capacity, shuffles the whole population and pairs it up at random
 * (never a replicator against its own {@code parentId}), one leftover (if
 * the count is odd) survives untouched. Each pair resolves via
 * {@link ArenaFormula}, the loser is removed. One round per tick, not a
 * repeat-until-under-capacity loop, the engine's normal tick cadence
 * provides the repetition: a severe overshoot crashes the population over
 * several ticks rather than trimming back to exactly the cap in one step.
 */
public class ArenaStation implements Station {

    private final ArenaFormula formula;
    private final Random random;
    private EventSink sink = event -> { };

    /**
     * Creates an Arena station that settles fights with {@code formula}.
     *
     * @param formula the formula that settles each fight
     */
    public ArenaStation(ArenaFormula formula) {
        this(formula, new Random());
    }

    ArenaStation(ArenaFormula formula, Random random) {
        this.formula = formula;
        this.random = random;
    }

    @Override
    public void setEventSink(EventSink sink) {
        this.sink = sink;
    }

    @Override
    public List<Replicator> process(List<Replicator> population, SimulationConfig config) {
        if (config.getCeilingMode() != SimulationConfig.CeilingMode.ARENA_CULLING
            || population.size() <= config.getCarryingCapacity()) {
            return population;
        }

        boolean forbidRelatives = config.getPairingMode() == SimulationConfig.PairingMode.NO_PARENT_CHILD;

        List<Replicator> remaining = new ArrayList<>(population);
        Collections.shuffle(remaining, random);

        Map<Integer, Integer> speciesCounts = new HashMap<>();
        for (Replicator r : population) {
            speciesCounts.merge(r.getSpeciesId(), 1, Integer::sum);
        }
        boolean protectRare = config.getDiversityMode() == SimulationConfig.DiversityMode.PROTECT_RARE_SPECIES;

        Set<Replicator> removed = new HashSet<>();
        while (remaining.size() >= 2) {
            Replicator first = remaining.remove(0);
            int partnerIndex = findPartner(first, remaining, forbidRelatives);
            if (partnerIndex < 0) {
                // Only parent/child relatives are left for this one: it sits the round out.
                continue;
            }
            Replicator second = remaining.remove(partnerIndex);
            Replicator winner = formula.winner(first, second, random);
            Replicator loser = winner == first ? second : first;
            if (protectRare && upsetsInFavourOfRarer(winner, loser, speciesCounts, population.size())) {
                loser = winner;
                winner = loser == first ? second : first;
            }
            removed.add(loser);
            sink.onEvent(new SimulationEvent(Clock.getInstance().getClock(),
                SimulationEvent.Type.KILL, winner.getSpeciesId(), loser.getSpeciesId(), winner.getId(), loser.getId()));
        }

        population.removeIf(removed::contains);
        return population;
    }

    /**
     * PROTECT_RARE_SPECIES: when the loser's species is the smaller of the two, the fight goes the other way with a
     * probability of one minus the loser species' share of the population (so 98% for a species holding 2%). Exactly
     * one replicator still dies per fight, so the population is held at capacity as before; the deaths just fall more
     * often on the common species.
     */
    private boolean upsetsInFavourOfRarer(Replicator winner, Replicator loser, Map<Integer, Integer> counts, int size) {
        int loserCount = counts.get(loser.getSpeciesId());
        if (loserCount >= counts.get(winner.getSpeciesId())) {
            return false;
        }
        return random.nextDouble() < spareChance(loserCount, size);
    }

    /** One minus a species' share of the population. */
    static double spareChance(int speciesCount, int populationSize) {
        return 1.0 - (double) speciesCount / populationSize;
    }

    /**
     * Index of the first candidate {@code first} may fight, or -1. When
     * {@code forbidRelatives} is false, any candidate qualifies.
     */
    private static int findPartner(Replicator first, List<Replicator> candidates, boolean forbidRelatives) {
        for (int i = 0; i < candidates.size(); i++) {
            if (!forbidRelatives || !isRelative(first, candidates.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean isRelative(Replicator a, Replicator b) {
        return a.getParentId() == b.getId() || b.getParentId() == a.getId();
    }
}
