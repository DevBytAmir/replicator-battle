package simu.data;

/**
 * One persisted population data point: simulated time, species, and live
 * count.
 */
public final class PopulationSample {

    private final double time;
    private final int speciesId;
    private final int liveCount;

    /**
     * Creates a sample.
     *
     * @param time the simulated time of the sample
     * @param speciesId the species counted
     * @param liveCount how many of its replicators were alive
     */
    public PopulationSample(double time, int speciesId, int liveCount) {
        this.time = time;
        this.speciesId = speciesId;
        this.liveCount = liveCount;
    }

    /**
     * Returns the simulated time of the sample.
     *
     * @return the time
     */
    public double getTime() {
        return time;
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
     * Returns how many replicators of the species were alive.
     *
     * @return the live count
     */
    public int getLiveCount() {
        return liveCount;
    }
}
