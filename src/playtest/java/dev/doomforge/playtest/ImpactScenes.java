package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.client.Impact;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ImpactKind;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.client.StruckPause;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.Heading;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import net.minecraft.client.Camera;
import net.minecraft.client.Options;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What the new core draws: its three gestures, the pause of an impact and the whistle of the blade. */
final class ImpactScenes {
    private final Playtest t;
    private final Options keys;
    private int whistled;
    private int struck;

    ImpactScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        for (Heading heading : Heading.values()) {
            all.addAll(gesture("roll-" + heading.name().toLowerCase(Locale.ROOT), MobilityClips.roll(heading), 10));
        }
        all.addAll(gesture("dash-hit", CombatClips.DASH_HIT, 11));
        all.addAll(gesture("roll-hit", CombatClips.ROLL_HIT, 10));
        all.add(armoured("roll", MobilityClips.ROLL_FORWARD));
        all.add(armoured("dash-hit", CombatClips.DASH_HIT));
        all.add(rollHolding("daggers", GearItems.VESPERITE_DAGGERS.get()));
        all.add(rollHolding("greatsword", GearItems.VESPERITE_GREATSWORD.get()));
        all.add(cutRoll());
        all.add(moving("roll", MobilityClips.ROLL_FORWARD));
        all.add(moving("dash-hit", CombatClips.DASH_HIT));
        all.add(pause("none", 0).tags("core"));
        all.add(pause("critical", 1).tags("core"));
        all.add(struckFoe().tags("core"));
        all.add(view().tags("core"));
        all.add(whistle(true).tags("core"));
        all.add(whistle(false).tags("core", "c0"));
        return Scene.tagged("cuerpo", "c1", all);
    }

    private Scene scene(String name) {
        return new Scene("impact-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            int id = t.player().getId(); // A guard from the scene before goes on for ever.
            PlayerAnimations.get(id).ifPresent(left -> PlayerAnimations.stop(id, left.id()));
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
    }

    private void play(String clip) {
        PlayerAnimations.play(t.player().getId(), clip, false);
    }

    /** The same gesture from its side, from the front and through the player's eyes. */
    private List<Scene> gesture(String name, String clip, int length) {
        int[] ticks = IntStream.rangeClosed(1, length + 2).toArray();
        return List.of(
                scene(name + "-side").at(-9, () -> t.orbit(90, 5, 3.4)).at(0, () -> play(clip)).shots(t, ticks)
                        .at(length + 4, () -> ArenaSettings.newCore(false)),
                scene(name + "-front").at(-9, () -> t.orbit(150, 12, 3.4)).at(0, () -> play(clip)).shots(t, ticks)
                        .at(length + 4, () -> ArenaSettings.newCore(false)),
                scene(name + "-eyes").at(0, () -> play(clip)).shots(t, ticks).at(length + 4, () -> ArenaSettings.newCore(false)));
    }

    private Scene armoured(String name, String clip) {
        return scene(name + "-armor").at(-9, () -> {
            t.orbit(130, 8, 3.4);
            t.server(p -> {
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
                return null;
            });
        }).at(0, () -> play(clip)).shots(t, IntStream.rangeClosed(1, 11).toArray()).at(14, () -> ArenaSettings.newCore(false));
    }

    /** The weapon stays in the hand whatever its size, and so does the second blade. */
    private Scene rollHolding(String name, Item weapon) {
        return scene("roll-" + name + "-eyes").at(-9, () -> t.give(0, new ItemStack(weapon))).at(0, () -> play(MobilityClips.ROLL_FORWARD))
                .shots(t, IntStream.rangeClosed(1, 12).toArray()).at(14, () -> ArenaSettings.newCore(false));
    }

    /** Cut in its third tick, the body goes on over instead of turning back. */
    private Scene cutRoll() {
        return scene("roll-cut").at(-9, () -> t.orbit(90, 5, 3.4)).at(0, () -> play(MobilityClips.ROLL_FORWARD))
                .at(3, () -> play(CombatClips.ROLL_HIT)).shots(t, IntStream.rangeClosed(1, 12).toArray())
                .at(14, () -> ArenaSettings.newCore(false));
    }

    /** On the way somewhere, the legs go back to walking after the contact. */
    private Scene moving(String name, String clip) {
        return scene(name + "-moving").at(-9, () -> {
            t.orbit(90, 5, 3.4);
            t.press(keys.keyUp);
        }).at(0, () -> play(clip)).shots(t, IntStream.rangeClosed(1, 12).toArray()).at(14, () -> ArenaSettings.newCore(false));
    }

    /** The third hit of the combo, held as a critical would be. */
    private Scene pause(String name, int times) {
        return scene("pause-" + name).at(-9, () -> t.orbit(150, 8, 3.4)).at(0, () -> play(CombatClips.hit(2)))
                .at(5, () -> {
                    if (times > 0) {
                        Impact.landed(ImpactKind.CRITICAL, null);
                    }
                }).shots(t, IntStream.rangeClosed(4, 15).toArray()).at(18, () -> ArenaSettings.newCore(false));
    }

    /** What is hit stops too, and is on time again afterwards. */
    private Scene struckFoe() {
        Mob[] foe = new Mob[2];
        return scene("struck").at(-9, () -> {
            t.orbit(110, 8, 4.2);
            foe[0] = t.spawn(EntityType.ZOMBIE, 1.8, 0, false);
        }).at(0, () -> t.server(p -> {
            Stagger.apply(foe[0], 30);
            return null;
        })).at(3, () -> {
            foe[1] = (Mob) t.mc.level.getEntity(foe[0].getId());
            play(CombatClips.hit(2));
        }).at(8, () -> Impact.landed(ImpactKind.CRITICAL, foe[1])).shots(t, 2, 4, 6, 8, 9, 10, 11, 12, 14, 18, 20)
                .at(11, () -> t.check("what is hit is drawn late", StruckPause.partial(foe[1], 0) < -2, StruckPause.partial(foe[1], 0)))
                .at(20, () -> {
                    t.check("and then on time", StruckPause.partial(foe[1], 0) == 0, StruckPause.partial(foe[1], 0));
                    ArenaSettings.newCore(false);
                });
    }

    /** The view nods and comes back; where the player aims stays as it was. */
    private Scene view() {
        float[] seen = new float[3];
        return scene("view").at(-9, () -> t.mc.options.damageTiltStrength().set(1.0)).at(0, () -> {
            seen[2] = t.player().getXRot();
            play(CombatClips.hit(0));
        }).at(3, () -> Impact.landed(ImpactKind.CRITICAL, null)).during(4, 6, () -> {
            seen[0] = Math.max(seen[0], camera().getXRot() - t.player().getXRot());
            seen[1] = Math.min(seen[1], camera().getRoll());
        }).at(9, () -> {
            t.check("the view nods, within its limits", seen[0] > 0.3 && seen[0] <= 1.5, seen[0]);
            t.check("to the side of the blow, the left", seen[1] < -0.2 && seen[1] >= -1.5, seen[1]);
            t.check("and comes back", Math.abs(camera().getXRot() - t.player().getXRot()) < 0.01, camera().getXRot());
            t.check("the aim has not moved", t.player().getXRot() == seen[2], t.player().getXRot());
            ArenaSettings.newCore(false);
        });
    }

    private Camera camera() {
        return t.mc.gameRenderer.getMainCamera();
    }

    /** With the new core the blade is heard one tick before the hit lands, and without it as it does. */
    private Scene whistle(boolean on) {
        int[] tick = {0};
        return scene(on ? "whistle" : "whistle-before").at(-9, () -> {
            ArenaSettings.newCore(on);
            whistled = -1;
            struck = -1;
        }).at(-1, t::forgetSounds).at(0, () -> t.tap(keys.keyAttack)).during(0, 14, () -> {
            if (whistled < 0 && t.heard(CombatSounds.SLASH)) {
                whistled = tick[0];
            }
            ComboState combo = CombatAttachments.data(t.player()).combo;
            // This runs before the combo: what is heard now came from the tick before.
            if (struck < 0 && combo.active() && AnimClock.ticks() - 1 - combo.hitStart() == combo.hit().impactTick()) {
                struck = tick[0];
            }
            tick[0]++;
        }).at(15, () -> {
            t.check(on ? "the blade is heard a tick before it lands" : "the blade is heard as it lands",
                    whistled >= 0 && struck - whistled == (on ? 1 : 0), whistled + " and " + struck);
            ArenaSettings.newCore(false);
        });
    }
}
