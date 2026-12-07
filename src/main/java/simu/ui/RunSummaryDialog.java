package simu.ui;

import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import simu.model.SimulationConfig;
import simu.model.SpeciesStats;
import simu.ui.RunSummary.SpeciesLine;

/**
 * The results screen: the podium (winner, second and third, with their specs), how the winner's
 * traits evolved from the seed, which species did best at each stat, and the run's totals.
 */
final class RunSummaryDialog {

    private static final String[] PLACES = {"1st", "2nd", "3rd", "4th", "5th"};

    private RunSummaryDialog() {
    }

    static VBox content(String reason, RunSummary s) {
        VBox content = new VBox(14);
        content.setPadding(new Insets(14));
        content.getChildren().addAll(wrapped(reason, "panel-title"), podium(s.ranking()),
            traitsBlock(s.winner()), awardsBlock(s.awards()), totalsBlock(s));
        return content;
    }

    static void show(Scene owner, String title, String reason, RunSummary s) {
        ScrollPane scroll = new ScrollPane(content(reason, s));
        scroll.setFitToWidth(true);
        scroll.setPrefSize(760, 720);
        scroll.getStyleClass().add("leaderboard-scroll");

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setContent(scroll);
        dialog.setResizable(true);
        dialog.initOwner(owner.getWindow());
        dialog.getDialogPane().getStyleClass().add("panel");
        dialog.getDialogPane().getStylesheets().setAll(owner.getStylesheets());
        dialog.showAndWait();
    }

    private static VBox podium(List<SpeciesLine> ranking) {
        VBox box = new VBox(8);
        for (int i = 0; i < Math.min(3, ranking.size()); i++) {
            box.getChildren().add(card(i, ranking.get(i)));
        }
        for (int i = 3; i < ranking.size(); i++) {
            SpeciesLine l = ranking.get(i);
            Label also = new Label(PLACES[i] + "   Species " + l.speciesId() + "   " + result(l)
                + "   peak " + l.peakPopulation());
            also.getStyleClass().add("field-label");
            box.getChildren().add(also);
        }
        return section("Podium", box);
    }

    private static VBox card(int index, SpeciesLine l) {
        Label name = new Label(PLACES[index] + "   Species " + l.speciesId()
            + (index == 0 ? "   (overall winner)" : ""));
        name.getStyleClass().add(index == 0 ? "header-label" : "leaderboard-name");
        HBox title = new HBox(8, new Circle(index == 0 ? 7 : 5, UiHelpers.speciesColor(l.speciesId())), name);
        title.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(5, title,
            wrapped(result(l) + ". Peak " + l.peakPopulation() + ", appeared at tick " + l.firstTick()
                + ", lasted " + l.lifespan() + " ticks.", null),
            specs(l.traits()),
            wrapped(l.kills() + " Arena kills, " + l.lost() + " killed or culled, " + l.naturalDeaths()
                + " natural deaths, " + l.offspring() + " species mutated from it", "field-label"));
        card.setPadding(new Insets(10));
        card.getStyleClass().addAll("podium-card", index == 0 ? "podium-first" : "podium-other");
        return card;
    }

    private static String result(SpeciesLine l) {
        return l.alive() ? "Alive with " + l.population() : "Went extinct at tick " + l.lastTick();
    }

    private static Node specs(SpeciesStats t) {
        if (t == null) {
            return wrapped("Traits were never measured.", "field-label");
        }
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(2);
        String[][] cells = {
            {"Attack", StatFormat.number(t.attack())}, {"Defense", StatFormat.number(t.defense())}, {"HP", StatFormat.number(t.hp())},
            {"Reproduction", StatFormat.percent(t.reproductionRate())}, {"Mutation", StatFormat.percent(t.mutationRate())},
            {"Death", StatFormat.percent(t.deathRate())}
        };
        for (int i = 0; i < cells.length; i++) {
            Label key = new Label(cells[i][0]);
            key.getStyleClass().add("field-label");
            Label value = new Label(cells[i][1]);
            value.getStyleClass().add("leaderboard-count");
            grid.add(key, (i % 3) * 3, i / 3);
            grid.add(value, (i % 3) * 3 + 1, i / 3);
            if (i % 3 != 2) {
                grid.add(new Label("  "), (i % 3) * 3 + 2, i / 3);
            }
        }
        return grid;
    }

    private static VBox traitsBlock(SpeciesLine winner) {
        SpeciesStats t = winner.traits();
        if (t == null) {
            return new VBox();
        }
        SimulationConfig c = SimulationConfig.getInstance();
        GridPane grid = grid("Trait", "Seed", "Winner", "Change");
        row(grid, "Attack", c.getSeedAttack(), t.attack());
        row(grid, "Defense", c.getSeedDefense(), t.defense());
        row(grid, "HP", c.getSeedHp(), t.hp());
        row(grid, "Reproduction %", c.getSeedReproductionRate(), t.reproductionRate());
        row(grid, "Mutation %", c.getSeedMutationRate(), t.mutationRate());
        row(grid, "Death %", c.getSeedDeathRate(), t.deathRate());
        return section("How the winner evolved (average of its members vs. the seed)", grid);
    }

    private static VBox awardsBlock(List<RunSummary.Award> awards) {
        GridPane grid = grid("Best at", "Species", "Value", "Its attack / defense / HP");
        int r = 1;
        for (RunSummary.Award a : awards) {
            SpeciesLine l = a.species();
            HBox who = new HBox(6, new Circle(5, UiHelpers.speciesColor(l.speciesId())),
                new Label("Species " + l.speciesId()));
            who.setAlignment(Pos.CENTER_LEFT);
            SpeciesStats t = l.traits();
            String spec = t == null ? "-" : StatFormat.number(t.attack()) + " / " + StatFormat.number(t.defense()) + " / " + StatFormat.number(t.hp());
            grid.addRow(r++, new Label(a.category()), who, new Label(a.value()), new Label(spec));
        }
        return section("Who did best at what", grid);
    }

    private static VBox totalsBlock(RunSummary s) {
        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(3);
        String[][] rows = {
            {"Ticks", String.valueOf(s.ticks())},
            {"Species created", String.valueOf(s.speciesCreated())},
            {"Species still alive", String.valueOf(s.speciesAlive())},
            {"Arena kills", String.valueOf(s.kills())},
            {"Culled for capacity", String.valueOf(s.culls())},
            {"Wiped by soap", String.valueOf(s.wiped())},
            {"Natural deaths", String.valueOf(s.naturalDeaths())},
            {"Mutations", String.valueOf(s.mutations())}
        };
        for (int i = 0; i < rows.length; i++) {
            Label key = new Label(rows[i][0]);
            key.getStyleClass().add("field-label");
            grid.addRow(i, key, new Label(rows[i][1]));
        }
        return section("The run", grid);
    }

    private static GridPane grid(String... headers) {
        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(3);
        for (int i = 0; i < headers.length; i++) {
            Label h = new Label(headers[i]);
            h.getStyleClass().add("field-label");
            grid.add(h, i, 0);
        }
        return grid;
    }

    private static void row(GridPane grid, String name, double seed, double now) {
        int r = grid.getRowCount();
        String change = StatFormat.change(seed, now);
        grid.addRow(r, new Label(name), new Label(StatFormat.number(seed)), new Label(StatFormat.number(now)), new Label(change));
    }

    private static Label wrapped(String text, String styleClass) {
        Label label = new Label(text);
        label.setWrapText(true);
        if (styleClass != null) {
            label.getStyleClass().add(styleClass);
        }
        return label;
    }

    private static VBox section(String title, Node body) {
        Label heading = new Label(title);
        heading.getStyleClass().add("panel-title");
        return new VBox(6, heading, body);
    }
}
