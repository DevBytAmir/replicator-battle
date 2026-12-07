package simu.ui;

import java.util.EnumSet;

/** The optional animations in the Arena, each of which can be turned off from the Effects menu. */
public enum ArenaEffect {
    FIGHTS("Fight lines and rings"),
    CULLS("Cull flashes"),
    BIRTHS("Births"),
    MUTATIONS("Mutation pulses"),
    EXPLOSIONS("Explosions on death");

    private final String label;

    ArenaEffect(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Everything on except explosions, which are a matter of taste. */
    public static EnumSet<ArenaEffect> defaults() {
        return EnumSet.complementOf(EnumSet.of(EXPLOSIONS));
    }
}
