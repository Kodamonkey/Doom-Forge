package dev.doomforge.bestiary.client;

import net.minecraft.util.Mth;

/** A key pose: for some parts of a body, how far they turn and move from where they rest. The others stay free. */
record Pose(Key... keys) {
    record Key(String part, float rx, float ry, float rz, float x, float y, float z) {}

    static Pose pose(Key... keys) {
        return new Pose(keys);
    }

    /** Degrees. */
    static Key key(String part, float rx, float ry, float rz) {
        return key(part, rx, ry, rz, 0, 0, 0);
    }

    static Key key(String part, float rx, float ry, float rz, float x, float y, float z) {
        return new Key(part, rx * Mth.DEG_TO_RAD, ry * Mth.DEG_TO_RAD, rz * Mth.DEG_TO_RAD, x, y, z);
    }
}
