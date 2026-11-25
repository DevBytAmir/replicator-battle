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

/**
 * JavaFX entry point.
 *
 * See issue #23.
 */
public class SimulatorApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        root.setTop(createHeader());
        root.setLeft(createPlaceholder("Top Species", 220, 0)); // to be changed
        root.setCenter(createPlaceholder("Arena", 0, 0)); // to be changed
        root.setRight(createPlaceholder("Statistics", 220, 0)); // to be changed
        root.setBottom(createControls());

        BorderPane.setMargin(root.getLeft(), new Insets(0, 10, 0, 0));
        BorderPane.setMargin(root.getRight(), new Insets(0, 0, 0, 10));

        Scene scene = new Scene(root, 1000, 600);
        scene.getStylesheets().add("style.css");

        primaryStage.setTitle("Replicator Battle");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private Node createHeader() { // Node instead of specifically Hbox for easier future change
        Label generation = new Label("Generation 0 - 00:00"); // to be changed
        Label supply = new Label("Supply 0/100"); // to be changed

        generation.getStyleClass().add("header-label");
        supply.getStyleClass().add("header-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(generation, spacer, supply);
        header.setPadding(new Insets(0, 0, 5, 0));
        return header;
    }

    private Node createControls() {
        Button start = new Button("Start");
        Button pause = new Button("Pause");
        Button stop = new Button("Stop");
        Button fastForward = new Button("Fast-forward");

        HBox controls = new HBox();
        controls.setSpacing(10);
        controls.getChildren().add(start);
        controls.getChildren().add(pause);
        controls.getChildren().add(stop);
        controls.getChildren().add(fastForward);
        controls.setAlignment(Pos.CENTER);

        controls.setPadding(new Insets(10, 0, 0, 0));

        HBox.setHgrow(start, Priority.ALWAYS);
        HBox.setHgrow(pause, Priority.ALWAYS);
        HBox.setHgrow(stop, Priority.ALWAYS);
        HBox.setHgrow(fastForward, Priority.ALWAYS);

        return controls;
    }

    private Node createPlaceholder(String title, double width, double height) {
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


    public static void main(String[] args) {
        launch(args);
    }
}
