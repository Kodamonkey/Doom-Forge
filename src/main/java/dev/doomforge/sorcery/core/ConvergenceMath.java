package dev.doomforge.sorcery.core;

/** How Convergence grows while its key is held. */
public final class ConvergenceMath {
    /** What the hand shows. */
    public enum Phase { FIRST_LIGHT, SECOND_LIGHT, FUSED }

    private ConvergenceMath() {}

    public static Phase phase(int heldTicks, ConvergenceTuning t) {
        if (heldTicks >= t.fuseTicks()) return Phase.FUSED;
        return heldTicks * 2 >= t.fuseTicks() ? Phase.SECOND_LIGHT : Phase.FIRST_LIGHT;
    }

    /** From 0, just fused or not even that, to 1, at its strongest. */
    public static float power(int heldTicks, ConvergenceTuning t) {
        if (heldTicks < t.fuseTicks()) return 0f;
        int growth = t.fullTicks() - t.fuseTicks();
        return growth <= 0 ? 1f : Math.clamp((float) (heldTicks - t.fuseTicks()) / growth, 0f, 1f);
    }

    public static float damage(int heldTicks, ConvergenceTuning t) {
        return t.minDamage() + (t.maxDamage() - t.minDamage()) * power(heldTicks, t);
    }
}
