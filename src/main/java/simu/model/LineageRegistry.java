package simu.model;

import java.util.Map;
import java.util.Collections;
import java.util.HashMap;

import javafx.scene.paint.Color;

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
    private static final int NO_PARENT = -1;
    private static final Color[] SPECIES_COLORS = {
        Color.DODGERBLUE,
        Color.ORANGE,
        Color.MEDIUMSEAGREEN,
        Color.MEDIUMPURPLE,
        Color.CRIMSON,
        Color.GOLD,
        Color.TEAL
    };

    private static final LineageRegistry INSTANCE = new LineageRegistry();
    // Maps species ID to its parent species ID.
    private final Map<Integer, Integer> lineage = new HashMap<>();
    // Maps species ID to its assigned display color.
    private final Map<Integer, Color> colors = new HashMap<>();
    private int nextSpeciesId = 1;

    private LineageRegistry() {
        lineage.put(0, NO_PARENT);
        colors.put(0, getSpeciesColor(0));
    }

    public static LineageRegistry getInstance() {
        if (instance == null) {
            instance = new LineageRegistry();
        }
        return instance;
    }

    public int registerMutation(int parentSpeciesId) {
        if (!lineage.containsKey(parentSpeciesId)) {
            throw new IllegalArgumentException("Unknown parent species: " + parentSpeciesId);
        }
        int newSpeciesId = nextSpeciesId++;
        lineage.put(newSpeciesId, parentSpeciesId);
        colors.put(
            newSpeciesId,
            getSpeciesColor(newSpeciesId)
        );
        return newSpeciesId;
    }

    public int getParentSpeciesId(int speciesId) {
        Integer parentId = lineage.get(speciesId);
        if (parentId == null) {
            throw new IllegalArgumentException(
                "Unknown species: " + speciesId
            );
        }
        return parentId;
    }

    public Map<Integer, Integer> getLineageMap() {
        return Collections.unmodifiableMap(lineage);
    }

    public synchronized Color getColor(int speciesId) {
        Color color = colors.get(speciesId);
        if (color == null) {
            throw new IllegalArgumentException("Unknown species: " + speciesId);
        }
        return color;
    }

    private static Color getSpeciesColor(int speciesId) {
        return SPECIES_COLORS[Math.floorMod(speciesId, SPECIES_COLORS.length)];
    }
}
