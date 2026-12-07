package simu.ui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;
import simu.model.LineageRegistry;
import simu.model.SpeciesStats;

/**
 * A separate window showing every species as a tree of who mutated from whom, with its color and
 * live population (or "extinct"). Rebuilds once a second while open.
 */
public class LineageTreeWindow implements SimulationListener {

    private final TreeView<Integer> tree = new TreeView<>();
    private final Label summary = new Label();
    private final Stage stage = new Stage();
    private final Timeline refresher;
    private Map<Integer, SpeciesStats> live = Map.of();
    private boolean revealLiving = true;

    /**
     * Creates the window, owned by the main window and styled like it.
     *
     * @param owner the main scene, whose stylesheets the window shares
     */
    public LineageTreeWindow(Scene owner) {
        tree.setCellFactory(v -> new SpeciesCell());
        VBox.setVgrow(tree, Priority.ALWAYS);
        summary.getStyleClass().add("field-label");

        Button reveal = new Button("Show living species");
        reveal.getStyleClass().add("preset-button");
        reveal.setOnAction(e -> {
            revealLiving = true;
            refresh();
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        VBox root = new VBox(8, new HBox(8, summary, spacer, reveal), tree);
        root.setPadding(new Insets(10));
        root.getStyleClass().add("panel");

        Scene scene = new Scene(root, 420, 560);
        Bindings.bindContent(scene.getStylesheets(), owner.getStylesheets());
        stage.setTitle("Lineage tree");
        stage.setScene(scene);

        refresher = new Timeline(new KeyFrame(Duration.seconds(1), e -> refresh()));
        refresher.setCycleCount(Timeline.INDEFINITE);
        stage.setOnHidden(e -> refresher.stop());
    }

    /**
     * Refreshes the tree, shows the window and brings it to the front.
     */
    public void show() {
        refresh();
        refresher.play();
        stage.show();
        stage.toFront();
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
    }

    @Override
    public void onSpeciesStats(Map<Integer, SpeciesStats> stats) {
        live = stats;
    }

    @Override
    public void onReset() {
        live = Map.of();
        if (stage.isShowing()) {
            refresh();
        }
    }

    /**
     * Closes the window.
     */
    public void close() {
        stage.close();
    }

    private void refresh() {
        Map<Integer, Integer> lineage = LineageRegistry.getInstance().getLineageMap();

        Map<Integer, List<Integer>> children = LineageChildren.of(lineage);

        Set<Integer> expanded = new HashSet<>();
        collectExpanded(tree.getRoot(), expanded);
        if (revealLiving) {
            revealLiving = false;
            live.keySet().forEach(id -> addAncestors(lineage, id, expanded));
        }

        TreeItem<Integer> root = new TreeItem<>(0);
        root.setExpanded(true);
        Deque<TreeItem<Integer>> work = new ArrayDeque<>();
        work.add(root);
        while (!work.isEmpty()) {
            TreeItem<Integer> item = work.poll();
            for (int kid : children.getOrDefault(item.getValue(), List.of())) {
                TreeItem<Integer> child = new TreeItem<>(kid);
                child.setExpanded(expanded.contains(kid));
                item.getChildren().add(child);
                work.add(child);
            }
        }
        tree.setRoot(root);
        summary.setText(lineage.size() + " species ever, " + live.size() + " alive");
    }

    private static void addAncestors(Map<Integer, Integer> lineage, int species, Set<Integer> out) {
        for (int parent = lineage.getOrDefault(species, -1); parent >= 0; parent = lineage.getOrDefault(parent, -1)) {
            out.add(parent);
        }
    }

    private static void collectExpanded(TreeItem<Integer> start, Set<Integer> out) {
        if (start == null) {
            return;
        }
        Deque<TreeItem<Integer>> work = new ArrayDeque<>();
        work.add(start);
        while (!work.isEmpty()) {
            TreeItem<Integer> item = work.poll();
            if (item.isExpanded()) {
                out.add(item.getValue());
                work.addAll(item.getChildren());
            }
        }
    }

    private final class SpeciesCell extends TreeCell<Integer> {
        @Override
        protected void updateItem(Integer id, boolean empty) {
            super.updateItem(id, empty);
            if (empty || id == null) {
                setGraphic(null);
                return;
            }
            SpeciesStats stats = live.get(id);
            Label text = new Label("Species " + id + (stats == null ? "  -  extinct" : "  -  " + stats.count() + " alive"));
            text.getStyleClass().add(stats == null ? "leaderboard-empty" : "leaderboard-name");
            HBox row = new HBox(8, new Circle(5, UiHelpers.speciesColor(id)), text);
            row.setAlignment(Pos.CENTER_LEFT);
            setGraphic(row);
        }
    }
}
