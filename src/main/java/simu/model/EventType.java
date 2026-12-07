package simu.model;

import simu.framework.IEventType;

/**
 * A single recurring tick drives the whole simulation; each tick runs the
 * population through the station pipeline once.
 */
public enum EventType implements IEventType {
    /** The recurring tick that advances the simulation by one step. */
    TICK
}
