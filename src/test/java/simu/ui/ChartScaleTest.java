package simu.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChartScaleTest {

    @Test
    void tickStepIsARoundNumber() {
        assertEquals(20.0, ChartScale.tickStep(120), 1e-9);
        assertEquals(1.0, ChartScale.tickStep(6), 1e-9);
        assertEquals(50.0, ChartScale.tickStep(300), 1e-9);
        assertEquals(100.0, ChartScale.tickStep(600), 1e-9);
        assertEquals(0.2, ChartScale.tickStep(1.2), 1e-9);
    }

    @Test
    void aboutSixTicksFitAcrossAnySpan() {
        for (double span : new double[] {3, 7, 12, 45, 120, 777, 5000}) {
            double ticks = span / ChartScale.tickStep(span);
            assertTrue(ticks >= 3 && ticks <= 12, "span " + span + " gave " + ticks + " ticks");
        }
    }
}
