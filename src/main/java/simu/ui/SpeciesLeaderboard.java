package simu.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

/**
 * Live species ranked by population, with a trend arrow against the previous update. Pressing a
 * row selects that species.
 *
 * Updates are applied at most about 8 times a second. Rows are reused between updates: rebuilding
 * them under the cursor meant the press and release of a click landed on different nodes.
 */
public class SpeciesLeaderboard extends VBox implements SimulationListener {

    private static final long REFRESH_NANOS = 120_000_000L;

    private final Map<Integer, Integer> pendingCounts = new HashMap<>();
    private final Map<Integer, Integer> liveCounts = new HashMap<>();
    private final Map<Integer, Integer> previousCounts = new HashMap<>();
    private final Map<Integer, Row> rows = new HashMap<>();
    private final AnimationTimer animationTimer;
    private boolean dirty = false;
    private long lastRefresh = 0;
    private int selectedId = -1;
    private BiConsumer<Integer, Integer> onSpeciesSelected = (id, count) -> { };

    /**
     * Creates an empty leaderboard.
     */
    public SpeciesLeaderboard() {
        setSpacing(6);
        setPadding(new Insets(4, 0, 4, 0));

        animationTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (dirty && now - lastRefresh >= REFRESH_NANOS) {
                    lastRefresh = now;
                    dirty = false;
                    applyPending();
                    refresh();
                }
            }
        };
        animationTimer.start();
    }

    /**
     * Called with (speciesId, currentCount) when a row is pressed.
     *
     * @param onSpeciesSelected called with the species id and its current count
     */
    public void setOnSpeciesSelected(BiConsumer<Integer, Integer> onSpeciesSelected) {
        this.onSpeciesSelected = onSpeciesSelected;
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
        pendingCounts.put(snapshot.getSpeciesId(), snapshot.getLiveCount());
        dirty = true;
    }

    @Override
    public void onReset() {
        pendingCounts.clear();
        liveCounts.clear();
        previousCounts.clear();
        rows.clear();
        selectedId = -1;
        refresh();
    }

    /**
     * Stops the refresh timer. Call when the application closes.
     */
    public void stopAnimation() {
        animationTimer.stop();
    }

    private void applyPending() {
        pendingCounts.forEach((speciesId, count) -> {
            if (count <= 0) {
                liveCounts.remove(speciesId);
                previousCounts.remove(speciesId);
            } else {
                previousCounts.put(speciesId, liveCounts.getOrDefault(speciesId, count));
                liveCounts.put(speciesId, count);
            }
        });
        pendingCounts.clear();
    }

    private void refresh() {
        List<Integer> ranked = new ArrayList<>(liveCounts.keySet());
        ranked.sort(Comparator.comparingInt((Integer id) -> liveCounts.get(id)).reversed());

        rows.keySet().removeIf(id -> !liveCounts.containsKey(id));

        List<Node> ordered = new ArrayList<>();
        for (int speciesId : ranked) {
            Row row = rows.computeIfAbsent(speciesId, Row::new);
            row.update(liveCounts.get(speciesId), previousCounts.get(speciesId), speciesId == selectedId);
            ordered.add(row.root);
        }
        if (ordered.isEmpty()) {
            Label empty = new Label("No live species yet");
            empty.getStyleClass().add("leaderboard-empty");
            ordered.add(empty);
        }
        if (!ordered.equals(getChildren())) {
            getChildren().setAll(ordered);
        }
    }

    private final class Row {
        private final HBox root;
        private final Label trend = new Label();
        private final Label countLabel = new Label();
        private int count;

        Row(int speciesId) {
            Label name = new Label("Species " + speciesId);
            name.getStyleClass().add("leaderboard-name");
            countLabel.getStyleClass().add("leaderboard-count");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            root = new HBox(8, new Circle(5, UiHelpers.speciesColor(speciesId)), name, spacer, trend, countLabel);
            root.setAlignment(Pos.CENTER_LEFT);
            root.getStyleClass().add("leaderboard-row");
            root.setCursor(Cursor.HAND);
            root.setOnMousePressed(e -> {
                selectedId = speciesId;
                onSpeciesSelected.accept(speciesId, count);
                refresh();
            });
        }

        void update(int newCount, int previous, boolean selected) {
            count = newCount;
            trend.setText(newCount > previous ? "▲" : newCount < previous ? "▼" : "–");
            trend.getStyleClass().removeAll("trend-up", "trend-down");
            trend.getStyleClass().add(newCount >= previous ? "trend-up" : "trend-down");
            countLabel.setText(String.valueOf(newCount));
            root.getStyleClass().remove("leaderboard-selected");
            if (selected) {
                root.getStyleClass().add("leaderboard-selected");
            }
        }
    }
}
