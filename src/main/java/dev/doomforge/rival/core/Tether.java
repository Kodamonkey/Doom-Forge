package dev.doomforge.rival.core;

/**
 * How far a rival has been drawn from where its fight began. Only the ground it gains going after its opponent counts:
 * whoever runs from it is let go, but one that backs off itself takes the fight with it. Asked once a tick.
 */
public final class Tether {
    private boolean tied;
    private double x;
    private double z;
    /** Where it was the last time. */
    private double wasX;
    private double wasZ;

    /** The next fight begins where it is by then. */
    public void untie() { tied = false; }

    public boolean tied() { return tied; }

    /** Where it is tied now. */
    public double x() { return x; }

    public double z() { return z; }

    /**
     * It is here, and its opponent there.
     *
     * @return blocks it has strayed
     */
    public double strays(double nowX, double nowZ, double foeX, double foeZ) {
        if (!tied) {
            tied = true;
            x = nowX;
            z = nowZ;
        } else {
            double before = Math.hypot(wasX - x, wasZ - z);
            double after = Math.hypot(nowX - x, nowZ - z);
            boolean leaves = (nowX - wasX) * (wasX - foeX) + (nowZ - wasZ) * (wasZ - foeZ) > 0;
            if (leaves && after > before) {
                double pulled = 1 - before / after;
                x += (nowX - x) * pulled;
                z += (nowZ - z) * pulled;
            }
        }
        wasX = nowX;
        wasZ = nowZ;
        return Math.hypot(nowX - x, nowZ - z);
    }
}
