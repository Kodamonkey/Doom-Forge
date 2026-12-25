package dev.doomforge.ruin.foundry.core;

import dev.doomforge.ruin.core.TrapPlan;
import dev.doomforge.ruin.core.TrapPlan.Group;

/** Who waits in each room. The way down goes from the simplest fight to the one that needs everything. */
public enum Garrison {
    /** First fight of the way down: a pack in the open. */
    GALLERY(TrapPlan.of(9, new Group("doomforge:cinderling", 3))),
    /** The same with somebody who takes care of them. */
    GALLERY_DEEP(TrapPlan.of(9, new Group("doomforge:cinderling", 2), new Group("doomforge:lantern_wraith", 1))),
    BARRACKS(TrapPlan.of(8, new Group("doomforge:cinderling", 4))),
    BARRACKS_DEEP(TrapPlan.of(8, new Group("doomforge:stalker", 1), new Group("doomforge:cinderling", 2))),
    /** They run through the fire to get to the player. */
    JETS(TrapPlan.of(20, new Group("doomforge:cinderling", 2))),
    /** Shoots from the far edge while the player jumps. */
    PIT(TrapPlan.of(14, new Group("doomforge:lantern_wraith", 1))),
    TREASURE(TrapPlan.of(6, new Group("doomforge:slag_sentinel", 1), new Group("doomforge:lantern_wraith", 1))),
    CRUCIBLE(TrapPlan.of(7, new Group("doomforge:slag_sentinel", 1))),
    CRUCIBLE_DEEP(TrapPlan.of(7, new Group("doomforge:slag_sentinel", 1), new Group("doomforge:cinderling", 2))),
    GORM(TrapPlan.of(13, new Group("doomforge:gorm", 1)));

    public final TrapPlan plan;

    Garrison(TrapPlan plan) {
        this.plan = plan;
    }
}
