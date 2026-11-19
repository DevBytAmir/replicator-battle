package simu.data;

/**
 * One persisted population data point: simulated time, species, and live
 * count.
 *
 * See issue #27.
 */
public final class PopulationSample {

    private final double time;
    private final int speciesId;
    private final int liveCount;

    public PopulationSample(double time, int speciesId, int liveCount) {
        this.time = time;
        this.speciesId = speciesId;
        this.liveCount = liveCount;
    }

    public double getTime() {
        return time;
    }

    public int getSpeciesId() {
        return speciesId;
    }

    public int getLiveCount() {
        return liveCount;
    }
}
