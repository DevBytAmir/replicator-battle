
package simu.ui;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import javafx.animation.AnimationTimer;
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
 *
 * UI elements are reused instead of recreated for every snapshot.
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

    // Latest population updates received from simulation
    private final Map<Integer, Integer> pendingPopulations =
        new ConcurrentHashMap<>();

    // Populations currently displayed (JavaFX thread only)
    private final Map<Integer, Integer> populations =
        new HashMap<>();

    // Existing UI elements for each species
    private final Map<Integer, SpeciesView> speciesViews =
        new HashMap<>();

    private final AtomicBoolean populationsDirty =
        new AtomicBoolean(false);

    private final Pane dominantPane = new Pane();

    private final VBox speciesList = new VBox(12);

    private final ScrollPane scrollPane =
        new ScrollPane(speciesList);

    private Circle dominantCircle;
    private Label dominantLabel;
    private Tooltip dominantTooltip;

    private final AnimationTimer updateTimer;

    public VoidView() {

        setMinSize(100, 100);
        setPrefSize(220, 400);

        speciesList.setAlignment(Pos.TOP_CENTER);

        scrollPane.setFitToWidth(true);

        scrollPane.setHbarPolicy(
            ScrollPane.ScrollBarPolicy.NEVER
        );

        scrollPane.setStyle(
            "-fx-background: transparent;" +
                "-fx-background-color: transparent;"
        );

        getChildren().addAll(
            dominantPane,
            scrollPane
        );

        // Create dominant species elements only once
        createDominantElements();

        // Process incoming updates at most once per animation frame
        updateTimer = new AnimationTimer() {

            @Override
            public void handle(long now) {

                if (populationsDirty.getAndSet(false)) {

                    populations.clear();

                    populations.putAll(pendingPopulations);

                    updateDisplay();
                }
            }
        };

        updateTimer.start();
    }

    /**
     * Stores the latest snapshot.
     *
     * Can safely be called from the simulation thread.
     */
    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {

        pendingPopulations.put(
            snapshot.getSpeciesId(),
            Math.max(0, snapshot.getLiveCount())
        );

        populationsDirty.set(true);
    }

    /**
     * Creates the dominant species UI elements once.
     */
    private void createDominantElements() {

        dominantCircle = new Circle(
            35,
            Color.GRAY
        );

        dominantCircle.setStroke(Color.WHITE);
        dominantCircle.setStrokeWidth(2);

        dominantTooltip = new Tooltip(
            "No dominant species"
        );

        Tooltip.install(
            dominantCircle,
            dominantTooltip
        );

        dominantLabel = new Label(
            "No dominant species"
        );

        dominantPane.getChildren().addAll(
            dominantCircle,
            dominantLabel
        );
    }

    /**
     * Updates the existing UI elements.
     *
     * Does not recreate circles, labels or tooltips.
     */
    private void updateDisplay() {

        Map<Integer, Integer> sorted =
            new TreeMap<>(populations);

        int dominantId = -1;
        int largestPopulation = 0;

        // Find dominant species
        for (Map.Entry<Integer, Integer> entry : sorted.entrySet()) {

            if (entry.getValue() > largestPopulation) {

                largestPopulation = entry.getValue();

                dominantId = entry.getKey();
            }
        }

        // Update dominant species
        updateDominant(
            dominantId,
            largestPopulation
        );

        // Update species list
        for (Map.Entry<Integer, Integer> entry : sorted.entrySet()) {

            int speciesId = entry.getKey();

            int population = entry.getValue();

            updateSpecies(
                speciesId,
                population,
                largestPopulation
            );
        }
    }

    /**
     * Updates the dominant species display.
     */
    private void updateDominant(
        int speciesId,
        int population
    ) {

        if (speciesId == -1 || population <= 0) {

            dominantCircle.setVisible(false);

            dominantLabel.setText("No dominant species");

            dominantTooltip.setText(
                "No dominant species"
            );

            return;
        }

        dominantCircle.setVisible(true);

        dominantCircle.setFill(
            getSpeciesColor(speciesId)
        );

        dominantLabel.setText(
            "Dominant: Species " + speciesId
        );

        dominantTooltip.setText(
            "Species " + speciesId +
                "\nPopulation: " + population
        );
    }

    /**
     * Creates a species row only when it does not exist.
     * Otherwise, updates the existing row.
     */
    private void updateSpecies(
        int speciesId,
        int population,
        int largestPopulation
    ) {

        SpeciesView view = speciesViews.get(speciesId);

        // Create UI elements only once per species
        if (view == null) {

            view = createSpeciesView(speciesId);

            speciesViews.put(speciesId, view);

            speciesList.getChildren().add(view.row);
        }

        // Hide species with no living population
        if (population <= 0) {

            view.row.setVisible(false);

            view.row.setManaged(false);

            return;
        }

        view.row.setVisible(true);

        view.row.setManaged(true);

        // Scale circle relative to largest population
        double radius = largestPopulation > 0
            ? 30.0 * Math.sqrt(
            (double) population / largestPopulation
        )
            : 0;

        view.circle.setRadius(radius);

        view.label.setText(
            "Species " + speciesId + ": " + population
        );

        view.tooltip.setText(
            "Species " + speciesId +
                "\nPopulation: " + population
        );
    }

    /**
     * Creates and stores the UI elements for one species.
     */
    private SpeciesView createSpeciesView(int speciesId) {

        Circle circle = new Circle(
            30,
            getSpeciesColor(speciesId)
        );

        circle.setStroke(Color.WHITE);

        circle.setStrokeWidth(1.5);

        Tooltip tooltip = new Tooltip(
            "Species " + speciesId
        );

        Tooltip.install(circle, tooltip);

        Label label = new Label(
            "Species " + speciesId + ": 0"
        );

        VBox row = new VBox(
            4,
            circle,
            label
        );

        row.setAlignment(Pos.CENTER);

        return new SpeciesView(
            circle,
            label,
            tooltip,
            row
        );
    }

    /**
     * Stores reusable JavaFX elements for one species.
     */
    private static class SpeciesView {

        final Circle circle;

        final Label label;

        final Tooltip tooltip;

        final VBox row;

        SpeciesView(
            Circle circle,
            Label label,
            Tooltip tooltip,
            VBox row
        ) {

            this.circle = circle;

            this.label = label;

            this.tooltip = tooltip;

            this.row = row;
        }
    }

    /**
     * Returns consistent species colors.
     */
    private Color getSpeciesColor(int speciesId) {

        return SPECIES_COLORS[
            Math.floorMod(
                speciesId,
                SPECIES_COLORS.length
            )
            ];
    }

    /**
     * Positions the dominant display and species list.
     */
    @Override
    protected void layoutChildren() {

        double width = getWidth();

        double height = getHeight();

        double dominantHeight = height * 0.35;

        dominantPane.resizeRelocate(
            0,
            0,
            width,
            dominantHeight
        );

        scrollPane.resizeRelocate(
            0,
            dominantHeight,
            width,
            height - dominantHeight
        );

        // Position dominant circle
        dominantCircle.setCenterX(width / 2);

        dominantCircle.setCenterY(dominantHeight / 2);

        dominantCircle.setRadius(
            Math.min(35, dominantHeight * 0.35)
        );

        // Position dominant label
        dominantLabel.setLayoutX(5);

        dominantLabel.setLayoutY(5);
    }

    /**
     * Stop updates when application closes.
     */
    public void stopAnimation() {

        updateTimer.stop();
    }
}
