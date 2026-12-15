package simu.ui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.NumberAxis;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import simu.data.ConfigSnapshot;
import simu.data.SqliteSimulationRepository;
import simu.framework.Trace;
import simu.model.MyEngine;
import simu.model.SimulationConfig;

/**
 * JavaFX entry point: builds the engine, controller and views and lays them out.
 */
public class SimulatorApp extends Application {

    /** Creates the application; JavaFX calls this and then {@link #start(javafx.stage.Stage)}. */
    public SimulatorApp() {
    }

    private static final String DATABASE_FILE = "replicator-battle.db";
    private static final String DEFAULT_THEME = "style.css";
    private static final double SPLASH_SECONDS = 3;

    private SqliteSimulationRepository repository;
    private SimulationController controller;
    private PopulationDisplay arena;
    private PopulationChartView chart;
    private SpeciesLeaderboard leaderboard;
    private SpeciesDetailsPanel details;
    private EventLogPanel eventLog;
    private LineageTreeWindow lineageWindow;
    private RunResultsWindow resultsWindow;
    private SoapMod soap;
    private final RunStatistics runStatistics = new RunStatistics();
    private TabPane inspectorTabs;
    private Scene scene;

    @Override
    public void start(Stage primaryStage) {
        new IntroSplash().show(SPLASH_SECONDS, () -> showMainWindow(primaryStage));
    }

    private void showMainWindow(Stage primaryStage) {
        Trace.setTraceLevel(Trace.Level.WAR);
        repository = new SqliteSimulationRepository(DatabaseLocation.resolve(DATABASE_FILE));
        restoreLastConfig();

        controller = new SimulationController(new MyEngine(), repository);
        ControlPanel controlPanel = new ControlPanel(controller);
        StatusHeader header = new StatusHeader();
        arena = new PopulationDisplay();
        controlPanel.setPopulationDisplay(arena);
        soap = new SoapMod(arena, controller);

        SplitPane rightColumn = new SplitPane(createLivePanel(), createInspectorTabs());
        rightColumn.setOrientation(Orientation.VERTICAL);
        rightColumn.setDividerPositions(0.5);
        SplitPane mainSplit = new SplitPane(createArenaPanel(), rightColumn);
        mainSplit.setDividerPositions(0.72);

        VBox top = new VBox(header);
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));
        root.setTop(top);
        root.setCenter(mainSplit);
        root.setBottom(controlPanel.getLiveControlBar());

        scene = new Scene(root, 1100, 650);
        scene.getStylesheets().add(DEFAULT_THEME);
        installShortcuts(controlPanel);

        lineageWindow = new LineageTreeWindow(scene);
        resultsWindow = new RunResultsWindow(scene, runStatistics::summarize);
        AppMenu menu = new AppMenu(scene, controller, repository, controlPanel, eventLog, lineageWindow,
            theme -> scene.getStylesheets().setAll(theme), resultsWindow::show, arena, soap);
        controlPanel.setOnStop(() -> {
            RunSummary summary = runStatistics.summarize();
            return summary == null ? () -> { }
                : () -> RunSummaryDialog.show(scene, "Run stopped",
                    "Stopped at tick " + summary.ticks() + ". The run has been saved.", summary);
        });
        runStatistics.setOnEnd(end -> Platform.runLater(() -> {
            controlPanel.pause();
            showResults("Run finished", end.message());
        }));
        top.getChildren().add(0, menu.build());

        leaderboard.setOnSpeciesSelected((id, count) -> {
            details.show(id, count);
            inspectorTabs.getSelectionModel().select(1);
        });
        for (SimulationListener listener : new SimulationListener[] {
            header, arena, chart, leaderboard, details, eventLog, lineageWindow, runStatistics}) {
            controller.addListener(listener);
        }

        primaryStage.setTitle("Replicator Battle");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    @Override
    public void stop() {
        if (controller == null) {
            return; // closed during the splash, before the main window was built
        }
        soap.stop();
        controller.stop();
        arena.stopAnimation();
        chart.stopAnimation();
        leaderboard.stopAnimation();
        eventLog.stopAnimation();
        lineageWindow.close();
        resultsWindow.close();
        repository.close();
    }

    private void showResults(String title, String reason) {
        RunSummary summary = runStatistics.summarize();
        if (summary == null) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION, "Nothing has run yet.");
            alert.initOwner(scene.getWindow());
            alert.getDialogPane().getStylesheets().setAll(scene.getStylesheets());
            alert.showAndWait();
            return;
        }
        RunSummaryDialog.show(scene, title, reason, summary);
    }

    private void restoreLastConfig() {
        try {
            ConfigSnapshot last = repository.loadLastConfig();
            if (last != null) {
                SimulationConfig.getInstance().applyMap(last.getValues());
            }
        } catch (IllegalStateException e) {
            e.printStackTrace(); // unreadable database: carry on with the defaults
        }
    }

    // Space / S / R drive the run; ignored while typing in a field or using a dropdown.
    private void installShortcuts(ControlPanel controlPanel) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getTarget() instanceof TextInputControl || e.getTarget() instanceof ComboBoxBase
                || e.isControlDown() || e.isAltDown() || e.isMetaDown()) {
                return;
            }
            switch (e.getCode()) {
                case SPACE -> controlPanel.togglePlayPause();
                case S -> controlPanel.step();
                case R -> controlPanel.reset();
                default -> {
                    return;
                }
            }
            e.consume();
        });
    }

    private Node createArenaPanel() {
        VBox box = panel("Arena", arena);
        VBox.setVgrow(arena, Priority.ALWAYS);
        return box;
    }

    private Node createLivePanel() {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Tick");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Population");
        chart = new PopulationChartView(xAxis, yAxis);
        leaderboard = new SpeciesLeaderboard();

        ScrollPane leaderboardScroll = new ScrollPane(leaderboard);
        leaderboardScroll.setFitToWidth(true);
        leaderboardScroll.setMinHeight(110);
        leaderboardScroll.setPrefHeight(150);
        leaderboardScroll.setMaxHeight(180);
        leaderboardScroll.getStyleClass().add("leaderboard-scroll");

        VBox box = panel("Leaderboard", leaderboardScroll);
        Label statistics = new Label("Statistics");
        statistics.getStyleClass().add("panel-title");
        box.getChildren().addAll(statistics, chart);
        VBox.setVgrow(chart, Priority.ALWAYS);
        return box;
    }

    private Node createInspectorTabs() {
        details = new SpeciesDetailsPanel();
        eventLog = new EventLogPanel();

        ScrollPane detailsScroll = new ScrollPane(details);
        detailsScroll.setFitToWidth(true);
        detailsScroll.getStyleClass().add("leaderboard-scroll");

        Tab logTab = new Tab("Event log", eventLog);
        Tab detailsTab = new Tab("Species details", detailsScroll);
        logTab.setClosable(false);
        detailsTab.setClosable(false);

        inspectorTabs = new TabPane(logTab, detailsTab);
        inspectorTabs.getStyleClass().add("panel");
        inspectorTabs.setPadding(new Insets(6));
        return inspectorTabs;
    }

    private static VBox panel(String title, Node content) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("panel-title");
        VBox box = new VBox(10, titleLabel, content);
        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(10));
        box.getStyleClass().add("panel");
        return box;
    }

    /**
     * Launches the application.
     *
     * @param args the command-line arguments, which are not used
     */
    public static void main(String[] args) {
        launch(args);
    }
}
