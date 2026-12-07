package simu.model;

import java.util.List;

/**
 * One stage of the per-tick pipeline. Operates on the whole population at
 * once, not a per-individual queue. {@code MyEngine} holds an ordered list
 * of these and runs the population through each one, every tick, reordering
 * or adding a station is a list edit, nothing else.
 *
 * See issue #6.
 */
public interface Station {
    List<Replicator> process(List<Replicator> population, SimulationConfig config);

    /** Stations that report what happens to replicators override this to send events to {@code sink}. */
    default void setEventSink(EventSink sink) {
    }
}
