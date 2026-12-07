package simu.ui;

import java.util.Map;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import simu.model.SimulationConfig;
import simu.model.SpeciesStats;

/** The strip above the panels: current tick, leading species, and population vs. capacity. */
public class StatusHeader extends HBox implements SimulationListener {

    private static final String INITIAL_TICK = "Tick 0";
    private static final String NO_LEADER = "Leading: -";

    private final Label tick = new Label(INITIAL_TICK);
    private final Label leader = new Label(NO_LEADER);
    private final Label supply = new Label();

    /**
     * Creates the header, showing nothing until the first update.
     */
    public StatusHeader() {
        super(20);
        for (Label label : new Label[] {tick, leader, supply}) {
            label.getStyleClass().add("header-label");
        }
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        getChildren().addAll(tick, leader, spacer, supply);
        setAlignment(Pos.CENTER_LEFT);
        setPadding(new Insets(0, 0, 5, 0));
        showSupply(0);
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
        tick.setText("Tick " + Ticks.of(snapshot.getSimulatedTime()));
    }

    @Override
    public void onSpeciesStats(Map<Integer, SpeciesStats> stats) {
        int total = 0;
        SpeciesStats biggest = null;
        for (SpeciesStats s : stats.values()) {
            total += s.count();
            if (biggest == null || s.count() > biggest.count()) {
                biggest = s;
            }
        }
        showSupply(total);
        leader.setText(biggest == null ? NO_LEADER : "Leading: Species " + biggest.speciesId() + " (" + biggest.count() + ")");
    }

    @Override
    public void onReset() {
        tick.setText(INITIAL_TICK);
        leader.setText(NO_LEADER);
        showSupply(0);
    }

    private void showSupply(int total) {
        supply.setText("Supply " + total + "/" + SimulationConfig.getInstance().getCarryingCapacity());
    }
}
