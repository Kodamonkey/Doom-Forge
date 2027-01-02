package dev.doomforge.playtest;

import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.core.SilentStrike;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Gift;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

/** With the new core: every gesture of the sword by itself, with and without armour, from outside and through the player's eyes, and how it waits. */
final class GestureScenes {
    /** Pictures of a gesture: one a tick. */
    private static final int AFTER = 3;

    /**
     * @param contact the tick it lands in
     * @param ticks   how long it lasts in the game
     */
    private record Gesture(String name, String clip, int contact, int ticks) {}

    private static final List<Gesture> GESTURES = List.of(new Gesture("answer", CombatClips.ANSWER, 2, 9), new Gesture("dash", CombatClips.DASH_HIT, 3, 11),
            new Gesture("roll", CombatClips.ROLL_HIT, 3, 10), new Gesture("launch", CombatClips.LAUNCH, 4, 13), new Gesture("air-1", CombatClips.air(0), 3, 7),
            new Gesture("air-2", CombatClips.air(1), 3, 8), new Gesture("slam", CombatClips.SLAM, 4, 12),
            new Gesture("behind", CombatClips.silent(SilentStrike.Way.BEHIND), 4, 9), new Gesture("above", CombatClips.silent(SilentStrike.Way.ABOVE), 4, 9),
            new Gesture("below", CombatClips.silent(SilentStrike.Way.LEDGE), 4, 9), new Gesture("trail", CombatClips.silent(SilentStrike.Way.TRAIL), 4, 9),
            new Gesture("wall", CombatClips.WALL_HIT, 3, 9));

    private final Playtest t;
    private final Options keys;

    GestureScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        for (Gesture gesture : GESTURES) {
            all.add(film(gesture, "side", 90, 5));
            all.add(film(gesture, "front", 150, 10));
            all.add(armoured(film(gesture, "armor", 125, 8)));
            all.add(film(gesture, "eyes", 0, 0));
        }
        all.add(edge("side", 60, 4));
        all.add(edge("back", 340, 30)); // From in front there is nothing but stone.
        all.add(armoured(edge("armor", 300, 12)));
        all.add(edge("eyes", 0, 0));
        all.add(vault("side", 90, 5));
        all.add(vault("front", 150, 10));
        all.add(armoured(vault("armor", 300, 12)));
        all.add(vault("eyes", 0, 0));
        all.add(chain("side", 90, 5, Items.IRON_SWORD));
        all.add(chain("front", 150, 10, Items.IRON_SWORD));
        all.add(chain("back", 20, 12, Items.IRON_SWORD));
        all.add(armoured(chain("armor", 125, 8, Items.IRON_SWORD)));
        all.add(armoured(chain("greatsword", 125, 8, GearItems.VESPERITE_GREATSWORD)));
        all.add(chain("daggers", 125, 8, GearItems.VESPERITE_DAGGERS));
        all.add(chain("left-handed", 210, 10, Items.IRON_SWORD).at(-9, () -> t.mainHand(HumanoidArm.LEFT)));
        all.add(chain("eyes", 0, 0, Items.IRON_SWORD));
        all.add(running());
        all.add(rest("calm", 150, false));
        all.add(rest("calm-side", 90, false));
        all.add(armoured(rest("calm-armor", 125, false)));
        all.add(rest("ready", 150, true));
        all.add(rest("ready-side", 90, true));
        all.add(armoured(rest("ready-armor", 125, true)));
        all.add(walks("walk", false));
        all.add(walks("sprint", true));
        all.add(others());
        return Scene.tagged("cuerpo", "c1", all);
    }

    private Scene scene(String name, float yaw, float pitch, ItemLike weapon) {
        return new Scene("gesture-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            int id = t.player().getId(); // A guard from the scene before goes on for ever.
            PlayerAnimations.get(id).ifPresent(left -> PlayerAnimations.stop(id, left.id()));
            t.give(0, new ItemStack(weapon));
            if (yaw != 0) {
                t.orbit(yaw, pitch, 3.4);
            }
        });
    }

    private Scene ends(Scene scene, int last) {
        return scene.at(last, () -> ArenaSettings.newCore(false));
    }

    private void play(String clip, int contact, int ticks) {
        PlayerAnimations.play(t.player().getId(), clip, contact, ticks);
    }

    private Scene film(Gesture g, String look, float yaw, float pitch) {
        Scene scene = scene(g.name + "-" + look, yaw, pitch, Items.IRON_SWORD).at(0, () -> play(g.clip, g.contact, g.ticks))
                .at(1, () -> t.check("it is playing", PlayerAnimations.get(t.player().getId()).filter(p -> p.id().equals(g.clip)).isPresent(), g.clip));
        scene.shots(t, IntStream.rangeClosed(1, g.ticks + AFTER).toArray());
        return ends(scene, g.ticks + AFTER + 2);
    }

    /** What only shows with something to hold on to: with the gift of the loose body, and stone from this block ahead to that one. */
    private Scene parkour(String name, float yaw, float pitch, int from, int to, int high) {
        return scene(name, yaw, pitch, Items.IRON_SWORD).at(-10, () -> ArenaSettings.saga(true)).at(-9, () -> t.server(p -> {
            Gifts.lend(p, List.of(Gift.LOOSE_BODY));
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-2, 0, from), feet.offset(2, high - 1, to))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE_BRICKS.defaultBlockState()));
            return null;
        }));
    }

    private void feet(String clip) {
        String shown = PlayerAnimations.feet(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("nothing");
        t.check("it is playing", shown.equals(clip), shown);
    }

    /** They take the edge, hang from it, look about, strike below and go up. */
    private Scene edge(String look, float yaw, float pitch) {
        return parkour("ledge-" + look, yaw, pitch, 2, 4, 3).at(-2, () -> t.press(keys.keyUp)).at(4, () -> t.tap(keys.keyJump))
                .at(11, () -> t.tap(keys.keyJump)).at(13, () -> t.release(keys.keyUp)).at(20, () -> feet(MobilityClips.LEDGE))
                .at(32, () -> t.tap(keys.keyAttack)).at(48, () -> t.tap(keys.keyJump)).at(51, () -> feet(MobilityClips.CLIMB_UP))
                .shots(t, 11, 12, 13, 14, 16, 20, 28, 33, 34, 35, 36, 38, 41, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 60).at(70, ArenaSettings::standard);
    }

    private Scene vault(String look, float yaw, float pitch) {
        boolean[] over = {false};
        return parkour("vault-" + look, yaw, pitch, 4, 4, 1).at(-9, () -> over[0] = false).at(-6, () -> t.press(keys.keyUp))
                .during(-5, 24, () -> t.player().setSprinting(true)).during(0, 20, () -> {
                    boolean now = PlayerAnimations.feet(t.player().getId()).filter(p -> p.id().equals(MobilityClips.VAULT)).isPresent();
                    over[0] |= now;
                    if (t.player().onGround() && !over[0] && t.player().getZ() > Math.floor(t.z) + 3) {
                        t.tap(keys.keyJump);
                    }
                }).at(24, () -> t.check("it was playing", over[0], "")).at(26, () -> t.release(keys.keyUp))
                .shots(t, IntStream.rangeClosed(1, 20).toArray()).at(40, ArenaSettings::standard);
    }

    /** From its rest, the three cuts one after the other and back to guard: all of them with the button. */
    private Scene chain(String name, float yaw, float pitch, ItemLike weapon) {
        Scene scene = scene("chain-" + name, yaw, pitch, weapon).during(0, 14, () -> t.tap(keys.keyAttack));
        scene.shots(t, IntStream.rangeClosed(1, 30).toArray());
        return ends(scene, 32);
    }

    /** The feet go on with their stride under the cuts. */
    private Scene running() {
        Scene scene = scene("chain-walking", 90, 5, Items.IRON_SWORD).at(-9, () -> t.press(keys.keyUp)).during(0, 14, () -> t.tap(keys.keyAttack));
        scene.shots(t, IntStream.rangeClosed(1, 24).toArray());
        return ends(scene, 26).at(26, () -> t.release(keys.keyUp));
    }

    private void waits(String clip) {
        String shown = PlayerAnimations.resting(t.player().getId()).orElse("nothing");
        t.check("how it waits", shown.equals(clip), shown);
    }

    /** With nobody about, or with a rival in front: a whole breath of it. */
    private Scene rest(String name, float yaw, boolean rival) {
        Scene scene = scene("rest-" + name, yaw, 8, Items.IRON_SWORD).at(-9, () -> {
            if (rival) {
                t.spawn(EntityType.HUSK, 7, 0, false);
            }
        }).at(14, () -> waits(rival ? CombatClips.READY : CombatClips.REST));
        scene.shots(t, 1, 4, 8, 12, 17, 22, 27, 32, 37, 42, 47, 52);
        return ends(scene, 54);
    }

    /** A weapon that is carried goes by the side, and the arm with the stride. */
    private Scene walks(String name, boolean fast) {
        Scene scene = scene("rest-" + name, 90, 8, Items.IRON_SWORD).at(0, () -> t.press(keys.keyUp));
        if (fast) {
            scene.during(0, 30, () -> t.player().setSprinting(true));
        }
        scene.shots(t, 0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28);
        return ends(scene.at(30, () -> t.release(keys.keyUp)).shots(t, 32, 34, 36, 40), 42);
    }

    /** A bow, an empty hand and someone crouching wait as in Minecraft, and after a strike the guard stays up. */
    private Scene others() {
        return ends(scene("rest-others", 125, 8, Items.BOW).at(4, () -> t.check("not with a bow", PlayerAnimations.resting(t.player().getId()).isEmpty(), ""))
                .at(6, () -> t.give(0, new ItemStack(Items.IRON_SWORD))).at(16, () -> waits(CombatClips.REST)).at(18, () -> t.press(keys.keyShift))
                .at(24, () -> t.check("nor crouching", PlayerAnimations.resting(t.player().getId()).isEmpty(), "")).at(26, () -> t.release(keys.keyShift))
                .at(34, () -> t.tap(keys.keyAttack)).at(60, () -> waits(CombatClips.READY)).at(150, () -> waits(CombatClips.REST))
                .shots(t, 4, 14, 17, 20, 24, 28, 33, 36, 40, 50, 60, 134, 138, 142, 148), 152);
    }

    private Scene armoured(Scene scene) {
        return scene.at(-9, () -> t.server(p -> {
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
            return null;
        }));
    }
}
