package simu.ui;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;

/**
 * Population-over-time line chart, one series per species.
 *
 * See issue #21.
 */
public class PopulationChartView extends LineChart<Number, Number> implements SimulationListener {

    public PopulationChartView(NumberAxis xAxis, NumberAxis yAxis) {
        super(xAxis, yAxis);
    }

    @Override
    public void onSnapshot(SimulationSnapshot snapshot) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
