package simu.ui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.stream.Collectors;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import simu.model.LineageRegistry;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.util.Duration;

/** Small shared builders for labeled rows with a hover "?" explanation. */
final class UiHelpers {

    private UiHelpers() {
    }

    /** The species' color from the registry, or grey if the registry no longer knows it. */
    static Color speciesColor(int speciesId) {
        try {
            return Color.web(LineageRegistry.getInstance().getColor(speciesId));
        } catch (IllegalArgumentException e) {
            return Color.GRAY;
        }
    }

    /** "0 → 2 → 5": the species and every ancestor back to the seed species. */
    static String ancestryChain(int speciesId) {
        LineageRegistry registry = LineageRegistry.getInstance();
        Deque<Integer> chain = new ArrayDeque<>();
        int current = speciesId;
        chain.push(current);
        try {
            for (int parent = registry.getParentSpeciesId(current); parent >= 0;
                 parent = registry.getParentSpeciesId(current)) {
                chain.push(parent);
                current = parent;
            }
        } catch (IllegalArgumentException e) {
            // The registry was reset after this species was shown; use the part we have.
        }
        return chain.stream().map(String::valueOf).collect(Collectors.joining(" \u2192 "));
    }

    /** A JavaFX {@code -fx-} compatible "#RRGGBB" string for the color. */
    static String webColor(Color c) {
        return String.format("#%02X%02X%02X", Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255),
            Math.round(c.getBlue() * 255));
    }

    /** A small circular "?" that shows {@code help} on hover. */
    static Label helpIcon(String help) {
        Label icon = new Label("?");
        icon.getStyleClass().add("help-icon");
        Tooltip tip = new Tooltip(help);
        tip.setShowDelay(Duration.millis(150));
        tip.setWrapText(true);
        tip.setMaxWidth(260);
        Tooltip.install(icon, tip);
        return icon;
    }

    /** "Label [?]   control" row, spaced to fill the row's width. */
    static HBox fieldRow(String label, String help, Node control) {
        Label name = new Label(label);
        name.getStyleClass().add("field-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(6, name, helpIcon(help), spacer, control);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
