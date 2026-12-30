package dev.doomforge.folk.client;

import static dev.doomforge.rival.client.RivalPoses.pose;

import dev.doomforge.folk.Neighbour;
import dev.doomforge.folk.core.Gesture;
import dev.doomforge.folk.core.Who;
import dev.doomforge.rival.core.BodyPose;
import java.util.EnumMap;
import java.util.Map;

/**
 * What a neighbour's body does in each gesture. {@code tools/art/folk.py} reads the poses out of the source to draw them, so keep
 * them as calls to {@link dev.doomforge.rival.client.RivalPoses#pose} with plain numbers.
 */
final class FolkPoses {
    /** The arms of whoever goes somewhere. */
    static final BodyPose WALK =
            pose(3, 0, 0, 0,   0, 0, 5, 16,   0, 0, -5, 16,   60, 0, 0,   0, 0, 2, 0);
    /** Her thumbs in the straps. */
    static final BodyPose ZARZA_STAND =
            pose(0, 0, 3, 0,   6, -18, 16, 124,   6, 18, -16, 124,   0, 0, 0,   -1, 1.5F, 2.4F, 0.4F);
    static final BodyPose YESCA_STAND =
            pose(2, 8, 0, 2,   -4, 0, 9, 18,   -12, 30, -12, 46,   36, 0, 0,   -1.5F, 1.5F, 3, 0.6F);

    // The forge.

    static final BodyPose YESCA_LOW =
            pose(16, 4, 0, 14,   -40, -33, 0, 83,   15, 22, 0, 122,   72, -16, 0,   -3, 3, 3.4F, 1.8F);
    static final BodyPose YESCA_HIGH =
            pose(4, 26, 0, 14,   -138, -4, 0, 62,   26, -3, 0, 110,   0, 0, 0,   -3, 3, 3.4F, 1);
    static final BodyPose YESCA_HIT =
            pose(24, -6, 0, 10,   -30, -23, 0, 69,   11, 35, 0, 129,   27, -8, 0,   -3, 3, 3.4F, 2.4F);
    static final BodyPose YESCA_BOUNCE =
            pose(18, 2, 0, 12,   -62, -40, 0, 98,   16, 24, 0, 126,   111, -2, 0,   -3, 3, 3.4F, 2);
    /** The piece before her eyes, along it, to see if it is straight. */
    static final BodyPose YESCA_INSPECT =
            pose(4, 14, 6, 0,   0, 0, 10, 24,   -70, 34, 0, 58,   40, 0, 0,   -2, 2, 3, 0.8F);
    static final BodyPose YESCA_INSPECT_AGAIN =
            pose(-4, 18, -6, -4,   0, 0, 10, 24,   -92, 32, 0, 40,   40, 0, 0,   -2, 2, 3, 0.6F);
    static final BodyPose YESCA_CHOKES =
            pose(-14, -20, 0, -10,   -50, -40, 0, 96,   -40, 30, -20, 20,   60, 0, 0,   -4, 3, 3, 1.4F);
    static final BodyPose YESCA_FANS =
            pose(-6, -12, 0, 6,   -78, -44, 0, 70,   -20, 20, -16, 30,   0, 0, 0,   -4, 3, 3, 1);
    static final BodyPose YESCA_FANS_BACK =
            pose(-6, 4, 0, 6,   -78, 22, 0, 60,   -20, 20, -16, 30,   0, 0, 0,   -4, 3, 3, 1);

    // The road.

    /** On one knee over the open pack. */
    static final BodyPose ZARZA_DIGS =
            pose(34, 14, 0, 8,   -34, -10, 0, 24,   -62, 14, 0, 10,   0, 0, 0,   -6, 5, 2.6F, 6);
    static final BodyPose ZARZA_DIGS_AGAIN =
            pose(38, -14, 0, 4,   -62, -14, 0, 10,   -34, 10, 0, 24,   0, 0, 0,   -6, 5, 2.6F, 6.2F);
    static final BodyPose ZARZA_TIES =
            pose(20, 0, 0, 14,   -40, -24, 0, 50,   -40, 24, 0, 50,   0, 0, 0,   -6, 5, 2.6F, 5.6F);
    /** Down, and up with all the weight. */
    static final BodyPose ZARZA_LIFTS =
            pose(16, 0, 0, -6,   20, -26, 18, 128,   20, 26, -18, 128,   0, 0, 0,   -3, 3, 3, 3);
    static final BodyPose ZARZA_SETTLES =
            pose(-8, 0, 0, 2,   -14, -14, 14, 126,   -14, 14, -14, 126,   0, 0, 0,   -1, 1.5F, 2.6F, 0);
    /** A hand over her eyes. */
    static final BodyPose LOOKS_LEFT =
            pose(4, 14, 0, -4,   -112, -46, 0, 96,   10, 30, -20, 90,   60, 0, 0,   -3, 4, 2.6F, 0.8F);
    static final BodyPose LOOKS_RIGHT =
            pose(4, -16, 0, -4,   -112, -46, 0, 96,   10, 30, -20, 90,   60, 0, 0,   -3, 4, 2.6F, 0.8F);
    static final BodyPose HOLDS_FOOD =
            pose(0, 0, 0, 14,   -26, -26, 0, 74,   0, 10, -8, 40,   0, 0, 0,   -1, 2, 2.4F, 0.4F);
    static final BodyPose BITES =
            pose(2, 0, 0, 6,   -58, -36, 0, 108,   0, 10, -8, 40,   0, 0, 0,   -1, 2, 2.4F, 0.4F);

    // Of both.

    static final BodyPose POINTS =
            pose(8, -28, 0, 0,   -92, -24, 0, 2,   14, 0, -26, 40,   84, 0, 0,   -4, 5, 3, 1.6F);
    /** Leaning away, with the palms up. */
    static final BodyPose WARY =
            pose(-10, 8, 0, 4,   -52, -4, 6, 74,   -52, 4, -6, 74,   60, 0, 0,   -4, 3, 2.8F, 1.4F);
    static final BodyPose SITS =
            pose(12, 0, 0, -4,   -42, -10, 0, 22,   -46, 14, 0, 26,   60, 0, 0,   7.5F, 9, 2.8F, 9.8F);
    static final BodyPose GIVES_HAND =
            pose(16, -20, 0, -8,   -76, -14, 0, 6,   6, 0, -10, 24,   60, 0, 0,   -3, 5, 2.8F, 1.6F);
    /** The arms crossed and the head low: nobody turns their back on somebody by accident. */
    static final BodyPose TURNS_BACK =
            pose(8, 0, 0, 20,   -30, -46, 0, 88,   -34, 46, 0, 88,   60, 0, 0,   -0.5F, 0.5F, 2, 0.4F);
    /** Only the arm. Up there the third number works the other way round. */
    static final BodyPose WAVES =
            pose(0, 0, 0, 0,   -164, 0, -30, 24,   -160, 0, 30, 24,   60, 0, 0,   0, 0, 2, 0);

    /** Moments of a gesture in ticks, and how the body is in each. */
    private record Track(float[] at, BodyPose[] poses) {
        /** @param keys a moment and its pose, by turns */
        static Track of(Object... keys) {
            float[] at = new float[keys.length / 2];
            BodyPose[] poses = new BodyPose[at.length];
            for (int i = 0; i < at.length; i++) {
                at[i] = (Integer) keys[2 * i];
                poses[i] = (BodyPose) keys[2 * i + 1];
            }
            return new Track(at, poses);
        }

        BodyPose at(float time) {
            int next = 0;
            while (next < at.length && at[next] <= time) {
                next++;
            }
            if (next == 0 || next == at.length) {
                return poses[Math.min(next, at.length - 1)];
            }
            float t = (time - at[next - 1]) / (at[next] - at[next - 1]);
            return BodyPose.lerp(poses[next - 1], poses[next], t * t * (3 - 2 * t));
        }
    }

    private static final Map<Who, BodyPose> STANDS = new EnumMap<>(Map.of(Who.ZARZA, ZARZA_STAND, Who.YESCA, YESCA_STAND));
    private static final Map<Gesture, Track> TRACKS = new EnumMap<>(Gesture.class);

    static {
        TRACKS.put(Gesture.HAMMER, Track.of(0, YESCA_LOW, 10, YESCA_LOW, 24, YESCA_HIGH, 26, YESCA_HIGH, Neighbour.CONTACT, YESCA_HIT,
                34, YESCA_BOUNCE, 40, YESCA_LOW));
        TRACKS.put(Gesture.INSPECT, Track.of(0, YESCA_LOW, 14, YESCA_INSPECT, 28, YESCA_INSPECT, 36, YESCA_INSPECT_AGAIN,
                50, YESCA_INSPECT_AGAIN, 60, YESCA_LOW));
        TRACKS.put(Gesture.SMOKE, Track.of(0, YESCA_LOW, 6, YESCA_CHOKES, 14, YESCA_CHOKES, 20, YESCA_FANS, 25, YESCA_FANS_BACK,
                30, YESCA_FANS, 35, YESCA_FANS_BACK, 40, YESCA_FANS, 45, YESCA_FANS_BACK, 50, YESCA_FANS, 66, YESCA_STAND));
        TRACKS.put(Gesture.PACK, Track.of(0, ZARZA_STAND, 10, ZARZA_LIFTS, 20, ZARZA_TIES, 28, ZARZA_DIGS, 38, ZARZA_DIGS_AGAIN,
                48, ZARZA_DIGS, 58, ZARZA_DIGS_AGAIN, 68, ZARZA_TIES, 78, ZARZA_TIES, 88, ZARZA_LIFTS, 100, ZARZA_STAND));
        TRACKS.put(Gesture.STRAPS, Track.of(0, ZARZA_STAND, 12, ZARZA_LIFTS, 17, ZARZA_SETTLES, 24, ZARZA_STAND, 34, ZARZA_LIFTS,
                39, ZARZA_SETTLES, 48, ZARZA_STAND));
        TRACKS.put(Gesture.POINT, Track.of(0, POINTS));
        TRACKS.put(Gesture.WARY, Track.of(0, WARY));
        TRACKS.put(Gesture.SIT, Track.of(0, SITS));
        TRACKS.put(Gesture.GIVE_HAND, Track.of(0, GIVES_HAND));
        TRACKS.put(Gesture.TURN_BACK, Track.of(0, TURNS_BACK));
    }

    private FolkPoses() {
    }

    static BodyPose of(Who who, Gesture gesture, float age) {
        BodyPose stands = STANDS.get(who);
        float at = gesture.ticks() == 0 ? age : age % gesture.ticks();
        return switch (gesture) {
            case STAND -> stands;
            case LOOK_FAR -> Track.of(0, stands, 12, LOOKS_LEFT, 28, LOOKS_LEFT, 44, LOOKS_RIGHT, 64, LOOKS_RIGHT, 80, stands).at(at);
            case EAT -> Track.of(0, stands, 14, HOLDS_FOOD, 26, HOLDS_FOOD, 30, BITES, 38, HOLDS_FOOD, 46, BITES, 54, HOLDS_FOOD,
                    62, BITES, 70, HOLDS_FOOD, 78, HOLDS_FOOD, 90, stands).at(at);
            default -> TRACKS.get(gesture).at(at);
        };
    }
}
