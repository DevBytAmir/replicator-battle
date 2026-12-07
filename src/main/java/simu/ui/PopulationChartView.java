
package simu.ui;

import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

import javafx.animation.AnimationTimer;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.paint.Color;

public class PopulationChartView extends LineChart<Number, Number>
    implements SimulationListener {

    private static final double TIME_WINDOW = 2.0;
    private static final double TICK_UNIT = 0.2;

    private static final int MAX_POINTS_PER_SERIES = 300;

    // Same colours as VoidView
    private static final Color[] SPECIES_COLORS = {
        Color.RED,
        Color.BLUE,
        Color.GREEN,
        Color.ORANGE,
        Color.PURPLE,
        Color.CYAN,
        Color.YELLOW,
        Color.PINK,
        Color.BROWN
    };

    // One chart series per species
    private final Map<Integer, XYChart.Series<Number, Number>> speciesSeries =
        new HashMap<>();

    // Latest snapshot waiting to be processed for each species
    private final ConcurrentHashMap<Integer, SimulationSnapshot> pendingUpdates =
        new ConcurrentHashMap<>();

    private final AnimationTimer animationTimer;

    private double latestTime = 0;

    public PopulationChartView(NumberAxis xAxis, NumberAxis yAxis) {
        super(xAxis, yAxis);

        setTitle("Population Over Time");
        setLegendVisible(true);

        setAnimated(false);
        setCreateSymbols(false);

        setAlternativeRowFillVisible(false);
        setHorizontalGridLinesVisible(true);
        setVerticalGridLinesVisible(true);

        // Configure X-axis
        xAxis.setAutoRanging(false);
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(TIME_WINDOW);
        xAxis.setTickUnit(TICK_UNIT);

        // Configure Y-axis
        yAxis.setAutoRanging(true);

        // Process updates once per JavaFX frame
        animationTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                processPendingUpdates();
            }
        };

        animationTimer.start();
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {

        // Called by the simulation thread.
        // Keep only the latest update for each species.
        pendingUpdates.put(snapshot.getSpeciesId(), snapshot);
    }

    private void processPendingUpdates() {

        boolean receivedUpdates = false;

        for (Map.Entry<Integer, SimulationSnapshot> entry
            : pendingUpdates.entrySet()) {

            int speciesId = entry.getKey();
            SimulationSnapshot snapshot = entry.getValue();

            // Remove only if this is still the latest snapshot.
            if (pendingUpdates.remove(speciesId, snapshot)) {

                receivedUpdates = true;

                latestTime = Math.max(
                    latestTime,
                    snapshot.getSimulatedTime()
                );

                updateSpecies(
                    speciesId,
                    snapshot.getSimulatedTime(),
                    snapshot.getLiveCount()
                );
            }
        }

        if (receivedUpdates) {
            updateXAxis();
            removeOldPoints();
            applySeriesColors();
        }
    }

    private void updateSpecies(
        int speciesId,
        double time,
        int population) {

        XYChart.Series<Number, Number> series =
            speciesSeries.computeIfAbsent(speciesId, id -> {

                XYChart.Series<Number, Number> newSeries =
                    new XYChart.Series<>();

                newSeries.setName("Species " + id);

                getData().add(newSeries);

                return newSeries;
            });

        var data = series.getData();

        // Avoid duplicate timestamps
        if (!data.isEmpty()) {

            XYChart.Data<Number, Number> lastPoint =
                data.get(data.size() - 1);

            double lastTime =
                lastPoint.getXValue().doubleValue();

            if (time < lastTime) {
                return;
            }

            if (time == lastTime) {
                lastPoint.setYValue(population);
                return;
            }
        }

        data.add(new XYChart.Data<>(time, population));

        // Limit the number of points
        while (data.size() > MAX_POINTS_PER_SERIES) {
            data.remove(0);
        }
    }

    private void updateXAxis() {

        NumberAxis xAxis = (NumberAxis) getXAxis();

        double minTime = Math.max(0, latestTime - TIME_WINDOW);
        double maxTime = Math.max(TIME_WINDOW, latestTime);

        xAxis.setLowerBound(minTime);
        xAxis.setUpperBound(maxTime);
    }

    private void removeOldPoints() {

        double minTime = Math.max(0, latestTime - TIME_WINDOW);

        for (XYChart.Series<Number, Number> series
            : speciesSeries.values()) {

            var data = series.getData();

            while (!data.isEmpty()) {

                double pointTime = data.get(0)
                    .getXValue()
                    .doubleValue();

                if (pointTime >= minTime) {
                    break;
                }

                data.remove(0);
            }

            while (data.size() > MAX_POINTS_PER_SERIES) {
                data.remove(0);
            }
        }
    }

    // Get the same colour used by VoidView
    private Color getSpeciesColor(int speciesId) {

        return SPECIES_COLORS[
            Math.floorMod(speciesId, SPECIES_COLORS.length)
            ];
    }

    private String toHex(Color color) {

        return String.format(
            "#%02X%02X%02X",
            (int) Math.round(color.getRed() * 255),
            (int) Math.round(color.getGreen() * 255),
            (int) Math.round(color.getBlue() * 255)
        );
    }

    // Apply matching colours to chart lines and legend symbols
    private void applySeriesColors() {

        for (Map.Entry<Integer, XYChart.Series<Number, Number>> entry
            : speciesSeries.entrySet()) {

            int speciesId = entry.getKey();

            XYChart.Series<Number, Number> series = entry.getValue();

            String color = toHex(getSpeciesColor(speciesId));

            Node seriesNode = series.getNode();

            if (seriesNode != null) {
                seriesNode.setStyle(
                    "-fx-stroke: " + color + ";"
                );
            }

            // Colour any data symbols if JavaFX creates them
            for (XYChart.Data<Number, Number> point : series.getData()) {

                Node node = point.getNode();

                if (node != null) {
                    node.setStyle(
                        "-fx-background-color: " + color + ";"
                    );
                }
            }
        }
    }

    public void stopAnimation() {
        animationTimer.stop();
    }
}
