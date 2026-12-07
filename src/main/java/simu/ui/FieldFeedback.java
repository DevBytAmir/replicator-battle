package simu.ui;

/** Wording for what happened to a value typed into a settings field. */
final class FieldFeedback {

    private static final double SAME = 1e-9;

    private FieldFeedback() {
    }

    /** The message to show when {@code applied} differs from {@code entered}, or an empty string when it does not. */
    static String clamped(String name, double entered, double applied) {
        if (Math.abs(entered - applied) <= SAME) {
            return "";
        }
        return name + " can't be " + StatFormat.number(entered) + "; using " + StatFormat.number(applied) + ".";
    }

    /** The message for text that is not a number at all. */
    static String notANumber(String name, double kept) {
        return name + " must be a number; kept " + StatFormat.number(kept) + ".";
    }
}
