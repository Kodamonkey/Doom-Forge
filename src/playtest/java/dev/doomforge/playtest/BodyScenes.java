package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.anim.client.AnimatedPlayerModel;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.ClipLibrary;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.net.PlayerAnimPayload;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.ClientMobility;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.RejectReason;
import dev.doomforge.mobility.net.MobilityRejectedPayload;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/** How the player's body moves. */
final class BodyScenes {
    private static final String JOINTS = "doomforge_playtest:joints";
    private final Playtest t;
    private final Options keys;
    private boolean seen;
    private boolean landed;
    private float sinks;
    private float rises;
    private float turned;
    private RemotePlayer other;
    /** The clip that {@link #holdStill} shows, or null, and the tick of it. */
    private String stillClip;
    private double stillAt;

    BodyScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener(this::holdStill);
    }

    List<Scene> all() {
        return Scene.tagged("cuerpo", "c0", List.of(joints("joints", false), joints("joints-armor", true), idle(), walk(), sprint(), crouch(),
                walkBack(), strafe(), jump(), bow(), shieldAndCrossbow(), horse(), boat(),
                dash("dash-forward", 90, null, MobilityClips.DASH_FORWARD),
                dash("dash-back", 90, keys.keyDown, MobilityClips.DASH_BACK),
                dash("dash-left", 180, keys.keyLeft, MobilityClips.DASH_LEFT),
                dash("dash-right", 180, keys.keyRight, MobilityClips.DASH_RIGHT), dashRunning(), dashThenHit(),
                doubleJump(), landing("land-light", 2, false), landing("land-hard", 3, false),
                landing("land-damage", 7, true), landingInAHit(), landingWithWings(),
                combo("body-combo-front", 150), combo("body-combo-side", 90), combo("body-combo-back", 20),
                comboEyes(), eyes("greatsword", GearItems.VESPERITE_GREATSWORD.get(), 45), eyes("daggers", GearItems.VESPERITE_DAGGERS.get(), 21),
                eyes("anvilbreaker", GearItems.ANVILBREAKER.get(), 45), eyes("needle", GearItems.VEILED_NEEDLE.get(), 21),
                eyes("oath", GearItems.OATH.get(), 31), eyesAxe(),
                eyes("left-daggers", GearItems.VESPERITE_DAGGERS.get(), 21).at(-9, () -> t.mainHand(HumanoidArm.LEFT)),
                eyes("left", Items.IRON_SWORD, 31).at(-9, () -> t.mainHand(HumanoidArm.LEFT)), eyesFoe("foe", 70), eyesFoe("wide", 90),
                eyesBetween(), eyesBlow("critical", CombatClips.hit(ComboState.CRITICAL), 16), eyesBlow("dash-hit", CombatClips.DASH_HIT, 11),
                eyesBlow("roll-hit", CombatClips.ROLL_HIT, 10), eyesBlow("bounce", CombatClips.BOUNCE, 12), comboGreatsword(),
                cutShort("body-eyes-cut", () -> t.view(CameraType.FIRST_PERSON)), cutShort("body-combo-cut", () -> t.orbit(150, 8, 3.4)),
                comboWalking(), comboLeft(), emptyHands(), landingCrouched(), hitInTheAir(), gestureOnAHorse(),
                dashInAGesture(), dashRefused(), parrot(), others()));
    }

    private AnimatedPlayerModel model() {
        EntityRenderer<?> renderer = t.mc.getEntityRenderDispatcher().getRenderer(t.player());
        return (AnimatedPlayerModel) ((PlayerRenderer) renderer).getModel();
    }

    /** In the last picture drawn, how far the lowest edge of a foot is over the ground, in the model's pixels. */
    private float solesOverGround() {
        float lowest = Math.max(edge(model().rightLeg), edge(model().leftLeg));
        // Minecraft draws a crouching player two pixels lower.
        return 24 - lowest - (t.player().isCrouching() ? 2 / 0.9375F : 0);
    }

    private static float edge(ModelPart leg) {
        PoseStack at = new PoseStack();
        leg.translateAndRotate(at);
        leg.getChild("lower").translateAndRotate(at);
        float low = -99;
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) {
                low = Math.max(low, at.last().pose().transformPosition(x / 16F, 6 / 16F, z / 16F, new Vector3f()).y * 16);
            }
        }
        return low;
    }

    /** Checks through a stretch that the player stands on the ground. */
    private Scene standing(Scene scene, int from, int to, float floats) {
        return standing(scene, from, to, 0.8F, floats);
    }

    /** @param sink how far an edge of the foot may go into the ground, in the model's pixels; also {@code floats} over it */
    private Scene standing(Scene scene, int from, int to, float sink, float floats) {
        return scene.at(from, () -> {
            sinks = 9;
            rises = -9;
        }).during(from + 1, to, () -> {
            sinks = Math.min(sinks, solesOverGround());
            rises = Math.max(rises, solesOverGround());
        }).at(to, () -> t.check("the feet are on the ground", sinks > -(ServerConfig.newCore() ? Math.max(sink, 1) : sink)
                && rises < floats, sinks + " to " + rises));
    }

    private String playing() {
        return playing(t.player());
    }

    /** What the feet do: with the new core, whatever the hands are at. */
    private String stepping() {
        return PlayerAnimations.feet(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("none");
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
        return standing(film(film(new Scene("body-walk").at(-10, () -> {
            t.orbit(90, 5, 3.2);
            t.press(keys.keyUp);
        }), 6, 17).at(18, () -> t.orbit(150, 8, 3.2)), 20, 27), 6, 28, 1.2F);
    }

    private Scene sprint() {
        return film(film(new Scene("body-sprint").at(-10, () -> {
            t.orbit(90, 5, 3.2);
            t.press(keys.keyUp);
        }).during(-9, 27, () -> t.player().setSprinting(true)), 6, 17).at(18, () -> t.orbit(150, 8, 3.2)), 20, 27);
    }

    private Scene crouch() {
        return standing(new Scene("body-crouch").at(-10, () -> {
            t.orbit(90, 5, 3.2);
            t.press(keys.keyShift);
        }).shots(t, 0).at(1, () -> t.press(keys.keyUp)).shots(t, 8, 12, 16, 20, 24, 28, 32, 36)
                .at(37, () -> t.orbit(150, 8, 3.2)).shots(t, 40, 45, 50), 0, 50, 1.2F);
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
            // With the new core the feet land under the hit, and go on when it is over.
            seen |= playing().equals(MobilityClips.HARD_LANDING)
                    && (!ServerConfig.newCore() || CombatAttachments.data(t.player()).striking());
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
        return standing(film(new Scene(name).at(-10, () -> {
            t.orbit(side, 8, 3.8);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).during(0, 14, () -> t.tap(keys.keyAttack)), 0, 31), 1, 32, 1);
    }

    /** The same three hits in first person, with nothing in front. */
    private Scene comboEyes() {
        return film(new Scene("body-combo-eyes").at(-10, () -> t.give(0, new ItemStack(Items.IRON_SWORD)))
                .during(0, 14, () -> t.tap(keys.keyAttack)), 0, 31);
    }

    /** The three hits of another weapon, or of the other hand, through the player's eyes. */
    private Scene eyes(String name, Item weapon, int end) {
        return film(new Scene("body-eyes-" + name).at(-10, () -> t.give(0, new ItemStack(weapon)))
                .during(0, end * 14 / 31, () -> t.tap(keys.keyAttack)), 0, end);
    }

    /** What is no weapon of the combo keeps Minecraft's own swing, with no trail. */
    private Scene eyesAxe() {
        return film(new Scene("body-eyes-axe").at(-10, () -> t.give(0, new ItemStack(Items.IRON_AXE))).at(12, () -> t.tap(keys.keyAttack)),
                11, 22);
    }

    /** With somebody in front, who has to be seen behind the blade. */
    private Scene eyesFoe(String name, int fieldOfView) {
        int[] usual = new int[1];
        return film(new Scene("body-eyes-" + name).at(-10, () -> {
            usual[0] = keys.fov().get();
            keys.fov().set(fieldOfView);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            Zombie foe = t.spawn(EntityType.ZOMBIE, 2.4, 0, false);
            t.server(p -> {
                foe.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // The sun is up.
                foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
                foe.setHealth(200);
                return null;
            });
        }).during(0, 14, () -> t.tap(keys.keyAttack)), 0, 27).at(28, () -> keys.fov().set(usual[0]));
    }

    /**
     * The moments between two ticks, which is where a fast cut happens: each blow held still every quarter of a tick. Never with
     * the new core, whose hands only follow a clip that began on a tick; what it shows of the blow itself is the same.
     */
    private Scene eyesBetween() {
        Scene scene = new Scene("body-eyes-between").at(-10, () -> {
            ArenaSettings.newCore(false);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
        int at = 0;
        for (int hit = 0; hit < 3; hit++) {
            int contact = hit == 2 ? 5 : 3;
            for (int i = -5; i <= 6; i++) {
                int blow = hit;
                double moment = contact + i / 4.0;
                scene.at(at, () -> {
                    stillClip = CombatClips.hit(blow);
                    stillAt = moment;
                }).at(at + 2, () -> t.shot("hit" + (blow + 1) + "-" + moment));
                at += 3;
            }
        }
        return scene.at(at, () -> stillClip = null);
    }

    /** Puts the clip again in each image, as far along as it is wanted, wherever between two ticks the image falls. */
    @SuppressWarnings("unchecked")
    private void holdStill(RenderFrameEvent.Pre event) {
        if (stillClip == null || t.mc.player == null) {
            return;
        }
        Clip clip = ClipLibrary.get(stillClip).orElseThrow();
        double now = AnimClock.ticks() + (double) event.getPartialTick().getGameTimeDeltaPartialTick(false);
        try {
            var playing = PlayerAnimations.class.getDeclaredField("PLAYING");
            playing.setAccessible(true);
            ((Map<Integer, PlayerAnimations.Playing>) playing.get(null)).put(t.player().getId(), new PlayerAnimations.Playing(stillClip,
                    new ClipPlayback(clip, now - stillAt, clip.contactTick(), clip.lengthTicks(), null), false));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** From outside, with a weapon that is larger than its picture: the trail goes with its blade. */
    private Scene comboGreatsword() {
        return film(new Scene("body-combo-greatsword").at(-10, () -> {
            t.orbit(150, 8, 4.4);
            t.give(0, new ItemStack(GearItems.VESPERITE_GREATSWORD.get()));
        }).during(0, 20, () -> t.tap(keys.keyAttack)), 0, 43);
    }

    /**
     * The same moment of a blow with nothing in the hand and with a sword, against the grass: only the sword leaves its gleam. Never with
     * the new core: see {@link #eyesBetween}.
     */
    private Scene emptyHands() {
        return new Scene("body-empty-hands").at(-10, () -> {
            ArenaSettings.newCore(false);
            t.orbit(150, 50, 3.8);
            // Dark clothes: the shirt of the player is as pale as steel.
            t.server(p -> {
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
                return null;
            });
        }).at(0, () -> {
            stillClip = CombatClips.hit(0);
            stillAt = 3.5;
        }).at(3, () -> t.shot("empty")).at(4, () -> t.give(0, new ItemStack(Items.IRON_SWORD))).at(10, () -> t.shot("sword"))
                .at(11, () -> stillClip = null).at(12, () -> {
                    t.develop();
                    int empty = pale("empty");
                    int sword = pale("sword");
                    t.check("a sword gleams", sword > 0, sword);
                    // The whites of the eyes are always there.
                    t.check("a hand with nothing in it does not", empty < sword / 4, empty + " against " + sword);
                });
    }

    /** How many points of a picture are as pale as steel. */
    private int pale(String name) {
        try {
            var image = javax.imageio.ImageIO.read(t.picture(name).toFile());
            int found = 0;
            for (int x = 0; x < image.getWidth(); x++) {
                for (int y = 0; y < image.getHeight(); y++) {
                    int c = image.getRGB(x, y);
                    int red = c >> 16 & 255;
                    int green = c >> 8 & 255;
                    // Skin is redder.
                    found += Math.min(red, c & 255) > 130 && red <= green ? 1 : 0;
                }
            }
            return found;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** A blow that something cuts halfway through, with its trail in the air: another weapon, the guard and a dash. */
    private Scene cutShort(String name, Runnable view) {
        Scene scene = new Scene(name).at(-10, () -> {
            view.run();
            t.give(1, new ItemStack(GearItems.VESPERITE_GREATSWORD.get()));
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
        List<String> cuts = List.of("weapon", "guard", "dash");
        for (int i = 0; i < cuts.size(); i++) {
            String cut = cuts.get(i);
            int start = i * 40;
            scene.at(start, () -> t.tap(keys.keyAttack)).at(start + 4, () -> {
                switch (cut) {
                    case "weapon" -> t.player().getInventory().selected = 1;
                    case "guard" -> t.press(keys.keyUse);
                    default -> t.tap(MobilityKeys.DASH);
                }
            }).at(start + 16, () -> {
                t.release(keys.keyUse);
                t.player().getInventory().selected = 0;
            });
            for (int tick = 2; tick <= 9; tick++) {
                int at = tick;
                scene.at(start + tick, () -> t.shot(cut + "-" + at));
            }
        }
        return scene;
    }

    private Scene eyesBlow(String name, String clip, int length) {
        return film(new Scene("body-eyes-" + name).at(-10, () -> t.give(0, new ItemStack(Items.IRON_SWORD)))
                .at(0, () -> PlayerAnimations.play(t.player().getId(), clip, false)), 0, length + 1);
    }

    private Scene comboWalking() {
        return film(new Scene("body-combo-walk").at(-10, () -> {
            t.orbit(120, 5, 3.8);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.press(keys.keyUp);
            turned = 0;
        }).during(0, 14, () -> t.tap(keys.keyAttack)), 0, 27).during(2, 27, () -> turned = Math.max(turned, headTurn()))
                .at(27, () -> t.check("the head looks ahead", turned < 8, turned));
    }

    /** In the last picture drawn, how far the head is from where the player looks, in degrees. */
    private float headTurn() {
        float body = t.player().yBodyRot;
        return Math.abs(Mth.wrapDegrees(model().head.yRot * Mth.RAD_TO_DEG + body - t.player().getYHeadRot()));
    }

    private Scene comboLeft() {
        return combo("body-combo-left", 210).at(-9, () -> t.mainHand(HumanoidArm.LEFT));
    }

    /** Holding the crouch key does not put the feet into the ground. */
    private Scene landingCrouched() {
        return standing(film(new Scene("body-land-crouched").at(-10, () -> {
            t.orbit(130, 5, 3.8);
            t.press(keys.keyShift);
        }).at(0, () -> drop(4)), 11, 26), 13, 30, 1.5F, 1); // A little more while the kneel turns into the crouch.
    }

    /** With nothing to stand on, the legs do not take the step of the hit. */
    private Scene hitInTheAir() {
        return film(new Scene("body-air-hit").at(-10, () -> {
            t.orbit(120, 5, 3.8);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            sinks = 0;
        }).at(0, () -> t.tap(keys.keyJump)).at(3, () -> t.tap(keys.keyAttack)), 2, 13)
                .during(6, 10, () -> sinks = Math.max(sinks, model().rightLeg.y))
                .at(7, () -> t.check("strikes", playing().equals(CombatClips.hit(0)), playing()))
                .at(11, () -> t.check("the hips do not drop", sinks < 12.4, sinks));
    }

    private Scene gestureOnAHorse() {
        return new Scene("body-horse-gesture").at(-10, () -> {
            t.orbit(120, 8, 3.8);
            var horse = t.spawn(EntityType.HORSE, 0, 0, false);
            t.server(p -> p.startRiding(horse, true));
        }).at(5, () -> PlayerAnimations.play(t.player().getId(), CombatClips.hit(0), false)).shots(t, 6, 8, 10, 12)
                .at(9, () -> t.check("stays seated", model().rightLeg.xRot < -1, model().rightLeg.xRot));
    }

    /** A gesture that goes on while its key is held comes back after a dash, unless it ended meanwhile. */
    private Scene dashInAGesture() {
        return new Scene("body-dash-gesture").at(-10, () -> t.orbit(150, 5, 3.8))
                .at(0, () -> PlayerAnimations.play(t.player().getId(), JOINTS, false))
                .at(5, () -> t.tap(MobilityKeys.DASH)).shots(t, 4, 8, 16, 18, 19, 20, 22, 26)
                .at(8, () -> t.check("the dash shows", stepping().equals(MobilityClips.DASH_FORWARD), stepping()))
                .at(26, () -> t.check("the gesture comes back", playing().equals(JOINTS), playing()))
                .at(30, () -> t.tap(MobilityKeys.DASH))
                .at(34, () -> PlayerAnimations.stop(t.player().getId(), JOINTS))
                .at(50, () -> t.check("but not if it ended", playing().equals("none"), playing()));
    }

    private Scene dashRefused() {
        return new Scene("body-dash-refused").at(-10, () -> t.orbit(90, 5, 3.8)).at(0, () -> t.tap(MobilityKeys.DASH))
                .at(2, () -> {
                    t.check("the dash shows", playing().equals(MobilityClips.DASH_FORWARD), playing());
                    ClientMobility.onRejected(new MobilityRejectedPayload(MobilityMove.DASH, RejectReason.NO_STAMINA,
                            MobilityAttachments.state(t.player()).flight(), 0, 0, 0), null);
                }).shots(t, 1, 3, 4, 5, 6, 7)
                .at(8, () -> t.check("the body gives it up", playing().equals("none"), playing()));
    }

    private Scene parrot() {
        return new Scene("body-parrot").at(-10, () -> {
            t.orbit(40, 8, 3.8);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.server(p -> {
                CompoundTag bird = new CompoundTag();
                bird.putString("id", "minecraft:parrot");
                return p.setEntityOnShoulder(bird);
            });
        }).during(0, 14, () -> t.tap(keys.keyAttack)).shots(t, -1, 5, 12, 23)
                // It leaves a player who gets hurt.
                .at(30, () -> t.server(p -> p.hurt(p.damageSources().generic(), 1)));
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
