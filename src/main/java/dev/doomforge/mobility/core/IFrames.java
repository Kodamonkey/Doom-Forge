package dev.doomforge.mobility.core;

/** Which hits the dash's invulnerability window blocks. */
public final class IFrames {
    private IFrames() {}

    /** Same filter as Epic Fight's dodge (design 7.5). */
    public static boolean blocks(boolean inWindow, boolean movementLocked, HitFacts hit) {
        return inWindow && !movementLocked && hit.hasAttacker()
                && !hit.explosion() && !hit.magic() && !hit.bypassesArmor()
                && !hit.bypassesInvulnerability() && !hit.bypassesDodge();
    }
}
