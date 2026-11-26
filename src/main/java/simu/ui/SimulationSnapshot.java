package simu.ui;

/**
 * One point-in-time sample pushed from the background simulation thread
 * to the JavaFX thread. Immutable: a value object, no setters.
 *
 * Display colour is not carried here: views look it up from
 * {@code simu.model.LineageRegistry} by {@code speciesId}.
 *
 * See issue #20.
 */
public final class SimulationSnapshot {

    private final double simulatedTime;
    private final int speciesId;
    private final int liveCount;

    public SimulationSnapshot(double simulatedTime, int speciesId, int liveCount) {
        if (liveCount < 0) {
            throw new IllegalArgumentException("liveCount must be >= 0, was " + liveCount);
        }
        this.simulatedTime = simulatedTime;
        this.speciesId = speciesId;
        this.liveCount = liveCount;
    }

    public double getSimulatedTime() {
        return simulatedTime;
    }

    public int getSpeciesId() {
        return speciesId;
    }

    public int getLiveCount() {
        return liveCount;
    }
}
