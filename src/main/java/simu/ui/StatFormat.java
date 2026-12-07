package simu.ui;

import java.util.Locale;

/** Number formatting for trait values, which can grow without bound: huge or tiny values use scientific notation. */
final class StatFormat {

    private static final double SCIENTIFIC_ABOVE = 1e6;
    private static final double SCIENTIFIC_BELOW = 1e-3;

    private StatFormat() {
    }

    static String number(double v) {
        if (Double.isNaN(v)) {
            return "n/a";
        }
        if (Double.isInfinite(v)) {
            return v > 0 ? "∞" : "-∞";
        }
        double magnitude = Math.abs(v);
        if (magnitude >= SCIENTIFIC_ABOVE || (magnitude != 0 && magnitude < SCIENTIFIC_BELOW)) {
            return String.format(Locale.ROOT, "%.2e", v);
        }
        return String.format(Locale.ROOT, "%.2f", v);
    }

    static String percent(double v) {
        return number(v) + "%";
    }

    /** How much {@code now} differs from {@code seed}, e.g. "+25%", "0%" or "-" when there is no baseline. */
    static String change(double seed, double now) {
        if (seed == 0) {
            return "-";
        }
        double percent = (now / seed - 1) * 100;
        if (Double.isNaN(percent) || Double.isInfinite(percent)) {
            return "n/a";
        }
        if (Math.abs(percent) >= SCIENTIFIC_ABOVE) {
            return String.format(Locale.ROOT, "%+.2e%%", percent);
        }
        long rounded = Math.round(percent);
        return rounded == 0 ? "0%" : String.format(Locale.ROOT, "%+d%%", rounded);
    }
}
