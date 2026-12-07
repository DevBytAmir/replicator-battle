package simu.ui;

/**
 * The soap mod: using soap plays a hand sweeping across the Arena and, when it reaches the far side, wipes away a share of
 * the replicators. Soap can be used straight from the Mods menu, or it can turn up by itself now and then to be clicked.
 */
public final class SoapMod {

    /** How much of the population a bar of soap removes, as menu labels and fractions. */
    public static final String[] STRENGTH_LABELS = {"Light (25%)", "Medium (50%)", "Strong (75%)"};
    /** The share of the population each strength removes, matching {@link #STRENGTH_LABELS}. */
    public static final double[] STRENGTHS = {0.25, 0.5, 0.75};

    private final SimulationController controller;
    private final HandWipeAnimation handWipe;
    private final SoapBonus bonus;
    private double strength = STRENGTHS[1];

    /**
     * Creates the mod, which animates over {@code arena} and wipes through {@code controller}.
     *
     * @param arena the Arena the animation draws over
     * @param controller the controller that runs the simulation
     */
    public SoapMod(PopulationDisplay arena, SimulationController controller) {
        this.controller = controller;
        this.handWipe = new HandWipeAnimation(arena);
        this.bonus = new SoapBonus(arena, this::useNow, controller::isRunning);
    }

    /** Plays the hand and wipes part of the population as it reaches the far side. */
    public void useNow() {
        handWipe.play(() -> controller.wipe(strength));
    }

    /**
     * Returns whether a bar of soap may turn up by itself.
     *
     * @return true if it may appear
     */
    public boolean isBonusEnabled() {
        return bonus.isEnabled();
    }

    /**
     * Sets whether a bar of soap may turn up by itself.
     *
     * @param enabled true to let it appear
     */
    public void setBonusEnabled(boolean enabled) {
        bonus.setEnabled(enabled);
    }

    /**
     * Returns the share of the population a wipe removes, from 0 to 1.
     *
     * @return the share, from 0 to 1
     */
    public double strength() {
        return strength;
    }

    /**
     * Sets the share of the population a wipe removes.
     *
     * @param strength the share to remove, from 0 to 1
     */
    public void setStrength(double strength) {
        this.strength = strength;
    }

    /**
     * Stops the animation and the bonus. Call when the application closes.
     */
    public void stop() {
        bonus.stop();
        handWipe.stop();
    }
}
