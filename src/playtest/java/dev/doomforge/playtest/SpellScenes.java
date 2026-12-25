package dev.doomforge.playtest;

import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.client.PlayerAnimations.Playing;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Spell;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The hands that cast: every gesture seen from inside and from outside. */
final class SpellScenes {
    /** Entry, V, fusion, growth and hold of Convergence. */
    private static final int[] CONVERGENCE = {1, 2, 4, 8, 11, 13, 17, 19, 20, 21, 24, 28, 33, 40, 50};
    private static final int CONVERGENCE_CAST = 52;
    private static final int DAY = 6000;
    private static final int NIGHT = 18000;
    private final Playtest t;
    private Supplier<PlayerSkin> ownSkin;

    SpellScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return List.of(bolt("hand-bolt"), body(bolt("hand-bolt-body"), 140), tap("hand-aegis", SorceryKeys.AEGIS, Spell.AEGIS, 20),
                body(tap("hand-aegis-body", SorceryKeys.AEGIS, Spell.AEGIS, 20), 140),
                tap("hand-repulsion", SorceryKeys.REPULSION, Spell.REPULSION, 14),
                body(tap("hand-repulsion-body", SorceryKeys.REPULSION, Spell.REPULSION, 14), 140),
                farness("hand-farness"), body(farness("hand-farness-body"), 140), convergence("hand-convergence"),
                body(convergence("hand-convergence-body"), 140), body(convergence("hand-convergence-side"), 70),
                night(convergence("hand-convergence-night")),
                holding(bolt("hand-sword"), Items.IRON_SWORD, Items.AIR, true),
                holding(convergence("hand-sword-convergence"), Items.IRON_SWORD, Items.AIR, true),
                body(holding(convergence("hand-sword-body"), Items.IRON_SWORD, Items.AIR, true), 220),
                holding(farness("hand-item"), Items.TORCH, Items.SHIELD, true),
                holding(tap("hand-other-item", SorceryKeys.REPULSION, Spell.REPULSION, 14), Items.AIR, Items.SHIELD, false),
                leftHanded(convergence("hand-left")), leftHanded(holding(bolt("hand-left-sword"), Items.IRON_SWORD,
                        Items.AIR, true)),
                slim(convergence("hand-slim")), walking(), invisible(), cutShort());
    }

    private int me() {
        return t.player().getId();
    }

    private String playing() {
        return PlayerAnimations.get(me()).map(Playing::id).orElse("nothing");
    }

    private void play(String clip) {
        PlayerAnimations.play(me(), clip, SpellClips.offHand(t.player()));
    }

    private Scene bolt(String name) {
        return new Scene(name).at(0, () -> t.press(SorceryKeys.BOLT)).shots(t, 1, 2, 3, 5, 12, 21)
                .at(20, () -> t.check("holding the key charges", playing().equals(SpellClips.charge(Spell.BOLT)), playing()))
                .at(22, () -> t.release(SorceryKeys.BOLT)).shots(t, 23, 24, 25, 26, 28, 31, 33, 35, 37, 39)
                .at(24, this::boltLeavesTheCastingHand)
                .at(24, () -> t.check("letting go casts", playing().equals(SpellClips.cast(Spell.BOLT)), playing()))
                .at(40, () -> t.check("the gesture ends", playing().equals("nothing"), playing()));
    }

    /** The player looks towards +z, so the right hand is towards -x. */
    private void boltLeavesTheCastingHand() {
        double side = t.server(p -> p.serverLevel().getEntitiesOfClass(ArcaneBolt.class, p.getBoundingBox().inflate(40))
                .stream().mapToDouble(b -> b.getX() - p.getX()).findFirst().orElse(0));
        boolean left = PlayerAnimations.get(me()).filter(p -> p.offHand() == (t.player().getMainArm() == HumanoidArm.RIGHT))
                .isPresent();
        t.check("the bolt leaves the hand that casts", left ? side > 0.1 : side < -0.1, side);
    }

    private Scene tap(String name, KeyMapping key, Spell spell, int length) {
        return new Scene(name).at(0, () -> t.tap(key)).shots(t, 1, 2, 3, 4, 5, 6, 8, 11, length - 2, length, length + 2,
                length + 4, length + 7)
                .at(3, () -> t.check("the key plays its gesture", playing().equals(SpellClips.cast(spell)), playing()))
                .at(length + 6, () -> t.check("the gesture ends", playing().equals("nothing"), playing()));
    }

    private Scene farness(String name) {
        String clip = SpellClips.charge(Spell.FARNESS);
        return new Scene(name).at(0, () -> play(clip)).shots(t, 1, 2, 3, 4, 6, 20, 36, 66, 75, 77, 78, 79, 81, 83, 85, 87, 90)
                .at(74, () -> t.check("held for as long as needed", playing().equals(clip), playing()))
                .at(76, () -> play(SpellClips.cast(Spell.FARNESS)));
    }

    private Scene convergence(String name) {
        return new Scene(name).at(0, () -> play(SpellClips.charge(Spell.CONVERGENCE))).shots(t, CONVERGENCE)
                .at(CONVERGENCE_CAST, () -> play(SpellClips.cast(Spell.CONVERGENCE)))
                .shots(t, 53, 54, 55, 56, 58, 61, 65, 70, 73, 75, 77, 80);
    }

    /** The client hears the time once a second: the day comes back early enough for the next scene. */
    private Scene night(Scene scene) {
        int end = scene.lastTick() + 1;
        return scene.at(-9, () -> time(NIGHT)).at(end, () -> time(DAY)).at(end + 20, () -> { });
    }

    private void time(int ticks) {
        t.server(p -> {
            p.serverLevel().setDayTime(ticks);
            return null;
        });
    }

    private Scene body(Scene scene, float yaw) {
        return scene.at(-9, () -> t.orbit(yaw, 10, 4));
    }

    private Scene holding(Scene scene, Item main, Item off, boolean offHandCasts) {
        return scene.at(-10, () -> t.server(p -> {
            p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(main));
            p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(off));
            return null;
        })).at(4, () -> t.check(offHandCasts ? "the free hand casts" : "the empty main hand casts",
                PlayerAnimations.get(me()).filter(p -> p.offHand() == offHandCasts).isPresent(), playing()));
    }

    private Scene leftHanded(Scene scene) {
        return scene.at(-9, () -> t.mainHand(HumanoidArm.LEFT));
    }

    /** The playtest's player has a wide skin: lends it a slim one of the game's own for the scene. */
    private Scene slim(Scene scene) {
        scene.at(-9, () -> {
            PlayerSkin alex = new PlayerSkin(ResourceLocation.withDefaultNamespace("textures/entity/player/slim/alex.png"),
                    null, null, null, PlayerSkin.Model.SLIM, true);
            ownSkin = skin(() -> alex);
            t.check("a slim skin", t.player().getSkin().model() == PlayerSkin.Model.SLIM, t.player().getSkin().model());
        });
        return scene.at(scene.lastTick() + 1, () -> skin(ownSkin));
    }

    @SuppressWarnings("unchecked")
    private Supplier<PlayerSkin> skin(Supplier<PlayerSkin> skin) {
        try {
            var field = PlayerInfo.class.getDeclaredField("skinLookup");
            field.setAccessible(true);
            PlayerInfo info = t.mc.getConnection().getPlayerInfo(t.player().getUUID());
            var before = (Supplier<PlayerSkin>) field.get(info);
            field.set(info, skin);
            return before;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The legs walk under a gesture. */
    private Scene walking() {
        return body(new Scene("hand-walking"), 120).at(-6, () -> t.press(t.mc.options.keyUp))
                .at(0, () -> play(SpellClips.charge(Spell.CONVERGENCE))).shots(t, 3, 6, 9, 12, 26, 29, 32, 35);
    }

    /** A sword hit in the middle of a gesture: the hand sinks, it does not vanish. */
    private Scene cutShort() {
        return holding(new Scene("hand-cut-short"), Items.IRON_SWORD, Items.AIR, true)
                .at(0, () -> play(SpellClips.charge(Spell.CONVERGENCE)))
                .at(12, () -> t.press(t.mc.options.keyAttack)).at(13, () -> t.release(t.mc.options.keyAttack))
                .shots(t, 11, 12, 13, 14, 15, 16, 18, 22);
    }

    private Scene invisible() {
        return new Scene("hand-invisible").at(-10, () -> t.server(p -> p.addEffect(
                new MobEffectInstance(MobEffects.INVISIBILITY, 400, 0, false, false))))
                .at(0, () -> play(SpellClips.charge(Spell.CONVERGENCE))).shots(t, 8, 30);
    }
}
