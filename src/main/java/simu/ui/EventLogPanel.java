package simu.ui;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.function.Predicate;

import javafx.animation.AnimationTimer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import simu.data.CsvExport;
import simu.model.SimulationConfig;
import simu.model.SimulationEvent;
import simu.model.SimulationEvent.Type;

/**
 * Log of kills, natural deaths, mutations and extinctions, newest at the bottom, filterable by
 * event type and species id. Only the latest {@value #MAX_EVENTS} events are kept, and incoming
 * events are added in batches once per frame so a busy simulation can't flood the UI.
 */
public class EventLogPanel extends VBox implements SimulationListener {

    private static final int MAX_EVENTS = 2000;
    private static final int MAX_PER_FRAME = 300;

    private final ObservableList<SimulationEvent> all = FXCollections.observableArrayList();
    private final FilteredList<SimulationEvent> visible = new FilteredList<>(all, e -> true);
    private final ListView<SimulationEvent> list = new ListView<>(visible);
    private final Queue<SimulationEvent> incoming = new ArrayDeque<>();
    private final Map<Type, CheckBox> typeFilters = new EnumMap<>(Type.class);
    private final TextField speciesFilter = new TextField();
    private final CheckBox follow = new CheckBox("Follow");
    private final Label countLabel = new Label();
    private final AnimationTimer timer;

    /**
     * Creates an empty event log with every filter on.
     */
    public EventLogPanel() {
        setSpacing(6);
        setPadding(new Insets(2, 0, 0, 0));

        FlowPane filters = new FlowPane(10, 4);
        addFilter(filters, Type.KILL, "Kills", "A species killed another in the Arena.");
        addFilter(filters, Type.CULL, "Culls", "Removed for exceeding the carrying capacity (culling ceiling modes).");
        addFilter(filters, Type.WIPE, "Wipes", "Removed by soap.");
        addFilter(filters, Type.DEATH, "Deaths", "Natural deaths (the death-rate roll), not combat.");
        addFilter(filters, Type.MUTATION, "Mutations", "A new species was created from a parent species.");
        addFilter(filters, Type.EXTINCTION, "Extinctions", "A species lost its last replicator.");

        speciesFilter.setPromptText("Filter: species #");
        speciesFilter.setPrefColumnCount(9);
        speciesFilter.textProperty().addListener((obs, was, now) -> updateFilter());
        follow.setSelected(true);

        Button clear = new Button("Clear");
        clear.getStyleClass().add("preset-button");
        clear.setOnAction(e -> clear());
        Button export = new Button("Export CSV");
        export.getStyleClass().add("preset-button");
        export.setOnAction(e -> LogExport.chooseAndWrite(getScene().getWindow(), "event-log.csv", this::writeCsv));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox tools = new HBox(8, speciesFilter, follow, spacer, countLabel, clear, export);
        tools.setAlignment(Pos.CENTER_LEFT);

        list.setPlaceholder(new Label("Nothing has happened yet"));
        list.setCellFactory(v -> new EventCell());
        VBox.setVgrow(list, Priority.ALWAYS);
        getChildren().addAll(filters, tools, list);

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                drain();
            }
        };
        timer.start();
        updateCount();
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
    }

    @Override
    public void onEvent(SimulationEvent event) {
        incoming.add(event);
    }

    @Override
    public void onReset() {
        clear();
    }

    /**
     * Stops the refresh timer. Call when the window closes.
     */
    public void stopAnimation() {
        timer.stop();
    }

    /** Writes the events currently shown (after filtering) as CSV. */
    void writeCsv(Path path) throws IOException {
        CsvExport.writeEvents(path, new ArrayList<>(visible), SimulationConfig.getInstance().getTickInterval());
    }

    private void addFilter(FlowPane row, Type type, String label, String help) {
        CheckBox box = new CheckBox(label);
        box.setSelected(true);
        box.setTooltip(new Tooltip(help));
        box.setOnAction(e -> updateFilter());
        typeFilters.put(type, box);
        row.getChildren().add(box);
    }

    private void updateFilter() {
        Predicate<SimulationEvent> bySpecies = speciesPredicate(speciesFilter.getText().trim());
        visible.setPredicate(e -> typeFilters.get(e.type()).isSelected() && bySpecies.test(e));
        updateCount();
    }

    // An empty box shows everything; text that isn't a number shows nothing, so a typo is visible.
    private static Predicate<SimulationEvent> speciesPredicate(String text) {
        if (text.isEmpty()) {
            return e -> true;
        }
        try {
            int id = Integer.parseInt(text);
            return e -> e.speciesId() == id || e.otherSpeciesId() == id;
        } catch (NumberFormatException ex) {
            return e -> false;
        }
    }

    private void drain() {
        List<SimulationEvent> batch = new ArrayList<>();
        while (batch.size() < MAX_PER_FRAME && !incoming.isEmpty()) {
            batch.add(incoming.poll());
        }
        if (batch.isEmpty()) {
            return;
        }
        all.addAll(batch);
        if (all.size() > MAX_EVENTS) {
            all.remove(0, all.size() - MAX_EVENTS);
        }
        updateCount();
        if (follow.isSelected() && !visible.isEmpty()) {
            list.scrollTo(visible.size() - 1);
        }
    }

    private void updateCount() {
        countLabel.setText(visible.size() + " / " + all.size());
    }

    private void clear() {
        incoming.clear();
        all.clear();
        updateCount();
    }

    // One row of nodes per cell, reused for every event it shows: building new nodes on each update made the
    // log expensive to scroll, since every new node is matched against the whole stylesheet.
    private static final class EventCell extends ListCell<SimulationEvent> {
        private final Label time = new Label();
        private final Circle dot = new Circle(5);
        private final Label text = new Label();
        private final HBox row = new HBox(8, time, dot, text);
        private String typeClass = "";

        EventCell() {
            time.getStyleClass().add("field-label");
            time.setMinWidth(64);
            row.setAlignment(Pos.CENTER_LEFT);
        }

        @Override
        protected void updateItem(SimulationEvent e, boolean empty) {
            super.updateItem(e, empty);
            if (empty || e == null) {
                setGraphic(null);
                return;
            }
            time.setText("tick " + Ticks.of(e.time()));
            dot.setFill(UiHelpers.speciesColor(e.speciesId()));
            text.setText(EventText.describe(e));
            String next = "event-" + e.type().name().toLowerCase(Locale.ROOT);
            if (!next.equals(typeClass)) {
                text.getStyleClass().remove(typeClass);
                text.getStyleClass().add(next);
                typeClass = next;
            }
            setGraphic(row);
        }
    }
}
