package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.client.EnergyShapes.Part;
import dev.doomforge.sorcery.core.FarnessRules;
import dev.doomforge.sorcery.net.SpellBurstPayload;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

/** The light of the spells that belongs to a place and not to an entity: bursts, and the space of Farness. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class WorldEffects {
    /** Farness: the colour of cold air. */
    private static final int PALE = 0xBFE6FF;
    private static final int PIERCE_TICKS = 9;
    private static final int COLLAPSE_TICKS = 18;
    private static final int WARD_TICKS = 9;
    private static final int CUT_TICKS = 7;
    private static final int RIPPLE_TICKS = 16;
    /** Rings between a body and what it holds off. */
    private static final int HELD_RINGS = 4;
    /** They start this far along the way, so that none is drawn against the holder's own eyes. */
    private static final float FIRST_RING = 0.4F;
    /** Blocks from the camera at which a ring shows whole: something may hang beside the holder for seconds. */
    private static final float CLEAR_OF_EYES = 1.8F;

    private static final List<Burst> BURSTS = new ArrayList<>();
    /** Ids of the players seen with Farness up in the last tick. */
    private static final Set<Integer> UP = new HashSet<>();

    private record Burst(Shape shape, int ticks, Vec3 at, Vec3 facing, float size, long start) {}

    @FunctionalInterface
    private interface Shape {
        /** @param age from 0 to 1 */
        void draw(PoseStack poses, MultiBufferSource buffers, Burst burst, float age);
    }

    private WorldEffects() {
    }

    /** Network handler. Runs on the main thread, on a client only. */
    public static void onBurst(SpellBurstPayload payload) {
        if (payload.kind() == null) {
            return;
        }
        switch (payload.kind()) {
            case PIERCE -> add(WorldEffects::pierce, PIERCE_TICKS, payload.at(), payload.facing(), payload.size());
            case COLLAPSE -> add(WorldEffects::collapse, COLLAPSE_TICKS, payload.at(), payload.facing(), payload.size());
            case CUT -> add(WorldEffects::cut, CUT_TICKS, payload.at(), payload.facing(), payload.size());
            case WARD -> add(WorldEffects::ward, WARD_TICKS, payload.at(), payload.facing(), payload.size());
        }
    }

    private static void add(Shape shape, int ticks, Vec3 at, Vec3 facing, float size) {
        BURSTS.add(new Burst(shape, ticks, at, facing, size, AnimClock.ticks()));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        BURSTS.removeIf(b -> AnimClock.ticks() - b.start >= b.ticks);
        for (AbstractClientPlayer player : mc.level.players()) {
            boolean up = FarnessField.isUp(player);
            if (up ? UP.add(player.getId()) : UP.remove(player.getId())) {
                add(up ? WorldEffects::rippleOut : WorldEffects::rippleIn, RIPPLE_TICKS,
                        player.getBoundingBox().getCenter(), new Vec3(0, 1, 0), (float) FarnessField.radius());
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BURSTS.clear();
        UP.clear();
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        List<Player> holders = FarnessField.in(mc.level);
        if (BURSTS.isEmpty() && holders.isEmpty()) {
            return;
        }
        PoseStack poses = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        poses.pushPose();
        poses.translate(-camera.x, -camera.y, -camera.z);
        for (Player holder : holders) {
            heldOff(poses, buffers, holder, partial);
        }
        for (Burst b : BURSTS) {
            poses.pushPose();
            poses.translate(b.at.x, b.at.y, b.at.z);
            b.shape.draw(poses, buffers, b, Mth.clamp((AnimClock.ticks() - b.start + partial) / b.ticks, 0, 1));
            poses.popPose();
        }
        poses.popPose();
        buffers.endBatch();
    }

    /** Between the holder and each thing that tries to arrive, rings that never stop leaving. */
    private static void heldOff(PoseStack poses, MultiBufferSource buffers, Player holder, float partial) {
        double radius = FarnessField.radius();
        Vec3 shift = holder.getPosition(partial).subtract(holder.position());
        AABB body = holder.getBoundingBox().move(shift);
        float time = AnimClock.ticks() + partial;
        for (Entity comer : holder.level().getEntities(holder, body.inflate(radius + 1),
                e -> comes(e) && FarnessField.stops(holder, e))) {
            float close = (float) (1 - FarnessRules.slowdown(FarnessField.gap(comer, holder), radius));
            if (close < 0.03F) {
                continue;
            }
            Vec3 there = comer.getBoundingBox().getCenter().add(comer.getPosition(partial).subtract(comer.position()));
            Vec3 here = new Vec3(Mth.clamp(there.x, body.minX, body.maxX), Mth.clamp(there.y, body.minY, body.maxY),
                    Mth.clamp(there.z, body.minZ, body.maxZ));
            Vec3 way = there.subtract(here);
            double free = way.length() - comer.getBbWidth() / 2;
            if (free < 0.1) {
                continue;
            }
            float size = (0.12F + 0.2F * comer.getBbWidth()) * (0.5F + 0.9F * close);
            for (int i = 0; i < HELD_RINGS; i++) {
                float along = Mth.frac((i + time * 0.045F) / HELD_RINGS);
                Vec3 at = here.add(way.normalize().scale(free * Mth.lerp(along, FIRST_RING, 1)));
                poses.pushPose();
                poses.translate(at.x, at.y, at.z);
                face(poses, way);
                float clear = Mth.clamp((poses.last().pose().transformPosition(new Vector3f()).length() - 0.3F)
                        / CLEAR_OF_EYES, 0, 1);
                EnergyShapes.ring(poses, buffers, PALE, size * (0.45F + 0.75F * along), 0.018F,
                        0.6F * close * clear * Mth.sin(along * Mth.PI), Part.WHOLE);
                poses.popPose();
            }
        }
    }

    private static boolean comes(Entity e) {
        return e instanceof Mob mob && mob.isAlive() && !mob.isNoAi() || e instanceof Player
                || e instanceof Projectile projectile && FarnessField.isHeld(projectile);
    }

    /** Turns the pose so that its Z axis points along {@code way}. */
    public static void face(PoseStack poses, Vec3 way) {
        poses.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        poses.mulPose(Axis.XP.rotation((float) -Mth.atan2(way.y, way.horizontalDistance())));
    }

    private static void pierce(PoseStack poses, MultiBufferSource buffers, Burst b, float age) {
        float fade = (1 - age) * ConvergenceLook.nearFade(poses, b.size);
        float reach = b.size * (0.6F + 1.7F * easeOut(age));
        EnergyShapes.halo(poses, buffers, ConvergenceLook.VIOLET, b.size * 2.2F, 0.7F * fade * fade);
        poses.pushPose();
        face(poses, b.facing);
        EnergyShapes.ring(poses, buffers, ConvergenceLook.LILAC, reach, 0.12F * b.size, fade, Part.WHOLE);
        poses.popPose();
        arcs(poses, buffers, b, 5, reach, fade, age);
    }

    /** It falls into itself for a moment and then everything goes out at once. */
    private static void collapse(PoseStack poses, MultiBufferSource buffers, Burst b, float age) {
        float implosion = 0.22F;
        if (age < implosion) {
            float left = 1 - age / implosion;
            // It shrinks off the wall that stopped it, or half of it would be hidden inside.
            stepBack(poses, b, 1 - left * left);
            ConvergenceLook.orb(poses, buffers, b.size * (0.15F + 0.85F * left * left), left, 4, age * b.ticks,
                    ConvergenceLook.nearFade(poses, b.size));
            return;
        }
        float out = (age - implosion) / (1 - implosion);
        stepBack(poses, b, 1);
        float fade = (1 - out) * ConvergenceLook.nearFade(poses, b.size);
        float reach = b.size * (0.3F + 2.9F * easeOut(out));
        EnergyShapes.halo(poses, buffers, ConvergenceLook.VIOLET, b.size * 3.4F, 0.6F * fade * fade);
        EnergyShapes.sphere(poses, buffers, EnergyShapes.GLOW, ConvergenceLook.VIOLET, reach * 0.8F, 0, 0.5F * fade * fade);
        EnergyShapes.halo(poses, buffers, 0xFFFFFF, b.size * 0.9F * (1 - out), 0.8F * fade);
        poses.pushPose();
        face(poses, b.facing);
        EnergyShapes.ring(poses, buffers, ConvergenceLook.LILAC, reach, 0.2F * b.size, fade, Part.WHOLE);
        poses.mulPose(Axis.XP.rotationDegrees(80));
        EnergyShapes.ring(poses, buffers, ConvergenceLook.VIOLET, reach * 0.85F, 0.12F * b.size, fade, Part.WHOLE);
        poses.popPose();
        arcs(poses, buffers, b, 9, reach * 1.1F, fade, age);
    }

    private static void stepBack(PoseStack poses, Burst b, float share) {
        Vec3 back = b.facing.scale(-share * b.size / 2);
        poses.translate(back.x, back.y, back.z);
    }

    private static void arcs(PoseStack poses, MultiBufferSource buffers, Burst b, int count, float reach, float fade,
            float age) {
        long flicker = (long) (age * b.ticks / 2);
        for (int i = 0; i < count; i++) {
            long seed = ConvergenceLook.seed(b.start * 31 + flicker, i);
            Vec3 out = ConvergenceLook.randomDirection(RandomSource.create(seed));
            EnergyShapes.lightning(poses, buffers, ConvergenceLook.VIOLET, out.scale(reach * 0.25), out.scale(reach),
                    0.035F * b.size, 0.3F * b.size, fade, seed);
        }
    }

    /** A line of light through whoever was cut, tilted as the cut, that opens from its middle and thins out. */
    private static void cut(PoseStack poses, MultiBufferSource buffers, Burst b, float age) {
        float fade = 1 - age * age;
        double reach = 0.5 + 1.1 * easeOut(age);
        EnergyShapes.halo(poses, buffers, ArcaneCutRenderer.GREEN, 0.9F, 0.6F * fade * fade);
        face(poses, b.facing);
        poses.mulPose(Axis.ZP.rotationDegrees(-b.size));
        for (int way = -1; way <= 1; way += 2) {
            Vec3 end = new Vec3(way * reach, 0, 0);
            EnergyShapes.tail(poses, buffers, EnergyShapes.GLOW, ArcaneCutRenderer.GREEN, end, 0.16F * fade, fade);
            EnergyShapes.tail(poses, buffers, EnergyShapes.GLOW, 0xFFFFFF, end.scale(0.8), 0.05F * fade, fade);
        }
    }

    private static void ward(PoseStack poses, MultiBufferSource buffers, Burst b, float age) {
        face(poses, b.facing);
        for (int i = 0; i < 3; i++) {
            float own = Mth.clamp(age * 1.6F - i * 0.3F, 0, 1);
            EnergyShapes.ring(poses, buffers, PALE, 0.1F + 0.55F * easeOut(own), 0.03F,
                    0.7F * Mth.sin(own * Mth.PI), Part.WHOLE);
        }
    }

    private static void rippleOut(PoseStack poses, MultiBufferSource buffers, Burst b, float age) {
        ripple(poses, buffers, b, easeOut(age), 0.45F * (1 - age));
    }

    private static void rippleIn(PoseStack poses, MultiBufferSource buffers, Burst b, float age) {
        ripple(poses, buffers, b, 1 - easeOut(age), 0.3F * (1 - age));
    }

    /** Three flat rings, the middle one ahead, like a stone in still water. */
    private static void ripple(PoseStack poses, MultiBufferSource buffers, Burst b, float out, float strength) {
        poses.mulPose(Axis.XP.rotationDegrees(90));
        for (int i = -1; i <= 1; i++) {
            poses.pushPose();
            poses.translate(0, 0, i * 0.6F);
            EnergyShapes.ring(poses, buffers, PALE, 0.4F + b.size * out * (i == 0 ? 1 : 0.8F), 0.07F,
                    strength * (i == 0 ? 1 : 0.6F), Part.WHOLE);
            poses.popPose();
        }
    }

    private static float easeOut(float x) {
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    /** For what walks and gets nowhere: how much of its approach is lost at this distance, from 0 to 1. */
    static float lost(LivingEntity walker) {
        double most = 0;
        for (Player holder : FarnessField.in(walker.level())) {
            if (FarnessField.stops(holder, walker)) {
                most = Math.max(most, 1 - FarnessRules.slowdown(FarnessField.gap(walker, holder), FarnessField.radius()));
            }
        }
        return (float) most;
    }
}
