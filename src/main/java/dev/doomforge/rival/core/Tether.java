package dev.doomforge.rival.core;

/**
 * How far a rival has been drawn from where its fight began. Only what it goes after an opponent who runs counts: neither
 * what it walks up to one who stands still, nor what it backs off itself. Asked once a tick.
 */
public final class Tether {
    private boolean tied;
    private double x;
    private double z;
    /** Where it was the last time. */
    private double wasX;
    private double wasZ;
    /** The nearest that its opponent has been to where it is tied. Whatever they are beyond that, they have run. */
    private double near;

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
            near = Math.hypot(foeX - x, foeZ - z);
        } else {
            double before = Math.hypot(wasX - x, wasZ - z);
            double after = Math.hypot(nowX - x, nowZ - z);
            boolean leaves = (nowX - wasX) * (wasX - foeX) + (nowZ - wasZ) * (wasZ - foeZ) > 0;
            if (leaves && after > before) {
                double pulled = 1 - before / after;
                double away = Math.hypot(foeX - x, foeZ - z);
                x += (nowX - x) * pulled;
                z += (nowZ - z) * pulled;
                near += Math.hypot(foeX - x, foeZ - z) - away; // It is the tie that has moved, not they.
            }
        }
        wasX = nowX;
        wasZ = nowZ;
        double away = Math.hypot(foeX - x, foeZ - z);
        near = Math.min(near, away);
        return Math.min(Math.hypot(nowX - x, nowZ - z), away - near);
    }
}
