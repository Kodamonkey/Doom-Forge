package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.core.BodyHalf;
import dev.doomforge.anim.net.PlayerAnimPayload;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Spell;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.client.Options;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** With the new core: a blow while the feet do something else, from outside and through the player's eyes. */
final class LayerScenes {
    private static final int OTHER = -79;
    /** Sword in the right hand of somebody seen from their right side, from the front and from the other side. */
    private static final List<Look> LOOKS = List.of(new Look("side", 90, 5), new Look("front", 150, 8), new Look("back", 20, 12), new Look("eyes", 0, 0));
    /** The most that the torso and the legs may come apart, in the pixels of the model. */
    private static final float WAIST = 1.5F;

    private final Playtest t;
    private final Options keys;
    private RemotePlayer other;
    private int watched;
    private float waist;
    private double waistAt;
    private double began;
    private double drawnAt;
    private final Quaternionf[] drawn = new Quaternionf[6];
    private float fastest;
    private String fastestPart;

    private record Look(String name, float yaw, float pitch) {
        boolean outside() { return !name.equals("eyes"); }
    }

    LayerScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDrawn);
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        for (Look look : LOOKS) {
            all.add(run("run-" + look.name, look, Items.IRON_SWORD));
            all.add(dash("dash-" + look.name, look, Items.IRON_SWORD));
            all.add(glide("glide-" + look.name, look, Items.IRON_SWORD, 3.6));
            all.add(glideClick("glide-click-" + look.name, look));
            all.add(roll("roll-" + look.name, look, Items.IRON_SWORD));
            all.add(plunge("plunge-" + look.name, look));
        }
        Look front = LOOKS.get(1);
        Look eyes = LOOKS.get(3);
        all.add(armoured(run("run-armor", front, Items.IRON_SWORD)));
        all.add(armoured(dash("dash-armor", front, GearItems.VESPERITE_GREATSWORD)));
        all.add(armoured(glide("glide-armor", front, GearItems.VESPERITE_GREATSWORD, 3.6)));
        all.add(run("run-daggers", front, GearItems.VESPERITE_DAGGERS));
        all.add(run("run-daggers-eyes", eyes, GearItems.VESPERITE_DAGGERS));
        all.add(dash("dash-daggers", front, GearItems.VESPERITE_DAGGERS));
        all.add(glide("glide-daggers", front, GearItems.VESPERITE_DAGGERS, 3.6));
        all.add(dash("dash-left-handed", new Look("left", 210, 8), Items.IRON_SWORD).at(-9, () -> t.mainHand(HumanoidArm.LEFT)));
        all.add(dash("dash-left-handed-eyes", eyes, Items.IRON_SWORD).at(-9, () -> t.mainHand(HumanoidArm.LEFT)));
        all.add(jump());
        all.add(guard("guard-dash-front", front));
        all.add(guard("guard-dash-eyes", eyes));
        all.add(spell("spell-dash-front", front));
        all.add(spell("spell-dash-eyes", eyes));
        all.add(plungeWithBolt("plunge-bolt-front", front));
        all.add(plungeWithBolt("plunge-bolt-eyes", eyes));
        all.add(seen("other-side", 90, false));
        all.add(seen("other-front", 160, true));
        return Scene.tagged("cuerpo", "c1", all);
    }

    private Scene scene(String name, Look look, ItemLike weapon, double far) {
        return new Scene("layers-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            t.give(0, new ItemStack(weapon));
            if (look.outside()) {
                t.orbit(look.yaw, look.pitch, far);
            }
            watched = t.player().getId();
        }).at(-1, this::forget);
    }

    private void forget() {
        waist = 0;
        fastest = 0;
        fastestPart = "nothing";
        drawnAt = -1;
        began = AnimClock.ticks() + 1;
    }

    /** Every tick from one to the other, and then what the drawing was like. */
    private Scene film(Scene scene, Look look, int from, int to) {
        scene.shots(t, IntStream.rangeClosed(from, to).toArray());
        return scene.at(to + 2, () -> {
            if (look.outside()) {
                whole();
            }
            ArenaSettings.newCore(false);
        });
    }

    private void whole() {
        t.check("the torso stays on the legs", waist > 0 && waist <= WAIST, waist + " px at " + waistAt);
        t.check("fastest part, degrees per tick", fastest < 500, fastest + " " + fastestPart);
    }

    private void click(Scene scene, int... ticks) {
        for (int at : ticks) {
            scene.at(at, () -> t.tap(keys.keyAttack));
        }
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

    /** The three blows of the chain without losing a stride. */
    private Scene run(String name, Look look, ItemLike weapon) {
        Scene scene = scene(name, look, weapon, 3.8).at(-10, () -> t.press(keys.keyUp)).during(-9, 28, () -> t.player().setSprinting(true))
                .during(0, 14, () -> t.tap(keys.keyAttack));
        return film(scene, look, 0, 27);
    }

    /** The blow of a dash, and one more after it. */
    private Scene dash(String name, Look look, ItemLike weapon) {
        Scene scene = scene(name, look, weapon, 3.8).at(0, () -> t.tap(MobilityKeys.DASH));
        click(scene, 3, 12);
        // Only a sword has a strike of its own out of a dash.
        scene.at(6, () -> t.check("a dash in the feet and a strike in the hands", feet().equals(MobilityClips.DASH_FORWARD)
                && (CombatClips.isStrike(hands()) || hands().startsWith("doomforge:twin_slash")), feet() + " and " + hands()));
        return film(scene, look, 1, 24);
    }

    /** Only drawn: today a blow closes the wings. The body still has to know how to give one with them open. */
    private Scene glide(String name, Look look, ItemLike weapon, double far) {
        String[] clips = {CombatClips.hit(0), CombatClips.hit(1), CombatClips.hit(2)};
        Scene scene = scene(name, look, weapon, look.outside() ? far + 1.5 : far).at(-2, () -> lift(14)).at(4, () -> t.press(keys.keyJump));
        for (int i = 0; i < clips.length; i++) {
            String clip = clips[i];
            scene.at(26 + 9 * i, () -> PlayerAnimations.play(t.player().getId(), clip, 3, 8));
        }
        scene.at(27, () -> t.check("the wings are open", MobilityAttachments.gliding(t.player()), ""));
        return film(scene, look, 25, 60).at(62, () -> t.release(keys.keyJump));
    }

    /** What a click does today: it closes them. */
    private Scene glideClick(String name, Look look) {
        Scene scene = scene(name, look, Items.IRON_SWORD, 5).at(-2, () -> lift(16)).at(4, () -> t.press(keys.keyJump));
        click(scene, 26);
        return film(scene, look, 25, 48).at(50, () -> t.release(keys.keyJump));
    }

    private Scene roll(String name, Look look, ItemLike weapon) {
        Scene scene = scene(name, look, weapon, 3.8).at(-1, () -> t.player().setSprinting(false))
                .at(0, () -> PlayerAnimations.play(t.player().getId(), MobilityClips.ROLL_FORWARD, false))
                .at(4, () -> PlayerAnimations.play(t.player().getId(), CombatClips.ROLL_HIT, 3, 8));
        return film(scene, look, 1, 20);
    }

    /** Down on a click, with more clicks on the way and on landing. */
    private Scene plunge(String name, Look look) {
        Scene scene = scene(name, look, Items.IRON_SWORD, 5).at(-9, () -> t.pitch = 80).at(-2, () -> lift(9));
        click(scene, 4, 7, 10, 13, 16, 19, 22);
        return film(scene, look, 3, 34);
    }

    /** A blow on the way up and a second jump in the middle of it. */
    private Scene jump() {
        Look side = LOOKS.get(0);
        Scene scene = scene("double-jump", side, GearItems.VESPERITE_GREATSWORD, 4.5).at(0, () -> t.tap(keys.keyJump)).at(6, () -> t.tap(keys.keyJump));
        click(scene, 4, 12);
        return film(scene, side, 1, 26);
    }

    private Scene guard(String name, Look look) {
        Scene scene = scene(name, look, Items.IRON_SWORD, 3.8).at(0, () -> t.press(keys.keyUse)).at(8, () -> t.tap(MobilityKeys.DASH));
        return film(scene, look, 1, 26).at(27, () -> t.release(keys.keyUse));
    }

    private Scene spell(String name, Look look) {
        Scene scene = scene(name, look, Items.IRON_SWORD, 3.8).at(0, () -> t.press(SorceryKeys.BOLT)).at(6, () -> t.tap(MobilityKeys.DASH))
                .at(18, () -> t.release(SorceryKeys.BOLT));
        return film(scene, look, 1, 30);
    }

    /** A bolt held all the way down: it is still in the hand on the ground. */
    private Scene plungeWithBolt(String name, Look look) {
        Scene scene = scene(name, look, Items.IRON_SWORD, 5).at(-9, () -> t.pitch = 80).at(-4, () -> t.press(SorceryKeys.BOLT))
                .at(-2, () -> lift(9)).at(4, () -> t.tap(keys.keyAttack))
                .at(6, () -> t.check("it plunges", feet().equals(CombatClips.PLUNGE), feet()))
                .at(32, () -> t.check("the bolt is still in the hand", hands().equals(SpellClips.charge(Spell.BOLT)), hands()))
                .at(33, () -> t.release(SorceryKeys.BOLT));
        return film(scene, look, 3, 38);
    }

    private String feet() {
        return PlayerAnimations.feet(watched).map(PlayerAnimations.Playing::id).orElse("none");
    }

    private String hands() {
        return PlayerAnimations.get(watched).filter(p -> !p.id().equals(feet())).map(PlayerAnimations.Playing::id).orElse("none");
    }

    /** The feet and the hands at the same moment. */
    private void both(String feet, String hands) {
        t.check("each half has its own", feet().equals(feet) && hands().equals(hands), feet() + " and " + hands());
    }

    private void lift(double height) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + height, t.z, 0, t.pitch);
            return null;
        });
    }

    /** Another player, moved only by what the network brings: dash and blow, roll and blow, wings and blow. */
    private Scene seen(String name, float yaw, boolean armour) {
        Look look = new Look(name, yaw, 8);
        Scene scene = scene(name, look, Items.AIR, 5).at(-9, () -> {
            other = new RemotePlayer(t.mc.level, new GameProfile(UUID.randomUUID(), "Other"));
            other.setId(OTHER);
            other.moveTo(t.x, t.y, t.z + 1.6, 0, 0);
            other.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            if (armour) {
                other.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                other.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                other.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                other.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
            }
            t.mc.level.addEntity(other);
            watched = OTHER;
            t.player().setInvisible(true);
        }).at(0, () -> show(MobilityClips.DASH_FORWARD, 6, 12)).at(4, () -> show(CombatClips.DASH_HIT, 3, 11))
                .at(20, () -> show(MobilityClips.ROLL_FORWARD, 0, 0)).at(24, () -> show(CombatClips.ROLL_HIT, 3, 10))
                .at(40, () -> other.setData(MobilityAttachments.GLIDING, true)).at(48, () -> show(CombatClips.hit(0), 3, 8))
                .at(5, () -> both(MobilityClips.DASH_FORWARD, CombatClips.DASH_HIT)).at(25, () -> both(MobilityClips.ROLL_FORWARD, CombatClips.ROLL_HIT))
                .at(49, () -> both(MobilityClips.GLIDE, CombatClips.hit(0)))
                .at(57, () -> show(CombatClips.hit(0), 3, 8)).at(58, () -> {
                    arrives(new PlayerAnimPayload(OTHER, BodyHalf.HANDS, PlayerAnimPayload.ANY, true, 0, 0, false));
                    both(MobilityClips.GLIDE, "none");
                }).at(60, () -> other.setData(MobilityAttachments.GLIDING, false));
        return film(scene, look, 1, 70).at(71, () -> t.check("nothing is left playing", PlayerAnimations.get(OTHER).isEmpty(), ""))
                .at(73, () -> {
                    t.mc.level.removeEntity(OTHER, Entity.RemovalReason.DISCARDED);
                    t.player().setInvisible(false);
                });
    }

    private void show(String clip, int contact, int duration) {
        arrives(new PlayerAnimPayload(OTHER, clip, false, contact, duration, false));
    }

    /** Through the bytes that travel. */
    private void arrives(PlayerAnimPayload payload) {
        RegistryFriendlyByteBuf bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), t.mc.level.registryAccess(), ConnectionType.NEOFORGE);
        PlayerAnimPayload.STREAM_CODEC.encode(bytes, payload);
        PlayerAnimations.onPayload(PlayerAnimPayload.STREAM_CODEC.decode(bytes));
    }

    // What the pictures may hide.

    private void onDrawn(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity body = event.getEntity();
        if (body.getId() != watched || !t.playing("layers-") || !(event.getRenderer().getModel() instanceof PlayerModel<?> model)) {
            return;
        }
        double now = AnimClock.ticks() + (double) event.getPartialTick();
        if (now < began || now == drawnAt) {
            return;
        }
        Vector3f low = point(model.body, 12);
        Vector3f hips = point(model.rightLeg, 0).add(point(model.leftLeg, 0)).div(2);
        if (low.distance(hips) > waist) {
            waist = low.distance(hips);
            waistAt = now - began;
        }
        List<ModelPart> parts = List.of(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
        double passed = now - drawnAt;
        for (int i = 0; i < parts.size(); i++) {
            ModelPart part = parts.get(i);
            Quaternionf turn = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
            if (drawn[i] != null && drawnAt >= 0 && passed > 0.05) {
                float cos = Math.min(1, Math.abs(turn.dot(drawn[i])));
                float speed = (float) (Math.toDegrees(2 * Math.acos(cos)) / Math.max(passed, 0.2));
                if (speed > fastest) {
                    fastest = speed;
                    fastestPart = List.of("head", "torso", "right arm", "left arm", "right leg", "left leg").get(i) + " at " + (now - began);
                }
            }
            drawn[i] = turn;
        }
        drawnAt = now;
    }

    /** A point of a part, so far along it, in the pixels of the model. */
    private static Vector3f point(ModelPart part, float down) {
        PoseStack at = new PoseStack();
        part.translateAndRotate(at);
        return at.last().pose().transformPosition(new Vector3f(0, down / 16F, 0)).mul(16);
    }
}
