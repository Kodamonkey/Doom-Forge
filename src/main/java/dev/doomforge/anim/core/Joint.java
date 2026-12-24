package dev.doomforge.anim.core;

/** Where a model part hangs and how it is turned. Minecraft's parts are loose; this makes them follow the body. */
public record Joint(float x, float y, float z, Rot rot) {
    /** The whole joint turned about a point, as if it were fixed to something that turned there. */
    public Joint carried(Rot turn, double px, double py, double pz) {
        Joint m = moved(turn, px, py, pz);
        return new Joint(m.x, m.y, m.z, turn.times(rot));
    }

    /** Only its place turned about a point; it keeps pointing where it did, like a head that looks ahead. */
    public Joint moved(Rot turn, double px, double py, double pz) {
        double[] v = turn.apply(x - px, y - py, z - pz);
        return new Joint((float) (px + v[0]), (float) (py + v[1]), (float) (pz + v[2]), rot);
    }

    public Joint shifted(double dx, double dy, double dz) {
        return new Joint((float) (x + dx), (float) (y + dy), (float) (z + dz), rot);
    }
}
