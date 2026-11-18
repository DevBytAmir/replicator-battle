package simu.model;

import java.util.Map;

/**
 * Singleton tracking species-level ancestry and display colors
 * (speciesId -> parentSpeciesId). Individual-level ancestry (which exact
 * replicator a given one was cloned from, used by Arena to avoid a
 * replicator fighting its own parent) is a separate concern, tracked
 * directly on {@link Replicator} via {@code parentId}.
 *
 * See issue #9.
 */
public final class LineageRegistry {

    private static LineageRegistry instance;

    private LineageRegistry() {
        throw new UnsupportedOperationException("Not implemented");
    }

    public static LineageRegistry getInstance() {
        if (instance == null) {
            instance = new LineageRegistry();
        }
        return instance;
    }

    public int registerMutation(int parentSpeciesId) {
        throw new UnsupportedOperationException("Not implemented");
    }

    public int getParentSpeciesId(int speciesId) {
        throw new UnsupportedOperationException("Not implemented");
    }

    public Map<Integer, Integer> getLineageMap() {
        throw new UnsupportedOperationException("Not implemented");
    }
}
