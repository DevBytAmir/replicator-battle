package simu.model;

import simu.framework.Engine;
import simu.framework.Event;
import simu.framework.Clock;
import java.util.ArrayList;
import java.util.List;

/**
 * Owns the seed population and an ordered list of {@link Station}s. Each
 * tick runs the whole population through the pipeline once, in order.
 *
 * See issues #16 and #17.
 */
public class MyEngine extends Engine {
    private List<Replicator> population = new ArrayList<>();
    private final List<Station> stations = new ArrayList<>(); //Service points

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

    @Override
    protected void initialize() {

        population.add(new Replicator(0, -1, -1, 0, 1, 0.5, 0.1, 1, 1, 1));
        eventList.add(new Event(EventType.TICK, Clock.getInstance().getClock()));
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
    protected void tryCEvents() { //things that depend on state not time
        // empty for now
    }

    @Override
    protected void results() {
        System.out.println("t=" + Clock.getInstance().getClock()
            + " population=" + population.size());
    }

    /** Current population; exposed for tests. */
    List<Replicator> getPopulation() {
        return population;
    }
}
