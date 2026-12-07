package simu.ui;

/** Axis maths for the population chart. */
final class ChartScale {

    private ChartScale() {
    }

    /** A round tick step (1, 2, 5 times a power of ten) that puts about six ticks across {@code span}. */
    static double tickStep(double span) {
        double raw = span / 6.0;
        double magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
        double fraction = raw / magnitude;
        double multiplier = fraction < 1.5 ? 1 : fraction < 3.5 ? 2 : fraction < 7.5 ? 5 : 10;
        return multiplier * magnitude;
    }
}
