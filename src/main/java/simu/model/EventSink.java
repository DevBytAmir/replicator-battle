package simu.model;

/** Receives {@link SimulationEvent}s from stations and the engine, on the simulation thread. */
public interface EventSink {
    /**
     * Receives one event.
     *
     * @param event the event
     */
    void onEvent(SimulationEvent event);
}
