package dev.doomforge.ruin.core;

/** A bowl of ash in the fog, with roots that close over it like ribs and the heart, still sealed, in the middle. */
final class HeartHollow {
    private static final double RIM = 13.5;
    private static final int DEEP = 4;

    private final Draft d;
    private final Canvas c;

    private HeartHollow(long seed) {
        d = new Draft(RuinKind.HEART_HOLLOW, seed);
        c = d.canvas;
    }

    static RuinPlan draw(long seed) {
        return new HeartHollow(seed).draw();
    }

    private RuinPlan draw() {
        bowl();
        int ribs = d.between(6, 8);
        double first = d.random.nextDouble() * Math.PI;
        for (int i = 0; i < ribs; i++) {
            rib(first + i * 2 * Math.PI / ribs + (d.random.nextDouble() - 0.5) * 0.35);
        }
        for (int i = 0; i < 9; i++) {
            creeper(d.random.nextDouble() * 2 * Math.PI);
        }
        heart();
        around();
        return d.done(null);
    }

    /** Height of the floor of the bowl: -4 around the heart, 0 at the rim. */
    private int depth(double x, double z) {
        double r = Math.hypot(x, z) / RIM;
        double uneven = (d.grain.at(x / 4, 5, z / 4) - 0.5) * (r > 0.45 ? 0.9 : 0);
        return -(int) Math.round(Math.max(0, DEEP * Math.min(1, 1.35 * (1 - r * r)) + uneven));
    }

    private void bowl() {
        for (int x = -14; x <= 14; x++) {
            for (int z = -14; z <= 14; z++) {
                if (Math.hypot(x, z) > RIM) {
                    continue;
                }
                int floor = depth(x, z);
                for (int y = floor; y <= 12; y++) {
                    c.put(x, y, z, Mat.AIR);
                }
                c.put(x, floor - 1, z, Mat.ASH);
                c.put(x, floor - 2, z, Mat.ASH);
                c.put(x, floor - 3, z, Mat.ROUGH);
                for (int y = floor - 4; y >= -6; y--) {
                    c.put(x, y, z, Mat.SOIL);
                }
            }
        }
    }

    /** Out of the ground beyond the rim, up, and down again over the middle; some have lost their tip. */
    private void rib(double angle) {
        double out = 14.5 + d.random.nextDouble() * 1.5;
        double high = 6.5 + d.random.nextDouble() * 3.5;
        double in = 3.4 + d.random.nextDouble() * 1.6;
        double end = d.chance(0.3) ? 0.45 + d.random.nextDouble() * 0.25 : 1;
        double sway = (d.random.nextDouble() - 0.5) * 0.5;
        for (double t = 0; t <= end; t += 0.012) {
            // A cubic curve: foot, straight up, over, and a tip that hooks down.
            double u = 1 - t;
            double r = u * u * u * out + 3 * u * u * t * (out + 1.0) + 3 * u * t * t * (in + 5) + t * t * t * in;
            double y = u * u * u * -4 + 3 * u * u * t * high * 1.15 + 3 * u * t * t * high * 1.35 + t * t * t * (high * 0.45);
            double a = angle + sway * t;
            double thick = 1.35 * (1 - t) + 0.3;
            stroke(r * Math.cos(a), y, r * Math.sin(a), thick, t < 0.33 || t > 0.85 ? -1 : Cell.sideOf(Math.cos(a), Math.sin(a)));
        }
    }

    private void stroke(double x, double y, double z, double thick, int lies) {
        int reach = (int) Math.ceil(thick);
        for (int i = -reach; i <= reach; i++) {
            for (int j = -reach; j <= reach; j++) {
                for (int h = -reach; h <= reach; h++) {
                    int bx = (int) Math.round(x) + i;
                    int by = (int) Math.round(y) + h;
                    int bz = (int) Math.round(z) + j;
                    if (Math.sqrt(sq(bx - x) + sq(by - y) + sq(bz - z)) <= Math.max(0.6, thick)) {
                        c.put(bx, by, bz, Mat.ROOT, Math.max(0, lies), lies < 0);
                    }
                }
            }
        }
    }

    private static double sq(double a) {
        return a * a;
    }

    /** A root along the floor, half in it: seen, but never in the way of a fight. */
    private void creeper(double angle) {
        double r = 13;
        double a = angle;
        int length = d.between(6, 11);
        for (int i = 0; i < length * 2 && r > 2; i++) {
            int x = (int) Math.round(r * Math.cos(a));
            int z = (int) Math.round(r * Math.sin(a));
            for (int y = 1; y >= -8; y--) {
                if (c.mat(x, y, z) == Mat.ASH) {
                    c.put(x, y, z, Mat.ROOT, Cell.sideOf(Math.cos(a), Math.sin(a)), false);
                    break;
                }
            }
            r -= 0.5;
            a += (d.random.nextDouble() - 0.5) * 0.16;
        }
    }

    private void heart() {
        int floor = depth(0, 0);
        c.put(0, floor, 0, Mat.ROOT);
        for (int s = 0; s < 4; s++) {
            c.put(Cell.stepX(s), floor - 1, Cell.stepZ(s), Mat.ROOT, s, false);
            c.put(2 * Cell.stepX(s), floor - 1, 2 * Cell.stepZ(s), Mat.ROOT, s, false);
        }
        c.keep(0, floor, 0);
        d.mark(Mark.of(Mark.Kind.HEART, 0, floor + 1, 0, 0));
    }

    /** Ash blown out of the bowl, and the stele of whoever came to see where the smoke went. */
    private void around() {
        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                double r = Math.hypot(x, z);
                if (r > RIM && r < RIM + 5 * d.grain.at(x / 3.0, 33, z / 3.0) + 0.6) {
                    c.groundTo(x, z, Mat.ASH);
                }
            }
        }
        for (int x = 3; x <= 5; x++) {
            for (int y = 0; y <= 4; y++) {
                c.put(x, y, 14, Mat.AIR);
                c.put(x, y, 15, Mat.AIR);
            }
            c.put(x, -1, 14, Mat.ROUGH);
            c.put(x, -1, 15, Mat.ROUGH);
        }
        d.mark(Mark.of(Mark.Kind.STELE, 4, 0, 14, 2, "hollow"));
    }
}
