package simu.model;

/** Receives {@link SimulationEvent}s from stations and the engine, on the simulation thread. */
public interface EventSink {
    void onEvent(SimulationEvent event);
}
