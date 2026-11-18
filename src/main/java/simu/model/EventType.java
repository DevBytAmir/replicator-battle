package simu.model;

import simu.framework.IEventType;

/**
 * A single recurring tick drives the whole simulation; each tick runs the
 * population through the station pipeline once.
 *
 * See issue #17.
 */
public enum EventType implements IEventType {
    TICK
}
