package simu.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Singleton tracking species-level ancestry and display colors
 * (speciesId -> parentSpeciesId). Individual-level ancestry (which exact
 * replicator a given one was cloned from, used by Arena to avoid a
 * replicator fighting its own parent) is a separate concern, tracked
 * directly on {@link Replicator} via {@code parentId}.
 *
 * Colors are stored as "#RRGGBB" strings so this class stays free of
 * JavaFX; the UI converts them with {@code Color.web}.
 *
 * Methods are synchronized because the worker thread registers new
 * species while the UI thread reads them.
 *
 * See issue #9.
 */
public final class LineageRegistry {

    private static LineageRegistry instance;
    private static final int NO_PARENT = -1;
    private static final String[] SPECIES_COLORS = {
        "#1E90FF", // dodger blue
        "#FFA500", // orange
        "#3CB371", // medium sea green
        "#9370DB", // medium purple
        "#DC143C", // crimson
        "#FFD700", // gold
        "#008080"  // teal
    };

    // Maps species ID to its parent species ID.
    private final Map<Integer, Integer> lineage = new HashMap<>();
    // Maps species ID to its assigned display color.
    private final Map<Integer, String> colors = new HashMap<>();
    private int nextSpeciesId = 1;

    private LineageRegistry() {
        lineage.put(0, NO_PARENT);
        colors.put(0, getSpeciesColor(0));
    }

    public static synchronized LineageRegistry getInstance() {
        if (instance == null) {
            instance = new LineageRegistry();
        }
        return instance;
    }

    public synchronized int registerMutation(int parentSpeciesId) {
        if (!lineage.containsKey(parentSpeciesId)) {
            throw new IllegalArgumentException("Unknown parent species: " + parentSpeciesId);
        }
        int newSpeciesId = nextSpeciesId++;
        lineage.put(newSpeciesId, parentSpeciesId);
        colors.put(newSpeciesId, getSpeciesColor(newSpeciesId));
        return newSpeciesId;
    }

    public synchronized int getParentSpeciesId(int speciesId) {
        Integer parentId = lineage.get(speciesId);
        if (parentId == null) {
            throw new IllegalArgumentException("Unknown species: " + speciesId);
        }
        return parentId;
    }

    /** An unmodifiable copy of the lineage at the time of the call. */
    public synchronized Map<Integer, Integer> getLineageMap() {
        return Collections.unmodifiableMap(new HashMap<>(lineage));
    }

    /** Display color for a species, as "#RRGGBB". */
    public synchronized String getColor(int speciesId) {
        String color = colors.get(speciesId);
        if (color == null) {
            throw new IllegalArgumentException("Unknown species: " + speciesId);
        }
        return color;
    }

    private static String getSpeciesColor(int speciesId) {
        return SPECIES_COLORS[Math.floorMod(speciesId, SPECIES_COLORS.length)];
    }
}
