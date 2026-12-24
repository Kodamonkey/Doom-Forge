package dev.doomforge.anim.client;

/**
 * Where the pixels of an arm are in the player's skin, seen as a hand: its back is the outer side of the
 * arm, its palm the inner one, and its thumb points ahead. All those sides are four pixels wide in wide and
 * slim skins alike, so each finger gets its own column of pixels.
 *
 * @param u     corner of the arm in the skin texture; also {@code v}
 * @param width pixels from the back of the hand to the palm: 4, or 3 in slim skins
 */
record ArmSkin(int u, int v, int width, boolean left) {
    private static final int DEPTH = 4;

    static ArmSkin of(boolean left, boolean slim, boolean sleeve) {
        int width = slim ? 3 : 4;
        if (left) {
            return new ArmSkin(sleeve ? 48 : 32, 48, width, true);
        }
        return new ArmSkin(40, sleeve ? 32 : 16, width, false);
    }

    /** Along the back or the palm: {@code across} goes from 0 at the thumb to 1 at the pinky. */
    float broadU(boolean palm, float across) {
        // The front of the arm lies between both in the texture, so they run away from it.
        return palm != left ? u + DEPTH + width + across * DEPTH : u + DEPTH - across * DEPTH;
    }

    /** Along the edge of the thumb or of the pinky: {@code through} goes from 0 at the back to 1 at the palm. */
    float edgeU(boolean thumb, float through) {
        float along = thumb == left ? 1 - through : through;
        return (thumb ? u + DEPTH : u + 2 * DEPTH + width) + along * width;
    }

    /** {@code row} goes from 0 at the shoulder to 12 at the end of the arm. */
    float sideV(float row) {
        return v + DEPTH + row;
    }

    /** On the end of the arm, where a fist would show. */
    float endU(float through) {
        return u + DEPTH + width + (left ? 1 - through : through) * width;
    }

    float endV(float across) {
        return v + DEPTH - across * DEPTH;
    }
}
