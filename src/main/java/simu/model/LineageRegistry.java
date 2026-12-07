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
 * A child's color is derived from its parent's (a small, deterministic
 * hue drift per mutation) rather than picked independently, so a family
 * of species reads as visually related in the UI while staying
 * individually distinguishable. Colors are stored as "#RRGGBB" strings
 * so this class stays free of JavaFX; the UI converts them with
 * {@code Color.web}.
 *
 * Methods are synchronized because the worker thread registers new
 * species while the UI thread reads them.
 */
public final class LineageRegistry {

    private static LineageRegistry instance;
    private static final int NO_PARENT = -1;
    private static final float ROOT_SATURATION = 0.65f;
    private static final float ROOT_BRIGHTNESS = 0.85f;
    private static final float HUE_DRIFT_DEGREES = 37f;

    // Maps species ID to its parent species ID.
    private final Map<Integer, Integer> lineage = new HashMap<>();
    // Maps species ID to its assigned display color.
    private final Map<Integer, String> colors = new HashMap<>();
    private int nextSpeciesId = 1;

    private LineageRegistry() {
        reset();
    }

    /**
     * Returns the single registry.
     *
     * @return the registry
     */
    public static synchronized LineageRegistry getInstance() {
        if (instance == null) {
            instance = new LineageRegistry();
        }
        return instance;
    }

    /**
     * Registers a new species that mutated from {@code parentSpeciesId}, and gives it a color.
     *
     * @param parentSpeciesId the species the new one mutates from
     * @return the new species' id
     */
    public synchronized int registerMutation(int parentSpeciesId) {
        if (!lineage.containsKey(parentSpeciesId)) {
            throw new IllegalArgumentException("Unknown parent species: " + parentSpeciesId);
        }
        int newSpeciesId = nextSpeciesId++;
        lineage.put(newSpeciesId, parentSpeciesId);
        colors.put(newSpeciesId, deriveChildColor(colors.get(parentSpeciesId), newSpeciesId));
        return newSpeciesId;
    }

    /**
     * Shifts the parent's hue by a fixed step, scaled by this new ID so siblings (children of
     * the same parent) still land on visibly different hues instead of all drifting identically.
     */
    private static String deriveChildColor(String parentHex, int newSpeciesId) {
        float[] hsb = hexToHsb(parentHex);
        float hue = (hsb[0] + HUE_DRIFT_DEGREES * newSpeciesId) % 360f;
        return hsbToHex(hue, hsb[1], hsb[2]);
    }

    private static float[] hexToHsb(String hex) {
        int r = Integer.parseInt(hex.substring(1, 3), 16);
        int g = Integer.parseInt(hex.substring(3, 5), 16);
        int b = Integer.parseInt(hex.substring(5, 7), 16);

        float rf = r / 255f;
        float gf = g / 255f;
        float bf = b / 255f;

        float max = Math.max(rf, Math.max(gf, bf));
        float min = Math.min(rf, Math.min(gf, bf));
        float delta = max - min;

        float hue;
        if (delta == 0) {
            hue = 0;
        } else if (max == rf) {
            hue = 60f * (((gf - bf) / delta) % 6f);
        } else if (max == gf) {
            hue = 60f * (((bf - rf) / delta) + 2f);
        } else {
            hue = 60f * (((rf - gf) / delta) + 4f);
        }
        if (hue < 0) {
            hue += 360f;
        }

        float saturation = max == 0 ? 0 : delta / max;
        float brightness = max;

        return new float[] {hue, saturation, brightness};
    }

    private static String hsbToHex(float hue, float saturation, float brightness) {
        float c = brightness * saturation;
        float x = c * (1 - Math.abs((hue / 60f) % 2f - 1));
        float m = brightness - c;

        float rf;
        float gf;
        float bf;
        if (hue < 60) {
            rf = c; gf = x; bf = 0;
        } else if (hue < 120) {
            rf = x; gf = c; bf = 0;
        } else if (hue < 180) {
            rf = 0; gf = c; bf = x;
        } else if (hue < 240) {
            rf = 0; gf = x; bf = c;
        } else if (hue < 300) {
            rf = x; gf = 0; bf = c;
        } else {
            rf = c; gf = 0; bf = x;
        }

        int r = Math.round((rf + m) * 255f);
        int g = Math.round((gf + m) * 255f);
        int b = Math.round((bf + m) * 255f);

        return String.format("#%02X%02X%02X", r, g, b);
    }

    /** Forgets every species except the seed species 0. */
    public synchronized void reset() {
        lineage.clear();
        colors.clear();
        nextSpeciesId = 1;
        lineage.put(0, NO_PARENT);
        colors.put(0, hsbToHex(210f, ROOT_SATURATION, ROOT_BRIGHTNESS));
    }

    /**
     * Replaces the whole registry with a saved one.
     *
     * @param savedLineage species id to parent species id
     * @param savedColors species id to "#RRGGBB"
     * @param savedNextSpeciesId the id the next new species gets
     */
    public synchronized void restore(Map<Integer, Integer> savedLineage, Map<Integer, String> savedColors,
            int savedNextSpeciesId) {
        lineage.clear();
        lineage.putAll(savedLineage);
        colors.clear();
        colors.putAll(savedColors);
        nextSpeciesId = savedNextSpeciesId;
    }

    /**
     * Returns an unmodifiable copy of every species' color.
     *
     * @return species id to "#RRGGBB"
     */
    public synchronized Map<Integer, String> getColorMap() {
        return Collections.unmodifiableMap(new HashMap<>(colors));
    }

    /**
     * Returns the id the next new species will get.
     *
     * @return the next id
     */
    public synchronized int getNextSpeciesId() {
        return nextSpeciesId;
    }

    /**
     * Returns the species a species mutated from.
     *
     * @param speciesId the species
     * @return the parent species id, or -1 for the seed species
     */
    public synchronized int getParentSpeciesId(int speciesId) {
        Integer parentId = lineage.get(speciesId);
        if (parentId == null) {
            throw new IllegalArgumentException("Unknown species: " + speciesId);
        }
        return parentId;
    }

    /**
     * An unmodifiable copy of the lineage at the time of the call.
     *
     * @return species id to parent species id
     */
    public synchronized Map<Integer, Integer> getLineageMap() {
        return Collections.unmodifiableMap(new HashMap<>(lineage));
    }

    /**
     * Display color for a species, as "#RRGGBB".
     *
     * @param speciesId the species
     * @return the color
     */
    public synchronized String getColor(int speciesId) {
        String color = colors.get(speciesId);
        if (color == null) {
            throw new IllegalArgumentException("Unknown species: " + speciesId);
        }
        return color;
    }
}
