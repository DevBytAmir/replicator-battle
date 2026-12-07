package simu.ui;

import javafx.application.Application;
import javafx.stage.Stage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.chart.NumberAxis;
import simu.data.ConfigSnapshot;
import simu.data.SimulationRepository;
import simu.model.SimulationConfig;
import simu.model.MyEngine;
import simu.framework.Trace;
import simu.data.SqliteSimulationRepository;

import java.util.HashMap;
import java.util.Map;


/**
 * JavaFX entry point.
 *
 * See issue #23.
 */
public class SimulatorApp extends Application {

    private PopulationChartView chartView;
    private VoidView voidView;
    private SimulationController controller;
    private Label generationLabel;
    private Label supplyLabel;
    private final Map<Integer, Integer> liveCounts = new HashMap<>();
    private static final int SUPPLY_CAPACITY = 100; //can be changed to a different value if needed
    private SqliteSimulationRepository repository;

    @Override
    public void start(Stage primaryStage) {

        repository = new SqliteSimulationRepository("replicator-battle.db"); // Initialize database repo

        Trace.setTraceLevel(Trace.Level.INFO);
        SimulationRepository repo = repository;

        try {
            ConfigSnapshot last = repo.loadLastConfig();
            if (last != null) {
                SimulationConfig.getInstance().applyMap(last.getValues());
            }
        } catch (Exception e) {
            e.printStackTrace(); // first run or unreadable file: keep the defaults
        }

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        root.setTop(createHeader());
        root.setLeft(createVoidSlicePanel());
        PopulationDisplay populationDisplay = new PopulationDisplay();
        root.setCenter(populationDisplay);
        root.setRight(createStatisticsPanel());

        controller = new SimulationController(new MyEngine(), repo);
        controller.addListener(chartView);
        controller.addListener(voidView);
        controller.addListener(populationDisplay);
        controller.addListener(snapshot -> updateHeader(snapshot));

        ControlPanel controlPanel = new ControlPanel(controller);
        controlPanel.setPopulationDisplay(populationDisplay);
        root.setBottom(controlPanel);

        BorderPane.setMargin(root.getLeft(), new Insets(0, 10, 0, 0));
        BorderPane.setMargin(root.getRight(), new Insets(0, 0, 0, 10));

        primaryStage.setOnCloseRequest(event -> {
            controller.stop();
            populationDisplay.stopAnimation();
            chartView.stopAnimation();
            voidView.stopAnimation();
        });

        Scene scene = new Scene(root, 1000, 600);
        scene.getStylesheets().add("style.css");

        primaryStage.setTitle("Replicator Battle");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private Node createHeader() {
        generationLabel = new Label("Generation 0 - 00:00");
        supplyLabel = new Label("Supply 0/" + SUPPLY_CAPACITY);

        generationLabel.getStyleClass().add("header-label");
        supplyLabel.getStyleClass().add("header-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(generationLabel, spacer, supplyLabel);
        header.setPadding(new Insets(0, 0, 5, 0));

        return header;
    }

    private Node createPlaceholder(String title,
                                   double width,
                                   double height) {

        VBox box = new VBox(new Label(title));
        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(10));
        box.getStyleClass().add("panel");

        Label titleLabel = (Label) box.getChildren().get(0);
        titleLabel.getStyleClass().add("panel-title");

        if (width > 0) {
            box.setPrefWidth(width);
        }

        return box;
    }

    // Statistics panel
    private Node createStatisticsPanel() {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Time");

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Population");

        chartView = new PopulationChartView(xAxis, yAxis);

        VBox box = new VBox(new Label("Statistics"), chartView);
        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(10));
        box.setSpacing(10);
        box.setPrefWidth(220);
        box.getStyleClass().add("panel");

        Label titleLabel = (Label) box.getChildren().get(0);
        titleLabel.getStyleClass().add("panel-title");

        VBox.setVgrow(chartView, Priority.ALWAYS);

        return box;
    }
    private Node createVoidSlicePanel() {

        voidView = new VoidView();

        VBox box = new VBox(new Label("Slice of the Void"), voidView);

        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(10));
        box.setSpacing(10);
        box.setPrefWidth(220);

        box.getStyleClass().add("panel");

        Label titleLabel = (Label) box.getChildren().get(0);
        titleLabel.getStyleClass().add("panel-title");

        VBox.setVgrow(voidView, Priority.ALWAYS);

        return box;
    }

    private void updateHeader(SimulationSnapshot snapshot) {

        liveCounts.put(snapshot.getSpeciesId(), snapshot.getLiveCount());

        int supply = 0;
        for (int count : liveCounts.values()) {
            supply += count;
        }

        double time = snapshot.getSimulatedTime();

        int generation = (int) (
            time / SimulationConfig.getInstance().getTickInterval()
        );

        int minutes = (int) (time / 60);
        int seconds = (int) (time % 60);

        int finalSupply = supply;

        javafx.application.Platform.runLater(() -> {
            generationLabel.setText(
                String.format(
                    "Generation %d - %02d:%02d",
                    generation, minutes, seconds
                )
            );

            supplyLabel.setText(
                "Supply " + finalSupply + "/" + SUPPLY_CAPACITY
            );
        });
    }

    @Override
    public void stop() {
        if (repository != null) {
            repository.close();
        }
    }


    public static void main(String[] args) {
        launch(args);
    }
}
