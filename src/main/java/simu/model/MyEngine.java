package simu.model;

import simu.framework.Engine;
import simu.framework.Event;
import simu.framework.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * Owns the seed population and an ordered list of {@link Station}s. Each
 * tick runs the whole population through the pipeline once, in order.
 */
public class MyEngine extends Engine {

    /** Receives per-species live counts at the end of every run slice. */
    public interface PopulationObserver {
        /**
         * Called with the live count of every species.
         *
         * @param time the simulated time
         * @param liveCountsBySpecies living replicators per species id
         */
        void onPopulation(double time, Map<Integer, Integer> liveCountsBySpecies);
    }

    private List<Replicator> population = new ArrayList<>();
    private final List<Station> stations = new ArrayList<>(); //Service points
    private final List<PopulationObserver> observers = new ArrayList<>();
    private final List<EventSink> eventSinks = new ArrayList<>();
    private boolean initialized = false;
    private boolean suppressResults = false;

    /**
     * Creates an engine with the five stations in their fixed order.
     */
    public MyEngine() {
        this(List.of(
            new MutationStation(),
            new SpawnStation(),
            new ArenaStation(new StrengthFormula()),
            new CullStation(new StrengthFormula()),
            new DeathStation()));
    }

    /** Runs the given stations in the given order each tick. */
    MyEngine(List<Station> stations) {
        this.stations.addAll(stations);
        EventSink fanOut = event -> {
            for (EventSink sink : eventSinks) {
                sink.onEvent(event);
            }
        };
        for (Station station : stations) {
            station.setEventSink(fanOut);
        }
    }

    /**
     * Registers a receiver for the events the stations report.
     *
     * @param sink where to report events
     */
    public void addEventSink(EventSink sink) {
        eventSinks.add(sink);
    }

    /**
     * Registers an observer of the per-species live counts.
     *
     * @param observer the observer
     */
    public void addObserver(PopulationObserver observer) {
        observers.add(observer);
    }

    /**
     * Engine.run() calls initialize() at the start of every slice, so the
     * seed population and first TICK are only created once.
     */
    @Override
    protected void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        SimulationConfig config = SimulationConfig.getInstance();
        population.add(new Replicator(0, -1, -1, 0,
            config.getSeedReproductionRate(), config.getSeedMutationRate(), config.getSeedDeathRate(),
            config.getSeedAttack(), config.getSeedDefense(), config.getSeedHp()));
        // First tick one interval in: Engine.run() can't process events at the current time.
        eventList.add(new Event(EventType.TICK,
            Clock.getInstance().getClock() + SimulationConfig.getInstance().getTickInterval()));
    }

    @Override
    protected void runEvent(Event t) { // B phase: takes every event from the event list
        if (t.getType() == EventType.TICK) {
            SimulationConfig config = SimulationConfig.getInstance();

            for (Station station : stations) {
                population = station.process(population, config);
            }

            double next = Clock.getInstance().getClock() + config.getTickInterval();
            eventList.add(new Event(EventType.TICK, next));
        }
    }

    @Override
    protected void tryCEvents() { // nothing time-independent to check: stations handle the whole population per tick
    }

    /** End-of-run hook: pushes the current live counts to every observer. */
    @Override
    protected void results() {
        if (suppressResults) {
            return;
        }
        double time = Clock.getInstance().getClock();
        Map<Integer, Integer> counts = liveCountsBySpecies();
        for (PopulationObserver observer : observers) {
            observer.onPopulation(time, counts);
        }
    }

    /**
     * Processes every event scheduled at or before {@code target} and none after it, then reports
     * to the observers once. Unlike {@code run()}, which always finishes the event that crosses
     * its end time, this never overshoots, so the tick rate follows the target exactly.
     *
     * @param target the simulated time to run up to
     * @return whether any event ran
     */
    public boolean runUntil(double target) {
        boolean ran = false;
        suppressResults = true;
        try {
            while (nextEventTime() <= target) {
                setSimulationTime(nextEventTime());
                run();
                ran = true;
            }
        } finally {
            suppressResults = false;
        }
        if (ran) {
            results();
        }
        return ran;
    }

    /**
     * Live replicators per species, ordered by species id. Extinct species are omitted.
     *
     * @return species id to living count
     */
    public Map<Integer, Integer> liveCountsBySpecies() {
        Map<Integer, Integer> counts = new TreeMap<>();
        for (Replicator r : population) {
            counts.merge(r.getSpeciesId(), 1, Integer::sum);
        }
        return counts;
    }

    /**
     * Per-species live count and trait averages. Call from the thread that drives the engine.
     *
     * @return species id to its averages
     */
    public Map<Integer, SpeciesStats> speciesStats() {
        Map<Integer, Totals> totals = new HashMap<>();
        for (Replicator r : population) {
            totals.computeIfAbsent(r.getSpeciesId(), id -> new Totals()).add(r);
        }
        Map<Integer, SpeciesStats> stats = new TreeMap<>();
        totals.forEach((id, t) -> stats.put(id, t.average(id)));
        return stats;
    }

    private static final class Totals {
        private int count;
        private double reproduction;
        private double mutation;
        private double death;
        private double attack;
        private double defense;
        private double hp;
        private double generation;

        void add(Replicator r) {
            count++;
            reproduction += r.getReproductionRate();
            mutation += r.getMutationRate();
            death += r.getDeathRate();
            attack += r.getAttack();
            defense += r.getDefense();
            hp += r.getHp();
            generation += r.getGeneration();
        }

        SpeciesStats average(int speciesId) {
            return new SpeciesStats(speciesId, count, reproduction / count, mutation / count, death / count,
                attack / count, defense / count, hp / count, generation / count);
        }
    }

    /**
     * Every living replicator, one entry each. Call from the thread that drives the engine.
     *
     * @return the living replicators
     */
    public List<ReplicatorInfo> replicators() {
        return replicators(Integer.MAX_VALUE);
    }

    /**
     * At most about {@code max} living replicators: all of them if they fit, otherwise every stride-th id, so the
     * same individuals are chosen from one call to the next. Only the chosen ones are copied, so this stays cheap
     * however large the population grows.
     *
     * @param max the most replicators to return
     * @return the living replicators
     */
    public List<ReplicatorInfo> replicators(int max) {
        int stride = max >= population.size() ? 1 : (int) ((population.size() + (long) max - 1) / max);
        List<ReplicatorInfo> infos = new ArrayList<>(Math.min(population.size(), max));
        for (Replicator r : population) {
            if (r.getId() % stride != 0) {
                continue;
            }
            infos.add(new ReplicatorInfo(r.getId(), r.getSpeciesId(), r.getParentId(), r.getAttack(), r.getDefense(),
                r.getHp(), r.getGeneration()));
        }
        return infos;
    }

    /**
     * Removes about {@code fraction} of the living replicators at random, but never the last one, and reports each
     * as a WIPE event. Call from the thread that drives the engine.
     *
     * @param fraction the share of the living replicators to remove, from 0 to 1
     * @param random the source of randomness
     * @return how many were removed
     */
    public int wipe(double fraction, Random random) {
        int target = (int) Math.round(Math.max(0, Math.min(1, fraction)) * population.size());
        int removable = Math.min(target, population.size() - 1);
        if (removable <= 0) {
            return 0;
        }
        List<Replicator> shuffled = new ArrayList<>(population);
        Collections.shuffle(shuffled, random);
        Set<Replicator> victims = new HashSet<>(shuffled.subList(0, removable));
        double time = Clock.getInstance().getClock();
        for (Replicator victim : victims) {
            SimulationEvent event = new SimulationEvent(time, SimulationEvent.Type.WIPE, victim.getSpeciesId(), -1,
                victim.getId(), -1);
            eventSinks.forEach(sink -> sink.onEvent(event));
        }
        population.removeIf(victims::contains);
        return removable;
    }

    /**
     * How many replicators are alive.
     *
     * @return the living count
     */
    public int livePopulation() {
        return population.size();
    }

    /**
     * Everything needed to resume this run later, or null if it hasn't started yet.
     *
     * @return the state
     */
    public EngineState captureState() {
        if (!initialized) {
            return null;
        }
        LineageRegistry registry = LineageRegistry.getInstance();
        List<EngineState.ReplicatorState> saved = new ArrayList<>();
        for (Replicator r : population) {
            saved.add(r.toState());
        }
        return new EngineState(Clock.getInstance().getClock(), Replicator.peekNextId(),
            registry.getNextSpeciesId(), registry.getLineageMap(), registry.getColorMap(), saved);
    }

    /**
     * Replaces this (fresh) engine's state with a saved one and schedules the next tick after it.
     *
     * @param state the state to restore
     */
    public void restoreState(EngineState state) {
        LineageRegistry.getInstance().restore(state.lineage(), state.colors(), state.nextSpeciesId());
        Replicator.setNextId(state.nextReplicatorId());
        population = new ArrayList<>();
        for (EngineState.ReplicatorState r : state.replicators()) {
            population.add(Replicator.restore(r));
        }
        initialized = true;
        Clock.getInstance().setClock(state.clock());
        eventList.add(new Event(EventType.TICK,
            state.clock() + SimulationConfig.getInstance().getTickInterval()));
    }

    /**
     * Time of the next scheduled event; used to advance exactly one event.
     *
     * @return the simulated time of the next event
     */
    public double nextEventTime() {
        initialize(); // no-op after the first call; the event list is empty until then
        return eventList.getNextEventTime();
    }

    /** Current population; exposed for tests. */
    List<Replicator> getPopulation() {
        return population;
    }
}
