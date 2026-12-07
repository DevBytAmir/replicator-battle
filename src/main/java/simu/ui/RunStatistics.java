package simu.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.ToDoubleFunction;

import simu.model.SimulationConfig;
import simu.model.SimulationEvent;
import simu.model.SpeciesStats;

/**
 * Remembers every species over a run, so a results screen can name the winner, and decides when a
 * run has effectively ended: it hit the tick limit, every species died out, or one species has
 * dominated the population for a long stretch ("peace"). Each ending is reported once per run.
 */
public class RunStatistics implements SimulationListener {

    /** Creates empty statistics, ready to be registered as a listener. */
    public RunStatistics() {
    }

    /** Share of the living population the top species must hold for it to count as dominating. */
    static final double DOMINANCE_SHARE = 0.9;
    /** How many consecutive ticks that share must be held. */
    static final long DOMINANCE_TICKS = 250;
    /** A population this small can be dominated by chance, so it never counts. */
    private static final int DOMINANCE_MIN_POPULATION = 10;

    /** How a run ended. */
    public enum EndKind {
        /** The tick limit was reached. */
        LIMIT,
        /** Every replicator died. */
        EXTINCTION,
        /** One species held most of the population for long enough. */
        DOMINANCE
    }

    /**
     * A run ending.
     *
     * @param kind which ending it was
     * @param message a sentence for the results screen
     */
    public record End(EndKind kind, String message) {
    }

    private static final int TOP_N = 5;
    /** Species that never reached this many members are left out of the trait awards. */
    private static final int ESTABLISHED_PEAK = 3;

    private final Map<Integer, Record> records = new HashMap<>();
    private final SimulationConfig config = SimulationConfig.getInstance();
    private Consumer<End> onEnd = end -> { };
    private long latestTick;
    private int kills;
    private int culls;
    private int wiped;
    private int naturalDeaths;
    private int mutations;
    private boolean sawLife;
    private boolean reportedExtinction;
    private boolean reportedDominance;
    private long dominanceSince = -1;

    /**
     * Sets what happens when the run reaches one of its endings.
     *
     * @param onEnd receives the ending when it happens
     */
    public void setOnEnd(Consumer<End> onEnd) {
        this.onEnd = onEnd;
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
        latestTick = Ticks.of(snapshot.getSimulatedTime());
        Record r = record(snapshot.getSpeciesId(), latestTick);
        r.population = snapshot.getLiveCount();
        r.peak = Math.max(r.peak, r.population);
        r.lastTick = latestTick;
    }

    @Override
    public void onSpeciesStats(Map<Integer, SpeciesStats> stats) {
        stats.values().forEach(s -> record(s.speciesId(), latestTick).traits = s);

        int total = 0;
        SpeciesStats top = null;
        for (SpeciesStats s : stats.values()) {
            total += s.count();
            if (top == null || s.count() > top.count()) {
                top = s;
            }
        }
        if (total > 0) {
            sawLife = true;
        } else if (sawLife && !reportedExtinction) {
            reportedExtinction = true;
            onEnd.accept(new End(EndKind.EXTINCTION, "Every species died out at tick " + latestTick + "."));
        }
        checkDominance(top, total);
    }

    @Override
    public void onEvent(SimulationEvent e) {
        long tick = Ticks.of(e.time());
        switch (e.type()) {
            case KILL -> {
                kills++;
                record(e.speciesId(), tick).kills++;
                record(e.otherSpeciesId(), tick).lost++;
            }
            case CULL -> {
                culls++;
                record(e.speciesId(), tick).lost++;
            }
            case WIPE -> {
                wiped++;
                record(e.speciesId(), tick).lost++;
            }
            case DEATH -> {
                naturalDeaths++;
                record(e.speciesId(), tick).naturalDeaths++;
            }
            case MUTATION -> {
                mutations++;
                record(e.otherSpeciesId(), tick).offspring++;
            }
            case EXTINCTION -> record(e.speciesId(), tick).extinctTick = tick;
        }
    }

    @Override
    public void onRunLimitReached() {
        onEnd.accept(new End(EndKind.LIMIT, "Reached the tick limit (" + config.getMaxTicks() + ")."));
    }

    @Override
    public void onReset() {
        records.clear();
        latestTick = 0;
        kills = 0;
        culls = 0;
        wiped = 0;
        naturalDeaths = 0;
        mutations = 0;
        sawLife = false;
        reportedExtinction = false;
        reportedDominance = false;
        dominanceSince = -1;
    }

    /**
     * Whether anything has been recorded yet.
     *
     * @return true once a tick has been recorded
     */
    public boolean hasData() {
        return !records.isEmpty();
    }

    /**
     * The results so far, or null if nothing has run.
     *
     * @return the summary, or null
     */
    public RunSummary summarize() {
        if (records.isEmpty()) {
            return null;
        }
        List<Record> all = new ArrayList<>(records.values());
        List<Record> alive = all.stream().filter(r -> r.population > 0).toList();

        List<Record> ranked = new ArrayList<>(alive);
        ranked.sort(Comparator.comparingInt((Record r) -> r.population).reversed()
            .thenComparingLong(r -> r.firstTick).thenComparingInt(r -> r.id));
        List<Record> extinct = new ArrayList<>(all);
        extinct.removeAll(alive);
        extinct.sort(Comparator.comparingLong(this::endTick).reversed()
            .thenComparing(Comparator.comparingInt((Record r) -> r.peak).reversed()).thenComparingInt(r -> r.id));
        ranked.addAll(extinct);

        return new RunSummary(latestTick, all.size(), alive.size(), kills, culls, wiped, naturalDeaths, mutations,
            line(ranked.get(0)), ranked.stream().limit(TOP_N).map(this::line).toList(), awards(all));
    }

    private void checkDominance(SpeciesStats top, int total) {
        boolean dominated = config.isEndOnDominance() && top != null
            && total >= Math.min(DOMINANCE_MIN_POPULATION, config.getCarryingCapacity())
            && (double) top.count() / total >= DOMINANCE_SHARE;
        if (!dominated) {
            dominanceSince = -1;
            return;
        }
        if (dominanceSince < 0) {
            dominanceSince = latestTick;
        }
        if (!reportedDominance && latestTick - dominanceSince >= DOMINANCE_TICKS) {
            reportedDominance = true;
            onEnd.accept(new End(EndKind.DOMINANCE, "Species " + top.speciesId() + " has held at least "
                + Math.round(DOMINANCE_SHARE * 100) + "% of the population for " + DOMINANCE_TICKS + " ticks."));
        }
    }

    private Record record(int speciesId, long tick) {
        return records.computeIfAbsent(speciesId, id -> new Record(id, tick));
    }

    private long endTick(Record r) {
        if (r.population > 0) {
            return latestTick;
        }
        return r.extinctTick >= 0 ? r.extinctTick : r.lastTick;
    }

    private long lifespan(Record r) {
        return endTick(r) - r.firstTick;
    }

    /**
     * The best species at each stat. Trait awards only consider species that grew past a couple of
     * members, since a lone mutant can have an extreme trait without ever having done anything.
     */
    private List<RunSummary.Award> awards(List<Record> all) {
        List<Record> measured = all.stream().filter(r -> r.traits != null).toList();
        List<Record> established = measured.stream().filter(r -> r.peak >= ESTABLISHED_PEAK).toList();
        List<Record> traitPool = established.isEmpty() ? measured : established;

        List<RunSummary.Award> awards = new ArrayList<>();
        award(awards, "Strongest attack", traitPool, r -> r.traits.attack(), true, StatFormat::number);
        award(awards, "Toughest defense", traitPool, r -> r.traits.defense(), true, StatFormat::number);
        award(awards, "Most HP", traitPool, r -> r.traits.hp(), true, StatFormat::number);
        award(awards, "Fastest breeder", traitPool, r -> r.traits.reproductionRate(), true, StatFormat::percent);
        award(awards, "Hardiest (lowest death rate)", traitPool, r -> r.traits.deathRate(), false, StatFormat::percent);
        award(awards, "Most mutable", traitPool, r -> r.traits.mutationRate(), true, StatFormat::percent);
        award(awards, "Most Arena kills", all, r -> r.kills, true, RunStatistics::whole, 1);
        award(awards, "Most species spawned", all, r -> r.offspring, true, RunStatistics::whole, 1);
        award(awards, "Largest population", all, r -> r.peak, true, RunStatistics::whole, 1);
        award(awards, "Longest-lived", all, this::lifespan, true, v -> whole(v) + " ticks", 1);
        award(awards, "Deepest generation", traitPool, r -> r.traits.generation(), true, StatFormat::number);
        return awards;
    }

    private void award(List<RunSummary.Award> out, String category, List<Record> pool,
            ToDoubleFunction<Record> metric, boolean highest, DoubleFunction<String> format) {
        award(out, category, pool, metric, highest, format, Double.NEGATIVE_INFINITY);
    }

    private void award(List<RunSummary.Award> out, String category, List<Record> pool,
            ToDoubleFunction<Record> metric, boolean highest, DoubleFunction<String> format, double atLeast) {
        Comparator<Record> byMetric = Comparator.comparingDouble(metric);
        pool.stream().filter(r -> metric.applyAsDouble(r) >= atLeast)
            .max((highest ? byMetric : byMetric.reversed()).thenComparingInt(r -> -r.id))
            .ifPresent(r -> out.add(new RunSummary.Award(category, line(r), format.apply(metric.applyAsDouble(r)))));
    }


    private static String whole(double v) {
        return String.format(Locale.ROOT, "%.0f", v);
    }

    private RunSummary.SpeciesLine line(Record r) {
        boolean alive = r.population > 0;
        return new RunSummary.SpeciesLine(r.id, alive, r.population, r.peak, r.firstTick,
            endTick(r), r.kills, r.lost, r.naturalDeaths, r.offspring, r.traits);
    }

    private static final class Record {
        private final int id;
        private final long firstTick;
        private long extinctTick = -1;
        private long lastTick;
        private int population;
        private int peak;
        private int kills;
        private int lost;
        private int naturalDeaths;
        private int offspring;
        private SpeciesStats traits;

        Record(int id, long firstTick) {
            this.id = id;
            this.firstTick = firstTick;
            this.lastTick = firstTick;
        }
    }
}
