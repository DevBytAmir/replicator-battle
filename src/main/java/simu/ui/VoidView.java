
package simu.ui;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * Visual representation of species populations.
 *
 * The largest population is highlighted at the top.
 * All species are displayed vertically below it.
 */
public class VoidView extends Pane implements SimulationListener {

    private static final Color[] SPECIES_COLORS = {
        Color.DODGERBLUE,
        Color.ORANGE,
        Color.MEDIUMSEAGREEN,
        Color.MEDIUMPURPLE,
        Color.CRIMSON,
        Color.GOLD,
        Color.TEAL
    };

    private final Map<Integer, Integer> populations = new HashMap<>();

    private final VBox content = new VBox(8);
    private final Pane dominantPane = new Pane();
    private final VBox speciesList = new VBox(12);
    private final ScrollPane scrollPane = new ScrollPane(speciesList);

    private Circle dominantCircle;
    private Label dominantLabel;

    public VoidView() {
        setMinSize(100, 100);
        setPrefSize(220, 400);

        content.setAlignment(Pos.TOP_CENTER);

        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
        );
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        content.getChildren().addAll(
            dominantPane,
            scrollPane
        );

        getChildren().add(content);

        // Placeholder populations
        // populations.put(1, 100);
        // populations.put(2, 60);
        // populations.put(3, 30);
        // populations.put(4, 15);

        redraw();
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
        populations.put(
            snapshot.getSpeciesId(),
            snapshot.getLiveCount()
        );

        redraw();
    }

    private void redraw() {
        dominantPane.getChildren().clear();
        speciesList.getChildren().clear();

        Map<Integer, Integer> sorted =
            new TreeMap<>(populations);

        int dominantId = -1;
        int largestPopulation = 0;

        for (Map.Entry<Integer, Integer> entry : sorted.entrySet()) {
            if (entry.getValue() > largestPopulation) {
                largestPopulation = entry.getValue();
                dominantId = entry.getKey();
            }
        }

        // Dominant species at the top
        if (dominantId != -1) {
            dominantCircle = new Circle(
                35,
                getSpeciesColor(dominantId)
            );

            dominantCircle.setStroke(Color.WHITE);
            dominantCircle.setStrokeWidth(2);

            Tooltip.install(
                dominantCircle,
                new Tooltip(
                    "Species " + dominantId +
                        "\nPopulation: " + largestPopulation
                )
            );

            dominantLabel = new Label(
                "Dominant: Species " + dominantId
            );

            dominantPane.getChildren().addAll(
                dominantCircle,
                dominantLabel
            );
        } else {
            dominantCircle = null;
            dominantLabel = null;
        }

        // Species list underneath
        for (Map.Entry<Integer, Integer> entry : sorted.entrySet()) {

            int speciesId = entry.getKey();
            int population = entry.getValue();

            if (population <= 0) {
                continue;
            }

            double radius = largestPopulation > 0
                ? 30.0 * Math.sqrt(
                (double) population / largestPopulation
            )
                : 0;

            Circle circle = new Circle(
                radius,
                getSpeciesColor(speciesId)
            );

            circle.setStroke(Color.WHITE);
            circle.setStrokeWidth(1.5);

            Tooltip.install(
                circle,
                new Tooltip(
                    "Species " + speciesId +
                        "\nPopulation: " + population
                )
            );

            Label label = new Label(
                "Species " + speciesId + ": " + population
            );

            VBox row = new VBox(4, circle, label);
            row.setAlignment(Pos.CENTER);

            speciesList.getChildren().add(row);
        }

        requestLayout();
    }

    private Color getSpeciesColor(int speciesId) {
        return SPECIES_COLORS[
            Math.floorMod(speciesId, SPECIES_COLORS.length)
            ];
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth();
        double height = getHeight();

        double dominantHeight = height * 0.35;

        content.resizeRelocate(0, 0, width, height);

        dominantPane.setMinSize(width, dominantHeight);
        dominantPane.resizeRelocate(
            0, 0, width, dominantHeight
        );

        scrollPane.setMinSize(width, height - dominantHeight);
        scrollPane.resizeRelocate(
            0,
            dominantHeight,
            width,
            height - dominantHeight
        );

        if (dominantCircle != null) {
            dominantCircle.setCenterX(width / 2);
            dominantCircle.setCenterY(dominantHeight / 2);

            dominantCircle.setRadius(
                Math.min(35, dominantHeight * 0.35)
            );
        }

        if (dominantLabel != null) {
            dominantLabel.setLayoutX(5);
            dominantLabel.setLayoutY(5);
        }
    }
}
