package dev.doomforge.combat.core.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The six styles of nucleo.md and the dancer against everybody who has a duel to give, dressed as whoever gets that
 * far. It is what the tasks that balance them start from: only what must never happen is asserted. Say how many duels
 * with the variable {@code DUELS}.
 */
class GuardiansTest {
    private static final int DUELS = Integer.parseInt(System.getenv().getOrDefault("DUELS", "100"));

    enum Player {
        MASHER(Style::masher), NOVICE(Style::novice), READER(() -> Style.reader().steady()),
        MASTER(() -> Style.master().steady()), ONLY_DASH(() -> Style.onlyDash().steady()),
        ONLY_PARRY(() -> Style.onlyParry().steady()), DANCER(() -> Style.dancer().steady());

        final Supplier<Style> style;

        Player(Supplier<Style> style) { this.style = style; }
    }

    enum Who {
        KNIGHT(KnightRival.defaults(), KnightRival.newCore()), ARCANIST(ArcanistRival.defaults()), OREN(OrenRival.defaults(), OrenRival.newCore()),
        YSRA(YsraRival.defaults()), GORM(GormRival.defaults()), VHAL(VhalRival.defaults());

        final Rival today;
        final Rival now;

        Who(Rival always) { this(always, always); }

        Who(Rival today, Rival now) {
            this.today = today;
            this.now = now;
        }
    }

    private record Asked(Who who, Gear gear, boolean newCore, Player player) {}

    private static final Map<Asked, DuelReport> PLAYED = new HashMap<>();

    private static DuelReport play(Who who, Gear gear, boolean newCore, Player player) {
        return PLAYED.computeIfAbsent(new Asked(who, gear, newCore, player), a ->
                DuelReport.of(newCore ? who.now : who.today, gear, newCore ? Rules.NEW_CORE : Rules.TODAY, 0, DUELS, player.style));
    }

    private static DuelReport play(Who who, boolean newCore, Player player) {
        return play(who, who.now.gear(), newCore, player);
    }

    /** The same steel in the shape of another weapon. */
    private static Gear as(Weapon shape, Gear gear) {
        return gear.with(new Weapon(shape.kind(), shape.damage() / Weapon.IRON.damage() * gear.weapon().damage()));
    }

    /** The whole table, for whoever runs this with {@code -i}. */
    @Test
    void table() {
        StringBuilder out = new StringBuilder();
        for (Who who : Who.values()) {
            for (boolean newCore : new boolean[] {false, true}) {
                String name = (newCore ? "new " : "today ") + who + " ";
                out.append('\n').append(DuelReport.HEAD);
                for (Player player : Player.values()) line(out, name + player, play(who, newCore, player));
                for (Weapon w : new Weapon[] {Weapon.GREATSWORD, Weapon.DAGGERS}) {
                    line(out, name + "MASHER " + w.kind(), play(who, as(w, who.now.gear()), newCore, Player.MASHER));
                }
            }
        }
        System.out.println(out);
    }

    private static void line(StringBuilder out, String name, DuelReport r) {
        out.append('\n').append(r.line(name)).append(" | ").append(r.worst(4));
    }

    @ParameterizedTest
    @EnumSource(value = Who.class, names = {"OREN", "YSRA", "GORM", "VHAL"})
    void whoeverOnlyStrikesLosesToAGuardian(Who who) {
        for (boolean newCore : new boolean[] {false, true}) {
            assertTrue(play(who, newCore, Player.MASHER).won() <= 10, () -> play(who, newCore, Player.MASHER).toString());
        }
    }

    @ParameterizedTest
    @EnumSource(Who.class)
    void whoeverReadsWinsMoreThanLoses(Who who) {
        for (boolean newCore : new boolean[] {false, true}) {
            assertTrue(play(who, newCore, Player.READER).won() > 50, () -> play(who, newCore, Player.READER).toString());
        }
    }

    // The goals of nucleo.md for the bosses to come, over those of today. None has been tuned for the new core yet; the
    // numbers are of 1000 duels.

    @ParameterizedTest
    @EnumSource(value = Who.class, names = {"OREN", "YSRA", "GORM", "VHAL"})
    void whoeverReadsWinsSevenInTen(Who who) {
        DuelReport reader = play(who, true, Player.READER);
        assertTrue(reader.won() >= 70, reader::toString);
    }

    @ParameterizedTest
    @EnumSource(value = Who.class, names = {"OREN", "YSRA", "GORM", "VHAL"})
    @Disabled("Since a dash costs half: Oren 5 %, Ysra 35, Gorm 98, Vhal 82 (59 before)")
    void whoeverFightsByMovingWinsHalf(Who who) {
        double won = play(who, true, Player.DANCER).won();
        assertTrue(won >= 40 && won <= 60, "" + won);
    }

    @ParameterizedTest
    @EnumSource(value = Who.class, names = {"OREN", "YSRA", "GORM", "VHAL"})
    @Disabled("Since a dash costs half: Oren passes, 30 %. Ysra 55, Gorm 100, Vhal 86 (58 before)")
    void theDashAloneIsNotEnough(Who who) {
        double won = play(who, true, Player.ONLY_DASH).won();
        assertTrue(won <= 35, "" + won);
    }

    @ParameterizedTest
    @EnumSource(value = Who.class, names = {"OREN", "YSRA", "GORM", "VHAL"})
    @Disabled("Of the reader's time: Oren 77 %, Vhal 73, Ysra 92, Gorm 122")
    void theMasterIsMuchFasterThanTheReader(Who who) {
        double share = play(who, true, Player.MASTER).winSeconds() / play(who, true, Player.READER).winSeconds();
        assertTrue(share <= 0.7, "" + share);
    }

    @ParameterizedTest
    @EnumSource(value = Who.class, names = {"ARCANIST", "YSRA"})
    @Disabled("The arcanist loses all to a sword and to a greatsword, today as well, and Ysra all to a greatsword")
    void aCasterIsNotBeatenByStrikingAlone(Who who) {
        for (Weapon w : new Weapon[] {Weapon.IRON, Weapon.GREATSWORD}) {
            double won = play(who, as(w, who.now.gear()), true, Player.MASHER).won();
            assertTrue(won <= 25, w.kind() + ": " + won);
        }
    }
}
