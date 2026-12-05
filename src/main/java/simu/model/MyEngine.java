package simu.model;

import simu.framework.Engine;
import simu.framework.Event;
import simu.framework.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Owns the seed population and an ordered list of {@link Station}s. Each
 * tick runs the whole population through the pipeline once, in order.
 *
 * See issues #16 and #17.
 */
public class MyEngine extends Engine {

    /** Receives per-species live counts at the end of every run slice. */
    public interface PopulationObserver {
        void onPopulation(double time, Map<Integer, Integer> liveCountsBySpecies);
    }

    private List<Replicator> population = new ArrayList<>();
    private final List<Station> stations = new ArrayList<>(); //Service points
    private final List<PopulationObserver> observers = new ArrayList<>();
    private boolean initialized = false;

    public MyEngine() {
        this(List.of(
            new MutationStation(),
            new SpawnStation(),
            new ArenaStation(new StrengthFormula()),
            new DeathStation()));
    }

    /** Runs the given stations in the given order each tick. */
    MyEngine(List<Station> stations) {
        this.stations.addAll(stations);
    }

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

    /** End-of-slice hook: pushes the current live counts to every observer. */
    @Override
    protected void results() {
        double time = Clock.getInstance().getClock();
        Map<Integer, Integer> counts = liveCountsBySpecies();
        for (PopulationObserver observer : observers) {
            observer.onPopulation(time, counts);
        }
    }

    /** Live replicators per species, ordered by species id. Extinct species are omitted. */
    public Map<Integer, Integer> liveCountsBySpecies() {
        Map<Integer, Integer> counts = new TreeMap<>();
        for (Replicator r : population) {
            counts.merge(r.getSpeciesId(), 1, Integer::sum);
        }
        return counts;
    }

    /** Time of the next scheduled event; used to advance exactly one event. */
    public double nextEventTime() {
        initialize(); // no-op after the first call; the event list is empty until then
        return eventList.getNextEventTime();
    }

    /** Current population; exposed for tests. */
    List<Replicator> getPopulation() {
        return population;
    }
}
