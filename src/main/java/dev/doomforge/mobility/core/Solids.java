package dev.doomforge.mobility.core;

import java.util.List;

/** The solid parts of the blocks around a player. Creatures are none. */
public interface Solids {
    /**
     * One of them.
     *
     * @param firm hands can hold on to it: not a fence, a thin wall or some bars
     */
    record Solid(double x0, double y0, double z0, double x1, double y1, double z1, boolean firm) {
        public boolean meets(double x0, double y0, double z0, double x1, double y1, double z1) {
            return this.x0 < x1 && this.x1 > x0 && this.y0 < y1 && this.y1 > y0 && this.z0 < z1 && this.z1 > z0;
        }
    }

    /** Those that reach into this space; touching it is not enough. */
    List<Solid> in(double x0, double y0, double z0, double x1, double y1, double z1);
}
