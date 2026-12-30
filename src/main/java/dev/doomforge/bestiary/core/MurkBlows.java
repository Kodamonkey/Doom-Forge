package dev.doomforge.bestiary.core;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.FoeTable;
import dev.doomforge.foe.core.FoeTable.Row;
import dev.doomforge.foe.core.Lunge;
import java.util.List;

/** The blows of the creatures of the fog. The ids name their poses. */
public final class MurkBlows {
    public static final FoeTable CINDERLING = FoeTable.of("cinderling",
            new Row(Attack.of(Blow.of("cinderling_leap", 9, 14, 1).leap(0.85, 0.36, 12)), 0, 4, 1, 30));
    /** The rest is also how long it stays open. */
    public static final FoeTable SLAG_SENTINEL = FoeTable.of("slag_sentinel", Row.of(Attack.of(
            Blow.of("slag_hammer", 18, 24, 2.9).shape(BlowShape.cone(2.9, 70)).advance(0.3).lock(5)), 1, 30));
    /** It chooses its own moment, from behind. */
    public static final FoeTable STALKER = FoeTable.of("stalker",
            Row.of(Attack.of(Blow.of("stalker_rake", 14, 18, 2.4).advance(1.2)), 1, 0));
    /** Its orbs do the harm; it floats where it can shoot. */
    public static final FoeTable LANTERN_WRAITH = FoeTable.of("lantern_wraith", new Row(Attack.of(
            new Blow("wraith_orbs", 16, Volley.TICKS, Volley.TIRED, 0, BlowShape.none(), 0, Lunge.NONE, BlowPower.MAGIC, false,
                    false, false, Blow.OWN_DAMAGE, 1)), 0, 16, 1, 0));

    public static final List<FoeTable> TABLES = List.of(CINDERLING, SLAG_SENTINEL, STALKER, LANTERN_WRAITH);

    private MurkBlows() {}
}
