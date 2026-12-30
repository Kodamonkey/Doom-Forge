package dev.doomforge.candle.core;

import dev.doomforge.foe.core.Against;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.FaceOff;
import dev.doomforge.foe.core.FoeTable;
import dev.doomforge.foe.core.FoeTable.Row;
import java.util.List;

/** What the soldiers of the candle do to hurt. The ids name their poses. */
public final class CandleBlows {
    public static final String STUB = "candle_stub";
    /** The one that everybody draws, lights and hears as a bow. */
    public static final String ARROW = "bow";
    public static final String RING = "sergeant_bell";
    public static final String SENDS = "sergeant_order";
    /** Lower than this above its feet goes what is jumped over. */
    private static final double KNEES = 0.9;
    /** A shot whose target runs is given up from this much further than a blow. */
    private static final double FAR_SHOT = 4;

    /** It stops for whoever stands high as far as this. */
    private static final double THROWS_FROM = 9.4;

    public static final Blow THROWN = Blow.of(STUB, 16, 18, 0).shape(BlowShape.none()).advance(0).factor(4 / 6f).defences(true, false);
    public static final Attack SLASHES = Attack.of(
            Blow.of("candle_slash", 14, 0, 2.6),
            Blow.of("candle_backhand", 11, 16, 2.6).shape(BlowShape.cone(2.6, 130).above(BlowShape.HIGH_SWEEP)));
    public static final FoeTable CANDLE = FoeTable.of(Soldier.CANDLE.id(),
            Row.of(SLASHES, 1, 30),
            new Row(Attack.of(THROWN), 0, THROWS_FROM, 1, 50, Against.HIGH),
            Row.of(Attack.of(Blow.of("candle_elbow", 10, 12, 1.7).shape(BlowShape.around(1.7)).advance(0).factor(0.5f)), 4, 30)
                    .against(Against.BEHIND));

    public static final Attack KNIFE = Attack.of(Blow.of("archer_knife", 12, 16, 2.2));
    private static final Attack ARROW_USUAL = shot(38);
    private static final Attack ARROW_UP = shot(18);
    /** The bow has its own goal, that says how often. */
    public static final FoeTable ARCHER = FoeTable.of(Soldier.ARCHER.id(), Row.of(KNIFE, 1, 0),
            new Row(ARROW_USUAL, 0, ArcherMind.FAR, 1, 0), new Row(ARROW_UP, 0, ArcherMind.FAR, 1, 0, Against.HIGH));

    private static final Blow LOW = Blow.of("sergeant_staff_low", 13, 20, 2.8).shape(BlowShape.cone(2.8, 140).upTo(KNEES));
    public static final Attack THRUST = Attack.of(Blow.of("sergeant_thrust", 20, 28, 3.4).shape(BlowShape.line(3.4, 0.7))
            .power(BlowPower.UNSTOPPABLE).factor(11 / 8f));
    public static final FoeTable SERGEANT = FoeTable.of(Soldier.SERGEANT.id(),
            Row.of(Attack.of(Blow.of("sergeant_staff_high", 14, 2, 2.8).shape(BlowShape.cone(2.8, 140).above(BlowShape.HIGH_SWEEP)), LOW),
                    2, 30),
            Row.of(THRUST, 1, 70),
            Row.of(Attack.of(LOW), 4, 30).against(Against.BEHIND));
    /** Any hit cuts it. */
    public static final Attack BELL = Attack.of(Blow.of(RING, 30, 20, 0).shape(BlowShape.none().withReach(FAR_SHOT)).advance(0));
    /** An arm that points: it hurts nobody. */
    public static final Attack ORDER = Attack.of(Blow.feint(SENDS, 12).rest(8));

    public static final Blow CANDLE_DUEL = Blow.of("candle_duel", FaceOff.WARNING, 16, 2.6).power(BlowPower.STRONG).factor(8 / 6f);
    public static final String CANDLE_FEINT = "candle_feint";
    public static final Blow SERGEANT_DUEL = Blow.of("sergeant_duel", FaceOff.WARNING, 20, 2.8).power(BlowPower.STRONG).factor(11 / 8f);
    public static final String SERGEANT_FEINT = "sergeant_feint";

    public static final List<FoeTable> TABLES = List.of(CANDLE, ARCHER, SERGEANT);

    private CandleBlows() {}

    private static Attack shot(int rest) {
        return Attack.of(Blow.of(ARROW, 22, rest, 0).shape(BlowShape.none().withReach(FAR_SHOT)).advance(0).factor(5 / 4f));
    }

    /** @param high at somebody who stands high or is in the air: it hurries */
    public static Attack arrow(boolean high) { return high ? ARROW_UP : ARROW_USUAL; }
}
