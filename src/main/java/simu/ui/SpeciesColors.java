package simu.ui;

import javafx.scene.paint.Color;

/** Single source of truth for per-species colors, shared by every view. */
final class SpeciesColors {

    private static final Color[] COLORS = {
        Color.DODGERBLUE,
        Color.ORANGE,
        Color.MEDIUMSEAGREEN,
        Color.MEDIUMPURPLE,
        Color.CRIMSON,
        Color.GOLD,
        Color.TEAL,
        Color.PINK,
        Color.BROWN
    };

    private SpeciesColors() {
    }

    static Color forSpecies(int speciesId) {
        return COLORS[Math.floorMod(speciesId, COLORS.length)];
    }
}
