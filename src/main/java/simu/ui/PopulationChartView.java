
package simu.ui;

import java.util.HashMap;
import java.util.Map;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/**
 * Population-over-time line chart, one series per species.
 *
 * See issue #21.
 */
public class PopulationChartView extends LineChart<Number, Number>
    implements SimulationListener {

    private static final double TIME_WINDOW = 2.0;
    private static final double TICK_UNIT = 0.2;

    // Maps each species ID to its chart series
    private final Map<Integer, XYChart.Series<Number, Number>> speciesSeries =
        new HashMap<>();

    public PopulationChartView(NumberAxis xAxis, NumberAxis yAxis) {
        super(xAxis, yAxis);

        setTitle("Population Over Time");
        setLegendVisible(true);
        setAnimated(false);
        setCreateSymbols(true);

        // Configure X-axis
        xAxis.setAutoRanging(false);
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(TIME_WINDOW);
        xAxis.setTickUnit(TICK_UNIT);

        // Configure Y-axis
        yAxis.setAutoRanging(true);
    }

    /**
     * Updates the visible X-axis window.
     */
    private void updateXAxis(double currentTime) {
        NumberAxis xAxis = (NumberAxis) getXAxis();

        double minTime = Math.max(0, currentTime - TIME_WINDOW);
        double maxTime = Math.max(TIME_WINDOW, currentTime);

        xAxis.setLowerBound(minTime);
        xAxis.setUpperBound(maxTime);
    }

    /**
     * Gets an existing series or creates a new one for the species.
     */
    private XYChart.Series<Number, Number> getOrCreateSeries(int speciesId) {

        return speciesSeries.computeIfAbsent(speciesId, id -> {

            XYChart.Series<Number, Number> series =
                new XYChart.Series<>();

            series.setName("Species " + id);

            getData().add(series);

            return series;
        });
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {

        double currentTime = snapshot.getSimulatedTime();

        int speciesId = snapshot.getSpeciesId();

        int population = snapshot.getLiveCount();

        // Move the visible time window
        updateXAxis(currentTime);

        // Find or create the species series
        XYChart.Series<Number, Number> series =
            getOrCreateSeries(speciesId);

        // Add the new population data point
        series.getData().add(
            new XYChart.Data<>(currentTime, population)
        );
    }
}
