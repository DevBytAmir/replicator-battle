package simu.ui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.animation.AnimationTimer;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/**
 * Population over time for the largest species. Shows a sliding window of the last
 * {@value #WINDOW_TICKS} ticks and only the {@value #MAX_SERIES} biggest species (the leaderboard
 * lists the rest), so the plot stays readable however many species exist.
 *
 * Snapshots are collected as they arrive but the chart is redrawn only about 8 times a second;
 * redrawing every frame flickers.
 */
public class PopulationChartView extends LineChart<Number, Number> implements SimulationListener {

    private static final int WINDOW_TICKS = 120;
    private static final int MAX_SERIES = 8;
    private static final int MAX_POINTS_PER_SPECIES = 600;
    private static final long REFRESH_NANOS = 125_000_000L;

    private final Map<Integer, SimulationSnapshot> pending = new HashMap<>();
    // (time, count) points per species inside the window, oldest first.
    private final Map<Integer, Deque<double[]>> history = new HashMap<>();
    private final Map<Integer, Integer> latestCount = new HashMap<>();
    private final Map<Integer, XYChart.Series<Number, Number>> shown = new HashMap<>();

    private final AnimationTimer animationTimer;
    private long lastRefresh = 0;
    private double latestTime = 0;
    private double appliedTickUnit = -1;

    /**
     * Creates the chart on the given axes.
     *
     * @param xAxis the horizontal (tick) axis
     * @param yAxis the vertical (population) axis
     */
    public PopulationChartView(NumberAxis xAxis, NumberAxis yAxis) {
        super(xAxis, yAxis);

        setTitle(null);
        setLegendVisible(false);
        setAnimated(false);
        setCreateSymbols(false);
        setAlternativeRowFillVisible(false);
        setHorizontalGridLinesVisible(true);
        setVerticalGridLinesVisible(false);

        xAxis.setAutoRanging(false);
        xAxis.setMinorTickCount(0);
        xAxis.setAnimated(false);
        double window = WINDOW_TICKS;
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(window);
        applyTickUnit(xAxis, window);

        yAxis.setAutoRanging(true);
        yAxis.setForceZeroInRange(true);
        yAxis.setMinorTickCount(0);
        yAxis.setAnimated(false);

        animationTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (now - lastRefresh >= REFRESH_NANOS) {
                    lastRefresh = now;
                    refresh();
                }
            }
        };
        animationTimer.start();
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
        pending.put(snapshot.getSpeciesId(), snapshot);
    }

    @Override
    public void onReset() {
        pending.clear();
        history.clear();
        latestCount.clear();
        shown.clear();
        getData().clear();
        latestTime = 0;
        NumberAxis xAxis = (NumberAxis) getXAxis();
        double window = WINDOW_TICKS;
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(window);
        applyTickUnit(xAxis, window);
    }

    /**
     * Stops the refresh timer. Call when the application closes.
     */
    public void stopAnimation() {
        animationTimer.stop();
    }

    private void refresh() {
        if (pending.isEmpty()) {
            return;
        }
        pending.values().forEach(this::record);
        pending.clear();

        double window = WINDOW_TICKS;
        double minTime = Math.max(0, latestTime - window);
        pruneHistory(minTime);
        syncSeries();

        NumberAxis xAxis = (NumberAxis) getXAxis();
        xAxis.setLowerBound(minTime);
        xAxis.setUpperBound(Math.max(window, latestTime));
        applyTickUnit(xAxis, window);
        colorSeries();
    }

    private void record(SimulationSnapshot snap) {
        int id = snap.getSpeciesId();
        double time = Ticks.of(snap.getSimulatedTime());
        latestTime = Math.max(latestTime, time);
        latestCount.put(id, snap.getLiveCount());

        Deque<double[]> points = history.computeIfAbsent(id, k -> new ArrayDeque<>());
        double[] last = points.peekLast();
        if (last != null && time < last[0]) {
            return;
        }
        if (last != null && time == last[0]) {
            last[1] = snap.getLiveCount();
            return;
        }
        points.addLast(new double[] {time, snap.getLiveCount()});
        while (points.size() > MAX_POINTS_PER_SPECIES) {
            points.removeFirst();
        }
    }

    private void pruneHistory(double minTime) {
        history.entrySet().removeIf(entry -> {
            Deque<double[]> points = entry.getValue();
            while (!points.isEmpty() && points.peekFirst()[0] < minTime) {
                points.removeFirst();
            }
            boolean gone = points.isEmpty() || (latestCount.getOrDefault(entry.getKey(), 0) == 0
                && points.peekLast()[0] < minTime);
            if (gone) {
                latestCount.remove(entry.getKey());
            }
            return gone;
        });
    }

    private void syncSeries() {
        List<Integer> ranked = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : latestCount.entrySet()) {
            if (e.getValue() > 0 && history.containsKey(e.getKey())) {
                ranked.add(e.getKey());
            }
        }
        ranked.sort(Comparator.comparingInt((Integer id) -> latestCount.get(id)).reversed());
        final List<Integer> top = ranked.size() > MAX_SERIES ? ranked.subList(0, MAX_SERIES) : ranked;

        shown.entrySet().removeIf(entry -> {
            if (top.contains(entry.getKey())) {
                return false;
            }
            getData().remove(entry.getValue());
            return true;
        });

        for (int id : top) {
            XYChart.Series<Number, Number> series = shown.get(id);
            if (series == null) {
                series = new XYChart.Series<>();
                series.setName("Species " + id);
                shown.put(id, series);
                getData().add(series);
            }
            List<XYChart.Data<Number, Number>> data = new ArrayList<>();
            for (double[] p : history.get(id)) {
                data.add(new XYChart.Data<>(p[0], p[1]));
            }
            series.getData().setAll(data);
        }
    }

    private void colorSeries() {
        for (Map.Entry<Integer, XYChart.Series<Number, Number>> entry : shown.entrySet()) {
            Node line = entry.getValue().getNode();
            if (line != null) {
                line.setStyle("-fx-stroke: " + UiHelpers.webColor(UiHelpers.speciesColor(entry.getKey()))
                    + "; -fx-stroke-width: 2px;");
            }
        }
    }

    private void applyTickUnit(NumberAxis axis, double window) {
        double step = ChartScale.tickStep(window);
        if (step != appliedTickUnit) {
            appliedTickUnit = step;
            axis.setTickUnit(step);
        }
    }
}
