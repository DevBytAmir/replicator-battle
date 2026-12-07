package simu.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import simu.model.SimulationConfig;
import simu.model.SimulationConfig.MutationMode;
import simu.model.SimulationConfig.PairingMode;

/**
 * Sliders/fields for every value in {@code simu.model.SimulationConfig},
 * plus Start/Pause/Resume/Stop/Step buttons wired to a
 * {@link SimulationController}.
 *
 * Config changes are written straight to the singleton. The engine reads
 * them on each tick, so the speed slider takes effect while running.
 *
 * See issue #24.
 */

public class ControlPanel extends VBox {

    /** Speed slider bounds for {@code simulationSpeed} (simulated time per wall-clock second). */
    static final double MIN_SPEED = 1.0;
    static final double MAX_SPEED = 50.0;

    private enum RunState { IDLE, RUNNING, PAUSED }

    private final SimulationController controller;
    private final SimulationConfig config = SimulationConfig.getInstance();
    private RunState state = RunState.IDLE;

    private final Button startButton = new Button("Start");
    private final Button pauseButton = new Button("Pause");
    private final Button resumeButton = new Button("Resume");
    private final Button stopButton = new Button("Stop");
    private final Button stepButton = new Button("Step");

    private final Button explosionsButton = new Button("Explosions: Off");

    private final TextField capacityField = new TextField();
    private final Label capacityError = new Label();
    private final Slider speedSlider = new Slider(MIN_SPEED, MAX_SPEED, 10.0);
    private final Label speedValue = new Label();
    private final TextField[] seedFields = new TextField[6];
    private boolean explosionsEnabled = false;
    private PopulationDisplay populationDisplay;
    public ControlPanel(SimulationController controller) {
        this.controller = controller;
        setSpacing(12);
        setPadding(new Insets(12));
        getChildren().addAll(buildConfigSection(), buildRunSection());
        updateButtons();
    }
    public void setPopulationDisplay(PopulationDisplay populationDisplay) {
        this.populationDisplay = populationDisplay;
        if (this.populationDisplay != null) {
            this.populationDisplay.setExplosionsEnabled(explosionsEnabled);
        }
    }

    private GridPane buildConfigSection() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);

        ComboBox<MutationMode> mutationMode = new ComboBox<>();
        mutationMode.getItems().setAll(MutationMode.values());
        mutationMode.setValue(config.getMutationMode());
        mutationMode.setOnAction(e -> config.setMutationMode(mutationMode.getValue()));

        ComboBox<PairingMode> pairingMode = new ComboBox<>();
        pairingMode.getItems().setAll(PairingMode.values());
        pairingMode.setValue(config.getPairingMode());
        pairingMode.setOnAction(e -> config.setPairingMode(pairingMode.getValue()));

        capacityField.setText(String.valueOf(config.getCarryingCapacity()));
        capacityField.setOnAction(e -> applyCapacity());
        capacityField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                applyCapacity();
            }
        });
        capacityField.setPrefColumnCount(6);
        capacityError.setStyle("-fx-text-fill: #c0392b;");

        speedSlider.setValue(config.getSimulationSpeed());
        speedValue.setText(formatSpeed(config.getSimulationSpeed()));
        // Live: the controller reads simulationSpeed on every slice, so this applies while running.
        speedSlider.valueProperty().addListener((obs, oldV, newV) -> {
            config.setSimulationSpeed(newV.doubleValue());
            speedValue.setText(formatSpeed(newV.doubleValue()));
        });

        grid.addRow(0, new Label("Mutation mode"), mutationMode);
        grid.addRow(1, new Label("Pairing mode"), pairingMode);
        grid.addRow(2, new Label("Carrying capacity"), capacityField, capacityError);
        grid.addRow(3, new Label("Speed"), speedSlider, speedValue);
        speedSlider.setPrefWidth(200);

        String[] seedLabels = {"Seed reproduction %", "Seed mutation %", "Seed death %",
            "Seed attack", "Seed defense", "Seed HP"};
        double[] seedValues = {config.getSeedReproductionRate(), config.getSeedMutationRate(),
            config.getSeedDeathRate(), config.getSeedAttack(), config.getSeedDefense(), config.getSeedHp()};
        for (int i = 0; i < seedFields.length; i++) {
            final int index = i;
            TextField field = new TextField(formatSpeed(seedValues[i]));
            field.setPrefColumnCount(6);
            field.setOnAction(e -> applySeed(index, field));
            field.focusedProperty().addListener((obs, was, focused) -> {
                if (!focused) {
                    applySeed(index, field);
                }
            });
            seedFields[i] = field;
            grid.addRow(4 + i, new Label(seedLabels[i]), field);
        }
        return grid;
    }

    /** Accepts a number; clamps it through the config setter and shows the stored value back. */
    private void applySeed(int index, TextField field) {
        try {
            double value = Double.parseDouble(field.getText().trim());
            switch (index) {
                case 0 -> config.setSeedReproductionRate(value);
                case 1 -> config.setSeedMutationRate(value);
                case 2 -> config.setSeedDeathRate(value);
                case 3 -> config.setSeedAttack(value);
                case 4 -> config.setSeedDefense(value);
                default -> config.setSeedHp(value);
            }
        } catch (NumberFormatException e) {
            // Ignore bad text; restore the stored value below.
        }
        field.setText(formatSpeed(storedSeed(index)));
    }

    private double storedSeed(int index) {
        return switch (index) {
            case 0 -> config.getSeedReproductionRate();
            case 1 -> config.getSeedMutationRate();
            case 2 -> config.getSeedDeathRate();
            case 3 -> config.getSeedAttack();
            case 4 -> config.getSeedDefense();
            default -> config.getSeedHp();
        };
    }

    /** Accepts only a whole number above zero; otherwise shows an error and restores the last valid value. */
    private void applyCapacity() {
        String text = capacityField.getText().trim();
        try {
            int value = Integer.parseInt(text);
            if (value <= 0) {
                throw new NumberFormatException();
            }
            config.setCarryingCapacity(value);
            capacityError.setText("");
        } catch (NumberFormatException e) {
            capacityError.setText("Must be a whole number above 0");
            capacityField.setText(String.valueOf(config.getCarryingCapacity()));
        }
    }

    private HBox buildRunSection() {
        startButton.setOnAction(e -> {
            state = RunState.RUNNING;
            controller.start();
            updateButtons();
        });
        pauseButton.setOnAction(e -> {
            state = RunState.PAUSED;
            controller.pause();
            updateButtons();
        });
        resumeButton.setOnAction(e -> {
            state = RunState.RUNNING;
            controller.resume();
            updateButtons();
        });
        stopButton.setOnAction(e -> {
            state = RunState.IDLE;
            controller.stop();
            updateButtons();
        });
        stepButton.setOnAction(e -> {
            state = RunState.PAUSED;
            controller.step();
            updateButtons();
        });
        explosionsButton.setOnAction(e -> {
            explosionsEnabled = !explosionsEnabled;

            explosionsButton.setText(
                explosionsEnabled ? "Explosions: On" : "Explosions: Off"
            );

            System.out.println("Button clicked. Explosions: " + explosionsEnabled);

            if (populationDisplay == null) {
                System.err.println("ERROR: PopulationDisplay is null!");
                return;
            }

            populationDisplay.setExplosionsEnabled(explosionsEnabled);
        });
        return new HBox(8, startButton, pauseButton, resumeButton, stopButton, stepButton, explosionsButton);
    }

    /** Step is available whenever the simulation is not running; the others follow the run state. */
    private void updateButtons() {
        startButton.setDisable(state != RunState.IDLE);
        pauseButton.setDisable(state != RunState.RUNNING);
        resumeButton.setDisable(state != RunState.PAUSED);
        stopButton.setDisable(state == RunState.IDLE);
        stepButton.setDisable(state == RunState.RUNNING);
    }

    private static String formatSpeed(double value) {
        return String.format("%.2f", value);
    }
}
