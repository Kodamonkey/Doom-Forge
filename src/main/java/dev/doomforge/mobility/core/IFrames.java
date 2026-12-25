package dev.doomforge.mobility.core;

/** Which hits the dash's invulnerability window blocks. */
public final class IFrames {
    private IFrames() {}

    public static boolean blocks(boolean inWindow, HitFacts hit) {
        return inWindow && hit.hasAttacker()
                && !hit.explosion() && !hit.magic() && !hit.bypassesArmor()
                && !hit.bypassesInvulnerability() && !hit.bypassesDodge();
    }
}
