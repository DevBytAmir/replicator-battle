
package simu.ui;

import javafx.application.Application;
import javafx.stage.Stage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.chart.NumberAxis;
import simu.data.ConfigSnapshot;
import simu.data.SimulationRepository;
import simu.data.TestRepository;
import simu.model.SimulationConfig;
import simu.model.MyEngine;
import simu.framework.Trace;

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
    private final java.util.Map<Integer, Integer> liveCounts = new java.util.HashMap<>();
    private static final int SUPPLY_CAPACITY = 100; //can be changed to a different value if needed

    @Override
    public void start(Stage primaryStage) {

        Trace.setTraceLevel(Trace.Level.INFO);
        SimulationRepository repo = new TestRepository(); // later to change:new SqliteSimulationRepository("db name")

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
        root.setCenter(createPlaceholder("Arena", 0, 0));
        root.setRight(createStatisticsPanel());
        root.setBottom(createControls());

        controller = new SimulationController(new MyEngine(), repo);
        controller.addListener(chartView);
        controller.addListener(voidView);
        controller.addListener(snapshot -> updateHeader(snapshot));

        BorderPane.setMargin(root.getLeft(), new Insets(0, 10, 0, 0));
        BorderPane.setMargin(root.getRight(), new Insets(0, 0, 0, 10));

        primaryStage.setOnCloseRequest(event -> controller.stop());

        Scene scene = new Scene(root, 1000, 600);
        scene.getStylesheets().add("style.css");

        primaryStage.setTitle("Replicator Battle");
        primaryStage.setScene(scene);
        primaryStage.show();
        primaryStage.setOnCloseRequest(event -> controller.stop());

        // dev only: press F5 to reload the stylesheet, similar to just running it normally
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.F5) {
                String css = new java.io.File("src/main/resources/style.css").toURI().toString()
                    + "?" + System.currentTimeMillis();
                scene.getStylesheets().clear();
                scene.getStylesheets().add(css);
            }
        });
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

    private Node createControls() {
        Button start = new Button("Start");
        Button pause = new Button("Pause");
        Button stop = new Button("Stop");
        Button fastForward = new Button("Fast-forward");

        start.setOnAction(e -> controller.start());
        pause.setOnAction(e -> controller.pause());
        stop.setOnAction(e -> controller.stop());
        fastForward.setOnAction(e -> controller.fastForward());

        HBox controls = new HBox(
            start, pause, stop, fastForward
        );

        controls.setSpacing(10);
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(10, 0, 0, 0));

        HBox.setHgrow(start, Priority.ALWAYS);
        HBox.setHgrow(pause, Priority.ALWAYS);
        HBox.setHgrow(stop, Priority.ALWAYS);
        HBox.setHgrow(fastForward, Priority.ALWAYS);

        return controls;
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

        VBox.setVgrow(voidView, Priority.ALWAYS);;

        return box;
    }

    private void updateHeader(SimulationSnapshot snapshot) {
        liveCounts.put(snapshot.getSpeciesId(), snapshot.getLiveCount());

        int supply = 0;
        for (int count : liveCounts.values()) {
            supply += count;
        }

        double time = snapshot.getSimulatedTime();
        int generation = (int) (time / SimulationConfig.getInstance().getTickInterval());
        int minutes = (int) (time / 60);
        int seconds = (int) (time % 60);

        generationLabel.setText(String.format("Generation %d - %02d:%02d", generation, minutes, seconds));
        supplyLabel.setText("Supply " + supply + "/" + SUPPLY_CAPACITY);
    }


    public static void main(String[] args) {
        launch(args);
    }
}
