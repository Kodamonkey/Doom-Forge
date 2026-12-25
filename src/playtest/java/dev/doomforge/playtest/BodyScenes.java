package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.net.PlayerAnimPayload;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.MobilityKeys;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;

/** How the player's body moves. */
final class BodyScenes {
    private static final String JOINTS = "doomforge_playtest:joints";
    private final Playtest t;
    private final Options keys;
    private boolean seen;
    private boolean landed;
    private RemotePlayer other;

    BodyScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        return List.of(joints("joints", false), joints("joints-armor", true), idle(), walk(), sprint(), crouch(),
                walkBack(), strafe(), jump(), bow(), shieldAndCrossbow(), horse(), boat(),
                dash("dash-forward", 90, null, MobilityClips.DASH_FORWARD),
                dash("dash-back", 90, keys.keyDown, MobilityClips.DASH_BACK),
                dash("dash-left", 180, keys.keyLeft, MobilityClips.DASH_LEFT),
                dash("dash-right", 180, keys.keyRight, MobilityClips.DASH_RIGHT), dashRunning(), dashThenHit(),
                doubleJump(), landing("land-light", 2, false), landing("land-hard", 3, false),
                landing("land-damage", 7, true), landingInAHit(), landingWithWings(),
                combo("body-combo-front", 150), combo("body-combo-side", 90), combo("body-combo-back", 20),
                comboEyes(), comboWalking(), comboLeft(), others());
    }

    private String playing() {
        return playing(t.player());
    }

    private static String playing(Player player) {
        return PlayerAnimations.get(player.getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }

    /** A picture in each tick of a stretch. */
    private Scene film(Scene scene, int from, int to) {
        return scene.shots(t, IntStream.rangeClosed(from, to).toArray());
    }

    private Scene idle() {
        return new Scene("body-idle").at(-10, () -> t.orbit(150, 8, 3.2)).shots(t, 0, 17, 35).at(36, () -> {
            t.orbit(90, 5, 3.2);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).shots(t, 44);
    }

    private Scene walk() {
        return film(film(new Scene("body-walk").at(-10, () -> {
            t.orbit(90, 5, 3.2);
            t.press(keys.keyUp);
        }), 6, 17).at(18, () -> t.orbit(150, 8, 3.2)), 20, 27);
    }

    private Scene sprint() {
        return film(film(new Scene("body-sprint").at(-10, () -> {
            t.orbit(90, 5, 3.2);
            t.press(keys.keyUp);
        }).during(-9, 27, () -> t.player().setSprinting(true)), 6, 17).at(18, () -> t.orbit(150, 8, 3.2)), 20, 27);
    }

    private Scene crouch() {
        return new Scene("body-crouch").at(-10, () -> {
            t.orbit(90, 5, 3.2);
            t.press(keys.keyShift);
        }).shots(t, 0).at(1, () -> t.press(keys.keyUp)).shots(t, 8, 12, 16, 20, 24, 28, 32, 36)
                .at(37, () -> t.orbit(150, 8, 3.2)).shots(t, 40, 45, 50);
    }

    /** With a sword the body keeps facing ahead, so the legs have to walk the other way. */
    private Scene walkBack() {
        return film(new Scene("body-back").at(-10, () -> {
            t.orbit(90, 5, 3.2);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.press(keys.keyDown);
        }), 4, 15);
    }

    private Scene strafe() {
        return film(new Scene("body-strafe").at(-10, () -> {
            t.orbit(180, 5, 3.2);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.press(keys.keyLeft);
        }), 4, 15);
    }

    private Scene jump() {
        return film(new Scene("body-jump").at(-10, () -> t.orbit(120, 5, 3.8)).at(0, () -> t.tap(keys.keyJump)), 1, 16)
                .at(17, () -> t.check("a jump plays no clip", playing().equals("none"), playing()));
    }

    private Scene bow() {
        return new Scene("body-bow").at(-10, () -> {
            t.orbit(150, 8, 3.2);
            t.give(0, new ItemStack(Items.BOW));
            t.give(1, new ItemStack(Items.ARROW, 4));
        }).shots(t, -1).at(0, () -> t.press(keys.keyUse)).shots(t, 20).at(21, () -> t.orbit(90, 5, 3.2)).shots(t, 23)
                .at(24, () -> t.press(keys.keyUp)).shots(t, 34, 37);
    }

    private Scene shieldAndCrossbow() {
        return new Scene("body-shield").at(-10, () -> {
            t.orbit(150, 8, 3.2);
            t.server(p -> {
                p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                return null;
            });
        }).shots(t, 0).at(1, () -> t.press(keys.keyUse)).shots(t, 10).at(11, () -> {
            t.release(keys.keyUse);
            ItemStack loaded = new ItemStack(Items.CROSSBOW);
            loaded.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)));
            t.give(0, loaded);
        }).shots(t, 20).at(21, () -> t.orbit(90, 5, 3.2)).shots(t, 22);
    }

    private Scene horse() {
        return new Scene("body-horse").at(-10, () -> {
            t.orbit(120, 8, 3.8);
            var horse = t.spawn(EntityType.HORSE, 0, 0, false);
            t.server(p -> p.startRiding(horse, true));
        }).shots(t, 10).at(11, () -> t.orbit(180, 8, 3.8)).shots(t, 13);
    }

    private Scene boat() {
        return new Scene("body-boat").at(-10, () -> {
            t.orbit(120, 15, 3.8);
            t.server(p -> {
                Boat boat = new Boat(p.serverLevel(), t.x, t.y, t.z);
                p.serverLevel().addFreshEntity(boat);
                return p.startRiding(boat, true);
            });
        }).shots(t, 10).at(11, () -> t.orbit(180, 8, 3.8)).shots(t, 13);
    }

    /** Films a dash from one side and then the braking. {@code key}: held to choose the direction, or null. */
    private Scene dash(String name, float side, KeyMapping key, String clip) {
        return film(new Scene("body-" + name).at(-10, () -> t.orbit(side, 5, 3.8)).at(0, () -> {
            if (key != null) {
                t.press(key);
            }
            t.tap(MobilityKeys.DASH);
        }), 1, 16).at(3, () -> {
            if (key != null) {
                t.release(key);
            }
            t.check("plays the clip of its direction", playing().equals(clip), playing());
        }).at(6, () -> {
            float off = Math.abs(Mth.wrapDegrees(t.player().yBodyRot - t.player().getYHeadRot()));
            t.check("the body looks ahead", off < 10, off);
        }).at(17, () -> t.check("and ends", playing().equals("none"), playing()));
    }

    /** After the dash the legs go on walking instead of braking. */
    private Scene dashRunning() {
        return film(new Scene("body-dash-running").at(-10, () -> {
            t.orbit(120, 5, 3.8);
            t.press(keys.keyUp);
        }).at(0, () -> t.tap(MobilityKeys.DASH)), 0, 15)
                .at(3, () -> t.check("plays its clip", playing().equals(MobilityClips.DASH_FORWARD), playing()));
    }

    private Scene dashThenHit() {
        return film(new Scene("body-dash-hit").at(-10, () -> {
            t.orbit(150, 5, 3.8);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).at(0, () -> t.tap(MobilityKeys.DASH)).at(7, () -> t.tap(keys.keyAttack)), 4, 15)
                .at(6, () -> t.check("the dash comes first", playing().equals(MobilityClips.DASH_FORWARD), playing()))
                .at(10, () -> t.check("the hit takes over", playing().equals(CombatClips.hit(0)), playing()));
    }

    private Scene doubleJump() {
        return film(new Scene("body-double-jump").at(-10, () -> t.orbit(120, 0, 3.8)).at(0, () -> t.tap(keys.keyJump))
                .at(6, () -> t.tap(keys.keyJump)), 5, 28).at(9, () -> t.check("plays its clip",
                        playing().equals(MobilityClips.DOUBLE_JUMP), playing()));
    }

    /** Dropped from this height. */
    private Scene landing(String name, int height, boolean hurts) {
        boolean hard = height >= 3;
        return film(new Scene("body-" + name).at(-10, () -> {
            t.orbit(130, 5, 3.8);
            seen = false;
        }).at(0, () -> drop(height)).during(1, 32, () -> seen |= playing().equals(MobilityClips.HARD_LANDING)),
                2 + 2 * height, 17 + 2 * height).at(33, () -> {
                    t.check(hard ? "a hard fall bends the body" : "a light fall plays nothing", seen == hard, seen);
                    float hp = t.server(p -> p.getHealth());
                    t.check("health", hp < 20 == hurts, hp);
                });
    }

    private void drop(double height) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + height, t.z, 0, 0);
            return null;
        });
    }

    private Scene landingInAHit() {
        return new Scene("body-land-in-hit").at(-10, () -> {
            t.orbit(130, 5, 3.8);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            landed = false;
            seen = false;
        }).at(0, () -> drop(4)).during(4, 30, () -> {
            if (!landed && t.player().onGround()) {
                landed = true;
                t.check("still in the hit on landing", playing().equals(CombatClips.hit(0)), playing());
            }
            seen |= playing().equals(MobilityClips.HARD_LANDING);
        }).at(8, () -> t.tap(keys.keyAttack)).shots(t, 9, 10, 11, 12, 13, 14)
                .at(31, () -> t.check("a landing does not interrupt a hit", landed && !seen, seen));
    }

    /** What hangs from the back goes with it. */
    private Scene landingWithWings() {
        return new Scene("body-wings").at(-10, () -> {
            t.orbit(60, 8, 3.8);
            t.server(p -> {
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
                return null;
            });
        }).shots(t, -1).at(0, () -> drop(4)).shots(t, 5, 10, 11, 12, 14, 16, 19, 22);
    }

    private Scene combo(String name, float side) {
        return film(new Scene(name).at(-10, () -> {
            t.orbit(side, 8, 3.8);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).during(0, 14, () -> t.tap(keys.keyAttack)), 0, 31);
    }

    /** The same three hits in first person, with nothing in front. */
    private Scene comboEyes() {
        return film(new Scene("body-combo-eyes").at(-10, () -> t.give(0, new ItemStack(Items.IRON_SWORD)))
                .during(0, 14, () -> t.tap(keys.keyAttack)), 0, 31);
    }

    private Scene comboWalking() {
        return film(new Scene("body-combo-walk").at(-10, () -> {
            t.orbit(120, 5, 3.8);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.press(keys.keyUp);
        }).during(0, 14, () -> t.tap(keys.keyAttack)), 0, 27);
    }

    private Scene comboLeft() {
        return combo("body-combo-left", 210).at(-9, () -> t.mainHand(HumanoidArm.LEFT));
    }

    /** Another player, moved only by what the network brings. */
    private Scene others() {
        return new Scene("body-others").at(-10, () -> {
            t.orbit(180, 8, 3.8);
            other = new RemotePlayer(t.mc.level, new GameProfile(UUID.randomUUID(), "Other"));
            other.setId(-77);
            other.moveTo(t.x - 1.4, t.y, t.z, 0, 0);
            t.mc.level.addEntity(other);
        }).at(0, () -> show(MobilityClips.DASH_RIGHT, 6, 12)).shots(t, 3).at(3, () -> t.check("shows a dash",
                playing(other).equals(MobilityClips.DASH_RIGHT), playing(other))).at(18, () -> show(CombatClips.hit(0), 3, 8))
                .at(20, () -> show(MobilityClips.HARD_LANDING, 0, 0)).shots(t, 21).at(21, () -> t.check(
                        "a landing does not interrupt their hit", playing(other).equals(CombatClips.hit(0)), playing(other)))
                .at(32, () -> show(MobilityClips.HARD_LANDING, 0, 0)).shots(t, 35).at(35, () -> t.check(
                        "shows a landing", playing(other).equals(MobilityClips.HARD_LANDING), playing(other)))
                .at(37, () -> t.mc.level.removeEntity(other.getId(), Entity.RemovalReason.DISCARDED));
    }

    private void show(String clip, int contact, int duration) {
        PlayerAnimations.onPayload(new PlayerAnimPayload(other.getId(), clip, false, contact, duration, false));
    }

    /** A still pose with every joint bent: no gaps, armor and sword in place. */
    private Scene joints(String name, boolean armor) {
        return new Scene(name).at(-10, () -> {
            t.orbit(150, 10, 3);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            if (armor) {
                t.server(p -> {
                    p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                    p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                    p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                    p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
                    return null;
                });
            }
        }).shots(t, -1).at(0, () -> PlayerAnimations.play(t.player().getId(), JOINTS, false)).shots(t, 4)
                .at(5, () -> t.orbit(60, 10, 3)).shots(t, 6).at(7, () -> t.orbit(300, 10, 3)).shots(t, 8).at(9, () -> {
                    PlayerAnimations.stop(t.player().getId(), JOINTS);
                    t.orbit(150, 10, 3);
                }).shots(t, 14);
    }
}
