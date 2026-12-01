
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
import simu.data.TestRepository;
import simu.model.SimulationConfig;

import simu.model.MyEngine;

/**
 * JavaFX entry point.
 *
 * See issue #23.
 */
public class SimulatorApp extends Application {

    private PopulationChartView chartView;
    private VoidView voidView;
    private SimulationController controller;

    @Override
    public void start(Stage primaryStage) {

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
        // Config, engine and controller are wired here; the control panel drives them.
        MyEngine engine = new MyEngine();
        SimulationController controller = new SimulationController(engine);
        root.setBottom(new ControlPanel(controller));

        BorderPane.setMargin(root.getLeft(), new Insets(0, 10, 0, 0));
        BorderPane.setMargin(root.getRight(), new Insets(0, 0, 0, 10));

        primaryStage.setOnCloseRequest(event -> controller.stop());

        Scene scene = new Scene(root, 1000, 600);
        scene.getStylesheets().add("style.css");

        primaryStage.setTitle("Replicator Battle");
        primaryStage.setScene(scene);
        primaryStage.show();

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
        Label generation = new Label("Generation 0 - 00:00");
        Label supply = new Label("Supply 0/100");

        generation.getStyleClass().add("header-label");
        supply.getStyleClass().add("header-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(generation, spacer, supply);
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

        PopulationChartView chart =
            new PopulationChartView(xAxis, yAxis);

        VBox box = new VBox(new Label("Statistics"), chart);
        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(10));
        box.setSpacing(10);
        box.setPrefWidth(220);
        box.getStyleClass().add("panel");

        Label titleLabel = (Label) box.getChildren().get(0);
        titleLabel.getStyleClass().add("panel-title");

        VBox.setVgrow(chart, Priority.ALWAYS);

        return box;
    }
    private Node createVoidSlicePanel() {

        VoidView voidSlice = new VoidView();

        VBox box = new VBox(
            new Label("Slice of the Void"),
            voidSlice
        );

        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(10));
        box.setSpacing(10);
        box.setPrefWidth(220);

        box.getStyleClass().add("panel");

        Label titleLabel = (Label) box.getChildren().get(0);
        titleLabel.getStyleClass().add("panel-title");

        VBox.setVgrow(voidSlice, Priority.ALWAYS);

        return box;
    }


    public static void main(String[] args) {
        launch(args);
    }
}
