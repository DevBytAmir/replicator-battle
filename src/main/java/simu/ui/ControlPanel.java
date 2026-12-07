package simu.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Tooltip;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import simu.model.SimulationConfig;
import simu.model.SimulationConfig.CeilingMode;
import simu.model.SimulationConfig.DiversityMode;
import simu.model.SimulationConfig.MutationMode;
import simu.model.SimulationConfig.PairingMode;

/**
 * Builds the two control surfaces for {@code SimulationConfig}: a "Setup" section (seed values,
 * locked while a run is active) and the control bar (run buttons plus settings that are safe to
 * change mid-run). Config changes are written straight to the singleton; the engine reads them
 * each tick.
 */
public class ControlPanel {

    /** Speed slider bounds for {@code simulationSpeed} (ticks per wall-clock second). */
    static final double MIN_SPEED = 1.0;
    static final double MAX_SPEED = 200.0;

    private static final String DIVERSITY_HELP = """
        Helps several species coexist instead of one taking over (changeable while running):
        Off: the strongest lineage tends to win everything.
        Protect rare species: in an Arena fight, a loser from a smaller species is often spared and the
        other fighter dies instead. The rarer the species, the more often. Only applies to Arena fights.""";

    private static final String CEILING_HELP = """
        How the population is held at the carrying capacity (changeable while running):
        Arena fights: over capacity, pairs fight and losers are removed.
        Reproduction throttle: births slow to zero as the population nears capacity.
        Hard cap: no births once at capacity.
        Random cull: over capacity, random replicators are removed.
        Weakest-first cull: over capacity, the weakest are removed.
        Density-dependent death: the death rate rises toward the reproduction rate as the population nears capacity,
        so births and deaths balance there (a soft cap: it can overshoot, but settles at the capacity).""";

    private enum RunState { IDLE, RUNNING, PAUSED }

    private final SimulationController controller;
    private final SimulationConfig config = SimulationConfig.getInstance();
    private RunState state = RunState.IDLE;

    private final Button startButton = new Button("Start");
    private final Button pauseButton = new Button("Pause");
    private final Button resumeButton = new Button("Resume");
    private final Button stopButton = new Button("Stop");
    private final Button stepButton = new Button("Step");
    private final Button resetButton = new Button("Reset");

    private final ComboBox<MutationMode> mutationMode = new ComboBox<>();
    private final ComboBox<PairingMode> pairingMode = new ComboBox<>();
    private final ComboBox<CeilingMode> ceilingMode = new ComboBox<>();
    private final ComboBox<DiversityMode> diversityMode = new ComboBox<>();
    private final CheckBox endOnDominance = new CheckBox("End on dominance");

    private final TextField capacityField = new TextField();
    private final TextField maxTicksField = new TextField();
    private final Label capacityError = new Label();
    private final Slider speedSlider = new Slider(MIN_SPEED, MAX_SPEED, 10.0);
    private final Label speedValue = new Label();
    private final TextField[] seedFields = new TextField[6];
    private final TextField mutationCapField = new TextField();
    private final TextField softCeilingField = new TextField();
    private final Label seedNotice = new Label();
    private final Label limitsNotice = new Label();
    private final VBox setupSection = new VBox(10);
    private final Label setupLockedNotice = new Label();
    private boolean hasRun = false;
    private PopulationDisplay populationDisplay;
    private Supplier<Runnable> onStop = () -> () -> { };

    /**
     * Creates the panel and builds its Setup section, driving the given controller.
     *
     * @param controller the controller that runs the simulation
     */
    public ControlPanel(SimulationController controller) {
        this.controller = controller;
        buildSetupSection();
    }

    /**
     * Sets the Arena to animate while the run moves, and to freeze while it is paused.
     *
     * @param populationDisplay the Arena display
     */
    public void setPopulationDisplay(PopulationDisplay populationDisplay) {
        this.populationDisplay = populationDisplay;
    }

    /**
     * The seed values; they only matter before a run starts, so they lock while one is active.
     *
     * @return the section, to be shown in the Setup dialog
     */
    public VBox getSetupSection() {
        return setupSection;
    }

    /** Start when idle, pause when running, resume when paused. */
    public void togglePlayPause() {
        switch (state) {
            case IDLE -> start();
            case RUNNING -> pause();
            case PAUSED -> resume();
        }
    }

    /**
     * Starts a run. Does nothing unless the panel is idle.
     */
    public void start() {
        if (state != RunState.IDLE) {
            return;
        }
        hasRun = true;
        state = RunState.RUNNING;
        controller.start();
        setSetupLocked(true);
        setMoving(true);
        updateButtons();
    }

    /**
     * Freezes the run in place; nothing is saved. Does nothing unless a run is active.
     */
    public void pause() {
        if (state != RunState.RUNNING) {
            return;
        }
        state = RunState.PAUSED;
        controller.pause();
        setMoving(false);
        updateButtons();
    }

    /**
     * Continues a paused run. Does nothing unless a run is paused.
     */
    public void resume() {
        if (state != RunState.PAUSED) {
            return;
        }
        state = RunState.RUNNING;
        controller.resume();
        setMoving(true);
        updateButtons();
    }

    /**
     * Called just before a stop clears the board, so results can still be captured. The returned
     * action runs once the stop has finished (the run saved, the board cleared).
     *
     * @param onStop supplies, just before a stop clears the board, the action to run once the stop has finished
     */
    public void setOnStop(Supplier<Runnable> onStop) {
        this.onStop = onStop;
    }

    /** Ends the run: it is saved, then the board is cleared. */
    public void stop() {
        if (state == RunState.IDLE) {
            return;
        }
        controller.pause();
        Runnable afterStop = onStop.get();
        hasRun = false;
        state = RunState.IDLE;
        controller.finishRun();
        setSetupLocked(false);
        setMoving(false);
        updateButtons();
        afterStop.run();
    }

    /**
     * Advances exactly one tick, leaving the run paused. Does nothing while a run is active.
     */
    public void step() {
        if (state == RunState.RUNNING) {
            return;
        }
        hasRun = true;
        state = RunState.PAUSED;
        controller.step();
        setSetupLocked(true);
        setMoving(false);
        updateButtons();
    }

    /** Discards the run without saving, after confirming if there is anything to lose. */
    public void reset() {
        if (state == RunState.RUNNING || (hasRun && !confirmReset())) {
            return;
        }
        hasRun = false;
        state = RunState.IDLE;
        controller.reset();
        setSetupLocked(false);
        setMoving(false);
        updateButtons();
    }

    /** After a saved state was restored: paused at the saved time, with the Setup values locked. */
    public void markRestored() {
        state = RunState.PAUSED;
        hasRun = true;
        setSetupLocked(true);
        setMoving(false);
        refreshFromConfig();
        updateButtons();
    }

    /** Re-reads every seed field (and carrying capacity) from {@code config}, e.g. after a Load. */
    public void refreshFromConfig() {
        for (int i = 0; i < seedFields.length; i++) {
            seedFields[i].setText(formatNumber(storedSeed(i)));
        }
        capacityField.setText(String.valueOf(config.getCarryingCapacity()));
        maxTicksField.setText(String.valueOf(config.getMaxTicks()));
        mutationCapField.setText(formatNumber(config.getMutationMagnitudeCap()));
        softCeilingField.setText(formatNumber(config.getSoftCeiling()));
        seedNotice.setText("");
        limitsNotice.setText("");
        endOnDominance.setSelected(config.isEndOnDominance());
        mutationMode.setValue(config.getMutationMode());
        pairingMode.setValue(config.getPairingMode());
        ceilingMode.setValue(config.getCeilingMode());
        diversityMode.setValue(config.getDiversityMode());
    }

    /**
     * Run controls plus settings that are safe to change while the simulation is live.
     *
     * @return the bar, to be placed at the bottom of the window
     */
    public VBox getLiveControlBar() {
        VBox bar = new VBox(8, buildRunButtons(), buildLiveSettings());
        bar.setAlignment(Pos.CENTER);
        bar.setPadding(new Insets(10, 14, 10, 14));
        bar.getStyleClass().add("control-bar");

        updateButtons();
        return bar;
    }

    private void buildSetupSection() {
        setupSection.setPadding(new Insets(14));
        setupSection.getStyleClass().add("setup-section");

        setupLockedNotice.setText("");
        setupLockedNotice.getStyleClass().add("locked-notice");

        String[] seedLabels = {
            "Reproduction %", "Mutation %", "Death %", "Attack", "Defense", "HP"
        };
        String[] seedHelp = {
            "Chance per tick that a replicator spawns a copy of itself.",
            "Chance per tick that a replicator's stats mutate slightly.",
            "Chance per tick that a replicator dies of natural causes.",
            "How much damage this species deals in an Arena fight.",
            "How much damage this species can absorb before losing a fight.",
            "Starting health; a replicator is removed once this reaches zero."
        };
        double[] seedValues = {
            config.getSeedReproductionRate(), config.getSeedMutationRate(),
            config.getSeedDeathRate(), config.getSeedAttack(),
            config.getSeedDefense(), config.getSeedHp()
        };

        setupSection.getChildren().add(setupLockedNotice);

        for (int i = 0; i < seedFields.length; i++) {
            final int index = i;
            TextField field = new TextField(formatNumber(seedValues[i]));
            field.setPrefColumnCount(6);
            field.setOnAction(e -> applySeed(index, field));
            field.focusedProperty().addListener((obs, was, focused) -> {
                if (!focused) {
                    applySeed(index, field);
                }
            });
            field.setPrefColumnCount(6);
            seedFields[i] = field;
            setupSection.getChildren().add(UiHelpers.fieldRow(seedLabels[i], seedHelp[i], field));
        }
        styleNotice(seedNotice);
        setupSection.getChildren().add(seedNotice);
    }

    private VBox buildLiveSettings() {
        mutationMode.getItems().setAll(MutationMode.values());
        mutationMode.setValue(config.getMutationMode());
        mutationMode.setOnAction(e -> config.setMutationMode(mutationMode.getValue()));

        pairingMode.getItems().setAll(PairingMode.values());
        pairingMode.setValue(config.getPairingMode());
        pairingMode.setOnAction(e -> config.setPairingMode(pairingMode.getValue()));

        ceilingMode.getItems().setAll(CeilingMode.values());
        ceilingMode.setValue(config.getCeilingMode());
        ceilingMode.setOnAction(e -> config.setCeilingMode(ceilingMode.getValue()));

        diversityMode.getItems().setAll(DiversityMode.values());
        diversityMode.setValue(config.getDiversityMode());
        diversityMode.setOnAction(e -> config.setDiversityMode(diversityMode.getValue()));

        capacityField.setText(String.valueOf(config.getCarryingCapacity()));
        capacityField.setOnAction(e -> applyCapacity());
        capacityField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                applyCapacity();
            }
        });
        capacityField.setPrefColumnCount(6);
        capacityError.setStyle("-fx-text-fill: #e0776b;");

        maxTicksField.setText(String.valueOf(config.getMaxTicks()));
        maxTicksField.setPrefColumnCount(6);
        maxTicksField.setOnAction(e -> applyMaxTicks());
        maxTicksField.focusedProperty().addListener((obs, was, focused) -> {
            if (!focused) {
                applyMaxTicks();
            }
        });

        speedSlider.setValue(config.getSimulationSpeed());
        speedValue.setText(formatMultiplier(config.getSimulationSpeed()));
        speedSlider.setPrefWidth(160);
        // Live: the controller reads simulationSpeed on every slice, so this applies while running.
        speedSlider.valueProperty().addListener((obs, oldV, newV) -> {
            config.setSimulationSpeed(newV.doubleValue());
            speedValue.setText(formatMultiplier(newV.doubleValue()));
        });

        HBox presets = new HBox(4);
        for (double preset : new double[] {1, 5, 10, 25, 50, 100, 200}) {
            Button b = new Button(formatMultiplier(preset));
            b.getStyleClass().add("preset-button");
            b.setOnAction(e -> speedSlider.setValue(preset));
            presets.getChildren().add(b);
        }

        endOnDominance.setSelected(config.isEndOnDominance());
        endOnDominance.setOnAction(e -> config.setEndOnDominance(endOnDominance.isSelected()));
        endOnDominance.setTooltip(new Tooltip("Pause and show the results once one species has held 90% of the "
            + "population for 250 ticks in a row."));

        HBox row1 = new HBox(10,
            UiHelpers.fieldRow("Mutation mode", "How a mutated child's stats are derived from its parent.", mutationMode),
            UiHelpers.fieldRow("Pairing mode", "How replicators are matched against each other in the Arena.", pairingMode),
            endOnDominance
        );
        HBox row2 = new HBox(16,
            UiHelpers.fieldRow("Ceiling mode", CEILING_HELP, ceilingMode),
            UiHelpers.fieldRow("Carrying capacity", "The population size the ceiling mode keeps the simulation at or under.",
                capacityField),
            capacityError,
            UiHelpers.fieldRow("Stop at tick", "The run pauses itself and shows its results at this tick. 0 means no limit.",
                maxTicksField)
        );
        mutationCapField.setText(formatNumber(config.getMutationMagnitudeCap()));
        softCeilingField.setText(formatNumber(config.getSoftCeiling()));
        for (TextField f : new TextField[] {mutationCapField, softCeilingField}) {
            f.setPrefColumnCount(6);
        }
        mutationCapField.setOnAction(e -> applyMutationCap());
        mutationCapField.focusedProperty().addListener((obs, was, focused) -> {
            if (!focused) {
                applyMutationCap();
            }
        });
        softCeilingField.setOnAction(e -> applySoftCeiling());
        softCeilingField.focusedProperty().addListener((obs, was, focused) -> {
            if (!focused) {
                applySoftCeiling();
            }
        });
        styleNotice(limitsNotice);
        HBox row2b = new HBox(16,
            UiHelpers.fieldRow("Mutation cap %", "The most a single mutation can change a trait, as a percentage "
                + "of its current value (0 to 100).", mutationCapField),
            UiHelpers.fieldRow("Soft ceiling", "Attack, defense and HP gains shrink as a trait nears this value "
                + "and stop at it. 0 means no ceiling.", softCeilingField),
            UiHelpers.fieldRow("Diversity", DIVERSITY_HELP, diversityMode),
            limitsNotice
        );
        HBox row3 = new HBox(16,
            UiHelpers.fieldRow("Speed", "How many ticks are simulated per real second.",
                speedSlider),
            speedValue,
            presets
        );
        row1.setAlignment(Pos.CENTER);
        row2.setAlignment(Pos.CENTER);
        row2b.setAlignment(Pos.CENTER);
        row3.setAlignment(Pos.CENTER);

        VBox settings = new VBox(6, row1, row2, row2b, row3);
        settings.setAlignment(Pos.CENTER);
        return settings;
    }

    private static final String[] SEED_NAMES = {
        "Reproduction %", "Mutation %", "Death %", "Attack", "Defense", "HP"
    };

    /** Accepts a number; the config setter clamps it, and a message says so if the stored value differs. */
    private void applySeed(int index, TextField field) {
        applyNumber(field, SEED_NAMES[index], seedNotice, value -> {
            switch (index) {
                case 0 -> config.setSeedReproductionRate(value);
                case 1 -> config.setSeedMutationRate(value);
                case 2 -> config.setSeedDeathRate(value);
                case 3 -> config.setSeedAttack(value);
                case 4 -> config.setSeedDefense(value);
                default -> config.setSeedHp(value);
            }
        }, () -> storedSeed(index));
    }

    private void applyMutationCap() {
        applyNumber(mutationCapField, "Mutation cap", limitsNotice, config::setMutationMagnitudeCap,
            config::getMutationMagnitudeCap);
    }

    private void applySoftCeiling() {
        applyNumber(softCeilingField, "Soft ceiling", limitsNotice, config::setSoftCeiling, config::getSoftCeiling);
    }

    /**
     * Parses {@code field}, hands the value to {@code setter} (which clamps it), shows the stored value back and
     * tells the user in {@code notice} when it was changed or could not be read.
     */
    private void applyNumber(TextField field, String name, Label notice, DoubleConsumer setter,
                             DoubleSupplier stored) {
        try {
            double entered = Double.parseDouble(field.getText().trim());
            setter.accept(entered);
            notice.setText(FieldFeedback.clamped(name, entered, stored.getAsDouble()));
        } catch (NumberFormatException e) {
            notice.setText(FieldFeedback.notANumber(name, stored.getAsDouble()));
        }
        field.setText(formatNumber(stored.getAsDouble()));
    }

    private void styleNotice(Label notice) {
        notice.setStyle("-fx-text-fill: #e0776b;");
        notice.setWrapText(true);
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

    private void applyMaxTicks() {
        try {
            config.setMaxTicks(Integer.parseInt(maxTicksField.getText().trim()));
        } catch (NumberFormatException e) {
            // keep the previous limit
        }
        maxTicksField.setText(String.valueOf(config.getMaxTicks()));
    }

    private HBox buildRunButtons() {
        startButton.setTooltip(new Tooltip("Start the simulation (Space)"));
        pauseButton.setTooltip(new Tooltip("Freeze the run; nothing is saved, Resume continues it (Space)"));
        resumeButton.setTooltip(new Tooltip("Continue a paused run (Space)"));
        stopButton.setTooltip(new Tooltip("End the run: saves it to the database, then clears the board"));
        stepButton.setTooltip(new Tooltip("Advance exactly one tick (S)"));
        resetButton.setTooltip(new Tooltip("Discard the run without saving and start clean (R)"));

        startButton.setOnAction(e -> start());
        pauseButton.setOnAction(e -> pause());
        resumeButton.setOnAction(e -> resume());
        stopButton.setOnAction(e -> stop());
        stepButton.setOnAction(e -> step());
        resetButton.setOnAction(e -> reset());
        HBox buttons = new HBox(8, startButton, pauseButton, resumeButton, stopButton, stepButton, resetButton);
        buttons.setAlignment(Pos.CENTER);
        return buttons;
    }

    private boolean confirmReset() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
            "Reset discards the current run without saving it. Use Stop to save it first.",
            ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText("Discard this run?");
        alert.initOwner(resetButton.getScene().getWindow());
        alert.getDialogPane().getStylesheets().setAll(resetButton.getScene().getStylesheets());
        return alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    private void setMoving(boolean moving) {
        if (populationDisplay != null) {
            populationDisplay.setMoving(moving);
        }
    }

    private void setSetupLocked(boolean locked) {
        for (TextField field : seedFields) {
            field.setDisable(locked);
        }
        setupLockedNotice.setText(locked ? "Locked while the simulation is running" : "");
    }

    /** Step is available whenever the simulation is not running; the others follow the run state. */
    private void updateButtons() {
        startButton.setDisable(state != RunState.IDLE);
        pauseButton.setDisable(state != RunState.RUNNING);
        resumeButton.setDisable(state != RunState.PAUSED);
        stopButton.setDisable(state == RunState.IDLE);
        stepButton.setDisable(state == RunState.RUNNING);
        resetButton.setDisable(state == RunState.RUNNING);
    }

    private static String formatMultiplier(double value) {
        return value == Math.rint(value)
            ? String.format("%.0f/s", value)
            : String.format("%.1f/s", value);
    }

    private static String formatNumber(double value) {
        return String.format("%.2f", value);
    }
}
