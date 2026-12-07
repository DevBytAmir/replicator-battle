package simu.ui;

import simu.model.SimulationConfig;

/** Converts the simulated time carried by snapshots and events into tick numbers, the unit the UI shows. */
final class Ticks {

    private Ticks() {
    }

    static long of(double simulatedTime) {
        return Math.round(simulatedTime / SimulationConfig.getInstance().getTickInterval());
    }
}
