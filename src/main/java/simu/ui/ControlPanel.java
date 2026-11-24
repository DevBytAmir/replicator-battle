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

    /** Speed slider bounds for {@code tickInterval} (simulated time per tick). */
    static final double MIN_TICK_INTERVAL = 0.1;
    static final double MAX_TICK_INTERVAL = 10.0;

    private enum RunState { IDLE, RUNNING, PAUSED }

    private final SimulationController controller;
    private final SimulationConfig config = SimulationConfig.getInstance();
    private RunState state = RunState.IDLE;

    private final Button startButton = new Button("Start");
    private final Button pauseButton = new Button("Pause");
    private final Button resumeButton = new Button("Resume");
    private final Button stopButton = new Button("Stop");
    private final Button stepButton = new Button("Step");

    private final TextField capacityField = new TextField();
    private final Label capacityError = new Label();
    private final Slider speedSlider = new Slider(MIN_TICK_INTERVAL, MAX_TICK_INTERVAL, 1.0);
    private final Label speedValue = new Label();

    public ControlPanel(SimulationController controller) {
        this.controller = controller;
        setSpacing(12);
        setPadding(new Insets(12));
        getChildren().addAll(buildConfigSection(), buildRunSection());
        updateButtons();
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

        speedSlider.setValue(config.getTickInterval());
        speedValue.setText(formatSpeed(config.getTickInterval()));
        // Live: the engine reads tickInterval each tick, so this applies while running.
        speedSlider.valueProperty().addListener((obs, oldV, newV) -> {
            config.setTickInterval(newV.doubleValue());
            speedValue.setText(formatSpeed(newV.doubleValue()));
        });

        grid.addRow(0, new Label("Mutation mode"), mutationMode);
        grid.addRow(1, new Label("Pairing mode"), pairingMode);
        grid.addRow(2, new Label("Carrying capacity"), capacityField, capacityError);
        grid.addRow(3, new Label("Tick interval"), speedSlider, speedValue);
        speedSlider.setPrefWidth(200);
        return grid;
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
        return new HBox(8, startButton, pauseButton, resumeButton, stopButton, stepButton);
    }

    /** Step is available whenever the simulation is not running; the others follow the run state. */
    private void updateButtons() {
        startButton.setDisable(state != RunState.IDLE);
        pauseButton.setDisable(state != RunState.RUNNING);
        resumeButton.setDisable(state != RunState.PAUSED);
        stopButton.setDisable(state == RunState.IDLE);
        stepButton.setDisable(state == RunState.RUNNING);
    }

    private static String formatSpeed(double tickInterval) {
        return String.format("%.2f", tickInterval);
    }
}
