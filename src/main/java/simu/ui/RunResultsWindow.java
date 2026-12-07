package simu.ui;

import java.util.function.Supplier;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/** A live, non-modal results window: the winner so far, refreshed every second while it is open. */
final class RunResultsWindow {

    private static final String HEADING = "The run so far. This window updates while the simulation runs.";

    private final Supplier<RunSummary> summary;
    private final ScrollPane scroll = new ScrollPane();
    private final Stage stage = new Stage();
    private final Timeline refresher;

    RunResultsWindow(Scene owner, Supplier<RunSummary> summary) {
        this.summary = summary;
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("leaderboard-scroll");

        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox root = new VBox(scroll);
        root.getStyleClass().add("panel");
        Scene scene = new Scene(root, 760, 720);
        Bindings.bindContent(scene.getStylesheets(), owner.getStylesheets());
        stage.setTitle("Run results");
        stage.setScene(scene);

        refresher = new Timeline(new KeyFrame(Duration.seconds(1), e -> refresh()));
        refresher.setCycleCount(Timeline.INDEFINITE);
        stage.setOnHidden(e -> refresher.stop());
    }

    void show() {
        refresh();
        refresher.play();
        stage.show();
        stage.toFront();
    }

    void close() {
        stage.close();
    }

    private void refresh() {
        RunSummary current = summary.get();
        double scrolled = scroll.getVvalue();
        if (current == null) {
            Label nothing = new Label("Nothing has run yet.");
            nothing.setPadding(new Insets(14));
            scroll.setContent(nothing);
            return;
        }
        scroll.setContent(RunSummaryDialog.content(HEADING, current));
        scroll.setVvalue(scrolled);
    }
}
