package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.combat.core.sim.KnightRival;
import dev.doomforge.combat.core.sim.PlayerSim;
import dev.doomforge.combat.core.sim.Rules;
import dev.doomforge.combat.core.sim.Style;
import dev.doomforge.combat.core.sim.Weapon;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * With the rules of {@link Duel}, {@link PlayerSim} is {@code Duel}: the same seeds give the same duels, to the last
 * tick and the last bit of health. The tolerance is none.
 */
class PlayerSimTest {
    private static final int DUELS = 2000;
    private static final float IRON_ARMOR = 15;

    private static void same(Weapon weapon, Duel.Weapon before, Supplier<Style> style, Supplier<Duel.Style> styleBefore) {
        assertEquals(before.damage(), weapon.damage());
        for (int i = 0; i < DUELS; i++) {
            long seed = i * 7919L;
            Duel d = new Duel(true, before, IRON_ARMOR, seed);
            boolean won = d.run(styleBefore.get());
            PlayerSim p = new PlayerSim(KnightRival.defaults(), weapon, IRON_ARMOR, Rules.DUEL, seed);
            assertEquals(won, p.run(style.get()), () -> weapon + " " + seed);
            assertEquals(List.of(d.now - 1000, d.health, d.foe, d.hurtBy, d.landed, d.blocked, d.breaks, d.parriedBack),
                    List.of((long) p.ticks(), p.health(), p.foeHealth(), p.tally.hurtBy, p.tally.landed, p.tally.blocked,
                            p.tally.breaks, p.tally.parriedBack), () -> weapon + " " + seed);
        }
    }

    @Test
    void theReaderOfDuel() {
        same(Weapon.IRON, Duel.Weapon.IRON, Style::reader, () -> new Styles.Reader(6));
        same(Weapon.DAGGERS, Duel.Weapon.DAGGERS, Style::reader, () -> new Styles.Reader(6));
        same(Weapon.GREATSWORD, Duel.Weapon.GREATSWORD, Style::reader, () -> new Styles.Reader(6));
    }

    @Test
    void theMasherOfDuel() {
        same(Weapon.IRON, Duel.Weapon.IRON, Style::masher, Styles::masher);
        same(Weapon.STONE, Duel.Weapon.STONE, Style::masher, Styles::masher);
        same(Weapon.DIAMOND, Duel.Weapon.DIAMOND, Style::masher, Styles::masher);
        same(Weapon.DAGGERS, Duel.Weapon.DAGGERS, Style::masher, Styles::masher);
        same(Weapon.GREATSWORD, Duel.Weapon.GREATSWORD, Style::masher, Styles::masher);
    }

    @Test
    void whoeverNeverFails() {
        same(Weapon.IRON, Duel.Weapon.IRON, Style::flawless, Styles.Flawless::new);
    }
}
