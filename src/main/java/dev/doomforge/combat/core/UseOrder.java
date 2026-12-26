package dev.doomforge.combat.core;

/** What a press of the use button does: the first of seven steps that holds. */
public final class UseOrder {
    /** Letting go before this many ticks talks to a neighbour; holding longer raises the guard. */
    public static final int TAP_TICKS = 5;

    private static final double FOE_REACH = 8;

    private UseOrder() {}

    public enum Does {
        GUARD,
        /** What the other hand holds, as in Minecraft. */
        OFF_HAND,
        /** A farewell or a rest. */
        REST,
        /** A tap talks, holding is the guard: {@link #TAP_TICKS}. */
        NEIGHBOUR,
        /** Whatever Minecraft does with the button. */
        MINECRAFT
    }

    /** A photo of the player. As it comes, somebody unarmed with nothing around. */
    public static final class Facts {
        /** A combo weapon in the main hand. */
        public boolean armed;
        /** In the scene of the lance every press is guard. */
        public boolean lanceScene;
        /** The other hand holds something that is used: a potion, food, a shield. */
        public boolean offHand;
        /** Distance to the nearest enemy in sight. Whoever has given up is none. */
        public double foeAt = Double.POSITIVE_INFINITY;
        /** Somebody is about to strike the player. */
        public boolean warned;
        /** There is somewhere to rest or somebody to bid farewell at hand, and no fight. */
        public boolean resting;
        /** A neighbour under the crosshair. */
        public boolean neighbour;
        /** A block that is used under the crosshair: a door, a chest. */
        public boolean block;
        public boolean crouching;
    }

    public static Does choose(Facts f) {
        if (f.lanceScene) return Does.GUARD;
        if (f.offHand) return Does.OFF_HAND;
        if (f.armed && (f.foeAt <= FOE_REACH || f.warned)) return Does.GUARD;
        if (f.resting) return Does.REST;
        if (f.neighbour) return Does.NEIGHBOUR;
        if (f.block || f.crouching) return Does.MINECRAFT;
        return f.armed ? Does.GUARD : Does.MINECRAFT;
    }
}
