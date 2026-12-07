package simu.ui;

/**
 * The soap mod: using soap plays a hand sweeping across the Arena and, when it reaches the far side, wipes away a share of
 * the replicators. Soap can be used straight from the Mods menu, or it can turn up by itself now and then to be clicked.
 */
public final class SoapMod {

    /** How much of the population a bar of soap removes, as menu labels and fractions. */
    public static final String[] STRENGTH_LABELS = {"Light (25%)", "Medium (50%)", "Strong (75%)"};
    public static final double[] STRENGTHS = {0.25, 0.5, 0.75};

    private final SimulationController controller;
    private final HandWipeAnimation handWipe;
    private final SoapBonus bonus;
    private double strength = STRENGTHS[1];

    public SoapMod(PopulationDisplay arena, SimulationController controller) {
        this.controller = controller;
        this.handWipe = new HandWipeAnimation(arena);
        this.bonus = new SoapBonus(arena, this::useNow, controller::isRunning);
    }

    /** Plays the hand and wipes part of the population as it reaches the far side. */
    public void useNow() {
        handWipe.play(() -> controller.wipe(strength));
    }

    public boolean isBonusEnabled() {
        return bonus.isEnabled();
    }

    public void setBonusEnabled(boolean enabled) {
        bonus.setEnabled(enabled);
    }

    public double strength() {
        return strength;
    }

    public void setStrength(double strength) {
        this.strength = strength;
    }

    public void stop() {
        bonus.stop();
        handWipe.stop();
    }
}
