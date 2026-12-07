package simu.ui;

import java.util.EnumSet;

/** The optional animations in the Arena, each of which can be turned off from the Effects menu. */
public enum ArenaEffect {
    /** Fight lines and rings between paired replicators. */
    FIGHTS("Fight lines and rings"),
    /** Flashes on replicators removed by a culling mode. */
    CULLS("Cull flashes"),
    /** Newborns appearing beside their parent. */
    BIRTHS("Births"),
    /** Pulses on a replicator that mutates into a new species. */
    MUTATIONS("Mutation pulses"),
    /** An explosion where a replicator dies. */
    EXPLOSIONS("Explosions on death");

    private final String label;

    ArenaEffect(String label) {
        this.label = label;
    }

    /**
     * Returns the text shown for this effect in the Effects menu.
     *
     * @return the display label
     */
    public String label() {
        return label;
    }

    /**
     * Everything on except explosions, which are a matter of taste.
     *
     * @return a modifiable set of the effects that start on
     */
    public static EnumSet<ArenaEffect> defaults() {
        return EnumSet.complementOf(EnumSet.of(EXPLOSIONS));
    }
}
