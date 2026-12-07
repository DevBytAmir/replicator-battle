package simu.ui;

/**
 * One point-in-time sample pushed from the background simulation thread
 * to the JavaFX thread. Immutable: a value object, no setters.
 *
 * Display colour is not carried here: views look it up from
 * {@code simu.model.LineageRegistry} by {@code speciesId}.
 */
public final class SimulationSnapshot {

    private final double simulatedTime;
    private final int speciesId;
    private final int liveCount;

    /**
     * Creates a snapshot.
     *
     * @param simulatedTime the simulated time
     * @param speciesId the species counted
     * @param liveCount how many of its replicators are alive
     */
    public SimulationSnapshot(double simulatedTime, int speciesId, int liveCount) {
        if (liveCount < 0) {
            throw new IllegalArgumentException("liveCount must be >= 0, was " + liveCount);
        }
        this.simulatedTime = simulatedTime;
        this.speciesId = speciesId;
        this.liveCount = liveCount;
    }

    /**
     * Returns the simulated time of the snapshot.
     *
     * @return the time
     */
    public double getSimulatedTime() {
        return simulatedTime;
    }

    /**
     * Returns the species the count is for.
     *
     * @return the species id
     */
    public int getSpeciesId() {
        return speciesId;
    }

    /**
     * Returns how many replicators of the species are alive.
     *
     * @return the live count
     */
    public int getLiveCount() {
        return liveCount;
    }
}
