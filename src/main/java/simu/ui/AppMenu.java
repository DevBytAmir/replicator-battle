package simu.ui;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Dialog;
import javafx.scene.control.ListView;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import simu.data.CsvExport;
import simu.data.ConfigSnapshot;
import simu.data.PopulationSample;
import simu.data.SimulationRepository;
import simu.model.EngineState;
import simu.model.SimulationConfig;

/** The menu bar (File, Setup, View, Help) and the dialogs behind its items. */
final class AppMenu {

    private static final DateTimeFormatter SAVE_NAME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final Scene scene;
    private final SimulationController controller;
    private final SimulationRepository repo;
    private final ControlPanel controlPanel;
    private final EventLogPanel eventLog;
    private final LineageTreeWindow lineageWindow;
    private final Consumer<String> applyTheme;
    private final Runnable showSummary;
    private final PopulationDisplay arena;
    private final SoapMod soap;

    AppMenu(Scene scene, SimulationController controller, SimulationRepository repo, ControlPanel controlPanel,
            EventLogPanel eventLog, LineageTreeWindow lineageWindow, Consumer<String> applyTheme,
            Runnable showSummary, PopulationDisplay arena, SoapMod soap) {
        this.scene = scene;
        this.controller = controller;
        this.repo = repo;
        this.controlPanel = controlPanel;
        this.eventLog = eventLog;
        this.lineageWindow = lineageWindow;
        this.applyTheme = applyTheme;
        this.showSummary = showSummary;
        this.arena = arena;
        this.soap = soap;
    }

    MenuBar build() {
        return new MenuBar(fileMenu(), setupMenu(), viewMenu(), effectsMenu(), modsMenu(), helpMenu());
    }

    private Menu fileMenu() {
        MenuItem save = item("Save simulation...", KeyCode.S, this::saveSimulation);
        MenuItem resume = item("Resume saved simulation...", KeyCode.O, this::resumeSaved);
        MenuItem loadConfig = item("Load last saved config", null, this::loadLastConfig);
        MenuItem history = item("Run history...", null, this::showRunHistory);
        MenuItem exportRun = item("Export current run (CSV)...", null, this::exportCurrentRun);
        MenuItem exportLog = item("Export event log (CSV)...", null,
            () -> LogExport.chooseAndWrite(scene.getWindow(), "event-log.csv", eventLog::writeCsv));
        MenuItem exit = item("Exit", null, Platform::exit);

        return new Menu("File", null, save, resume, new SeparatorMenuItem(), loadConfig, history,
            new SeparatorMenuItem(), exportRun, exportLog, new SeparatorMenuItem(), exit);
    }

    private Menu setupMenu() {
        return new Menu("Setup", null, item("Seed values...", KeyCode.E, this::openSetupDialog));
    }

    private Menu viewMenu() {
        ToggleGroup themes = new ToggleGroup();
        RadioMenuItem dark = new RadioMenuItem("Dark console");
        RadioMenuItem light = new RadioMenuItem("Light neutral");
        dark.setToggleGroup(themes);
        light.setToggleGroup(themes);
        dark.setSelected(true);
        dark.setOnAction(e -> applyTheme.accept("style.css"));
        light.setOnAction(e -> applyTheme.accept("style-light.css"));

        return new Menu("View", null, item("Run results...", KeyCode.R, showSummary),
            item("Lineage tree...", KeyCode.L, lineageWindow::show),
            new Menu("Theme", null, dark, light));
    }

    private Menu effectsMenu() {
        List<CheckMenuItem> toggles = new ArrayList<>();
        for (ArenaEffect effect : ArenaEffect.values()) {
            CheckMenuItem toggle = new CheckMenuItem(effect.label());
            toggle.setSelected(arena.isEffect(effect));
            toggle.setOnAction(e -> arena.setEffect(effect, toggle.isSelected()));
            toggles.add(toggle);
        }
        MenuItem allOn = item("Turn all on", null, () -> setAllEffects(toggles, true));
        MenuItem allOff = item("Turn all off", null, () -> setAllEffects(toggles, false));

        Menu menu = new Menu("Effects");
        menu.getItems().addAll(toggles);
        menu.getItems().addAll(new SeparatorMenuItem(), allOn, allOff);
        return menu;
    }

    private void setAllEffects(List<CheckMenuItem> toggles, boolean on) {
        ArenaEffect[] effects = ArenaEffect.values();
        for (int i = 0; i < effects.length; i++) {
            toggles.get(i).setSelected(on);
            arena.setEffect(effects[i], on);
        }
    }

    private Menu modsMenu() {
        CheckMenuItem bonus = new CheckMenuItem("Soap bonus (turns up now and then while running)");
        bonus.setSelected(soap.isBonusEnabled());
        bonus.setOnAction(e -> soap.setBonusEnabled(bonus.isSelected()));

        MenuItem useNow = item("Use soap now", null, soap::useNow);

        ToggleGroup strengths = new ToggleGroup();
        Menu strength = new Menu("Soap strength");
        for (int i = 0; i < SoapMod.STRENGTHS.length; i++) {
            RadioMenuItem option = new RadioMenuItem(SoapMod.STRENGTH_LABELS[i]);
            option.setToggleGroup(strengths);
            option.setSelected(SoapMod.STRENGTHS[i] == soap.strength());
            double share = SoapMod.STRENGTHS[i];
            option.setOnAction(e -> soap.setStrength(share));
            strength.getItems().add(option);
        }

        Menu menu = new Menu("Mods");
        menu.getItems().addAll(bonus, useNow, new SeparatorMenuItem(), strength);
        return menu;
    }

    private Menu helpMenu() {
        return new Menu("Help", null, item("Keyboard shortcuts", null, () -> info("Keyboard shortcuts",
            "Space  start / pause / resume\nS  step one tick\nR  reset (asks first)\n"
                + "Ctrl+S  save simulation\nCtrl+O  resume a saved simulation\n"
                + "Ctrl+E  setup (seed values)\nCtrl+L  lineage tree\nCtrl+R  run results")));
    }

    // Repository failures surface as IllegalStateException; show them rather than losing them in the log.
    private MenuItem item(String text, KeyCode shortcut, Runnable action) {
        MenuItem item = new MenuItem(text);
        if (shortcut != null) {
            item.setAccelerator(new KeyCodeCombination(shortcut, KeyCombination.SHORTCUT_DOWN));
        }
        item.setOnAction(e -> {
            try {
                action.run();
            } catch (IllegalStateException ex) {
                Alert alert = new Alert(Alert.AlertType.ERROR, ex.getMessage());
                styled(alert);
                alert.showAndWait();
            }
        });
        return item;
    }

    private void openSetupDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Setup");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setContent(controlPanel.getSetupSection());
        dialog.getDialogPane().getStyleClass().add("panel");
        styled(dialog);
        dialog.showAndWait();
    }

    private void saveSimulation() {
        TextInputDialog dialog = new TextInputDialog("save-" + LocalDateTime.now().format(SAVE_NAME));
        dialog.setTitle("Save simulation");
        dialog.setHeaderText("Name this save (saving under an existing name replaces it)");
        styled(dialog);
        dialog.showAndWait().map(String::trim).filter(n -> !n.isEmpty()).ifPresent(name ->
            info("Save simulation", controller.saveState(name)
                ? "Saved \"" + name + "\". Resume it later from File > Resume saved simulation."
                : "Nothing to save yet: start the simulation first."));
    }

    private void resumeSaved() {
        List<String> names = repo.listStateNames();
        if (names.isEmpty()) {
            info("Resume saved simulation", "No saved simulations yet. Use File > Save simulation first.");
            return;
        }
        pick("Resume saved simulation", "Pick a save. It opens paused at the saved time; press Resume to continue.",
            "Resume", names).ifPresent(name -> {
                EngineState state = repo.loadState(name);
                if (state == null) {
                    info("Resume saved simulation", "That save no longer exists.");
                    return;
                }
                controller.restoreState(state);
                controlPanel.markRestored();
            });
    }

    private void loadLastConfig() {
        ConfigSnapshot last = repo.loadLastConfig();
        if (last != null) {
            SimulationConfig.getInstance().applyMap(last.getValues());
            controlPanel.refreshFromConfig();
        }
    }

    private void exportCurrentRun() {
        List<PopulationSample> samples = controller.snapshotSamples();
        if (samples.isEmpty()) {
            info("Export current run", "Nothing to export yet: run the simulation first.");
            return;
        }
        LogExport.chooseAndWrite(scene.getWindow(), "run.csv", path -> CsvExport.writeSamples(path, samples, tickInterval()));
    }

    private void showRunHistory() {
        List<String> runIds = repo.listRunIds();
        if (runIds.isEmpty()) {
            info("Run history", "No saved runs yet. Stop or save a run to record it.");
            return;
        }
        pick("Run history", "Saved runs (population over time)", "Export CSV...", runIds).ifPresent(runId ->
            LogExport.chooseAndWrite(scene.getWindow(), runId + ".csv",
                path -> CsvExport.writeSamples(path, repo.loadRun(runId), tickInterval())));
    }

    private Optional<String> pick(String title, String header, String confirm, List<String> choices) {
        ListView<String> list = new ListView<>(FXCollections.observableArrayList(choices));
        list.getSelectionModel().selectFirst();
        list.setPrefHeight(220);

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        ButtonType confirmType = new ButtonType(confirm, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(list);
        dialog.setResultConverter(b -> b == confirmType ? list.getSelectionModel().getSelectedItem() : null);
        styled(dialog);
        return dialog.showAndWait();
    }

    private static double tickInterval() {
        return SimulationConfig.getInstance().getTickInterval();
    }

    private void info(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message);
        alert.setTitle(title);
        alert.setHeaderText(title);
        styled(alert);
        alert.showAndWait();
    }

    private void styled(Dialog<?> dialog) {
        dialog.initOwner(scene.getWindow());
        dialog.getDialogPane().getStylesheets().setAll(scene.getStylesheets());
    }
}
