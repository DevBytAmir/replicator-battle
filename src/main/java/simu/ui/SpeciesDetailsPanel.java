package simu.ui;

import java.util.HashMap;
import java.util.Map;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import simu.model.SimulationEvent;
import simu.model.SpeciesStats;

/**
 * Docked panel for the species last clicked in the leaderboard: live population, ancestry, the
 * average of each trait across its living members (updated every slice), and a running tally of
 * its kills, lost fights, natural deaths and offspring species.
 *
 * Traits are averages because stats live on each individual replicator: a mutation changes one
 * individual, so a species' members can differ slightly after it has been cloned and mutated.
 */
public class SpeciesDetailsPanel extends VBox implements SimulationListener {

    private static final int KILLS = 0;
    private static final int LOST = 1;
    private static final int NATURAL = 2;
    private static final int OFFSPRING = 3;

    private final Label placeholder = new Label("Click a species in the leaderboard to inspect it");
    private final Label title = new Label();
    private final Circle swatch = new Circle(7);
    private final Label status = new Label();
    private final Label ancestry = new Label();
    private final GridPane grid = new GridPane();
    private final Map<String, Label> values = new HashMap<>();
    private final VBox content = new VBox(8);

    private final Map<Integer, int[]> tallies = new HashMap<>();
    private Map<Integer, SpeciesStats> latest = Map.of();
    private SpeciesStats lastKnown;
    private int selected = -1;

    /**
     * Creates the panel, which asks for a species to be picked until one is.
     */
    public SpeciesDetailsPanel() {
        setSpacing(6);
        setPadding(new Insets(4, 0, 4, 0));
        placeholder.getStyleClass().add("leaderboard-empty");

        title.getStyleClass().add("leaderboard-name");
        ancestry.setWrapText(true);
        grid.setHgap(14);
        grid.setVgap(4);

        String[][] rows = {
            {"population", "Population"}, {"attack", "Attack (avg)"}, {"defense", "Defense (avg)"},
            {"hp", "HP (avg)"}, {"repro", "Reproduction % (avg)"}, {"mutation", "Mutation % (avg)"},
            {"death", "Death % (avg)"}, {"generation", "Generation (avg)"},
            {"kills", "Arena kills"}, {"lost", "Killed or culled"}, {"natural", "Natural deaths"},
            {"offspring", "Species mutated from it"}
        };
        int r = 0;
        for (String[] row : rows) {
            Label name = new Label(row[1]);
            name.getStyleClass().add("field-label");
            Label value = new Label("-");
            value.getStyleClass().add("leaderboard-count");
            values.put(row[0], value);
            grid.addRow(r++, name, value);
        }

        HBox header = new HBox(8, swatch, title, status);
        header.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().addAll(header, ancestry, grid);
        getChildren().add(placeholder);
    }

    /**
     * Shows a species.
     *
     * @param speciesId the species to show
     * @param currentCount how many of its replicators are alive now
     */
    public void show(int speciesId, int currentCount) {
        selected = speciesId;
        lastKnown = latest.get(speciesId);
        getChildren().setAll(content);
        refresh(currentCount);
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
    }

    @Override
    public void onSpeciesStats(Map<Integer, SpeciesStats> stats) {
        latest = stats;
        if (selected >= 0) {
            SpeciesStats s = stats.get(selected);
            if (s != null) {
                lastKnown = s;
            }
            refresh(s == null ? 0 : s.count());
        }
    }

    @Override
    public void onEvent(SimulationEvent e) {
        switch (e.type()) {
            case KILL -> {
                tally(e.speciesId())[KILLS]++;
                tally(e.otherSpeciesId())[LOST]++;
            }
            case CULL, WIPE -> tally(e.speciesId())[LOST]++;
            case DEATH -> tally(e.speciesId())[NATURAL]++;
            case MUTATION -> tally(e.otherSpeciesId())[OFFSPRING]++;
            case EXTINCTION -> { }
        }
    }

    @Override
    public void onReset() {
        tallies.clear();
        latest = Map.of();
        lastKnown = null;
        selected = -1;
        getChildren().setAll(placeholder);
    }

    private int[] tally(int speciesId) {
        return tallies.computeIfAbsent(speciesId, id -> new int[4]);
    }

    private void refresh(int count) {
        title.setText("Species " + selected);
        swatch.setFill(UiHelpers.speciesColor(selected));
        status.setText(count > 0 ? "alive" : "extinct");
        status.getStyleClass().removeAll("trend-up", "trend-down");
        status.getStyleClass().add(count > 0 ? "trend-up" : "trend-down");
        ancestry.setText("Ancestry: " + UiHelpers.ancestryChain(selected));

        values.get("population").setText(String.valueOf(count));
        SpeciesStats s = lastKnown;
        values.get("attack").setText(s == null ? "-" : StatFormat.number(s.attack()));
        values.get("defense").setText(s == null ? "-" : StatFormat.number(s.defense()));
        values.get("hp").setText(s == null ? "-" : StatFormat.number(s.hp()));
        values.get("repro").setText(s == null ? "-" : StatFormat.number(s.reproductionRate()));
        values.get("mutation").setText(s == null ? "-" : StatFormat.number(s.mutationRate()));
        values.get("death").setText(s == null ? "-" : StatFormat.number(s.deathRate()));
        values.get("generation").setText(s == null ? "-" : StatFormat.number(s.generation()));

        int[] t = tallies.getOrDefault(selected, new int[4]);
        values.get("kills").setText(String.valueOf(t[KILLS]));
        values.get("lost").setText(String.valueOf(t[LOST]));
        values.get("natural").setText(String.valueOf(t[NATURAL]));
        values.get("offspring").setText(String.valueOf(t[OFFSPRING]));
    }
}
