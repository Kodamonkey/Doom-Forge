package dev.doomforge.deep.client;

import dev.doomforge.DoomForge;
import dev.doomforge.deep.DeepRegistry;
import dev.doomforge.deep.FloorMark;
import dev.doomforge.deep.Hall;
import dev.doomforge.deep.Vhal;
import dev.doomforge.deep.core.HallPlan;
import dev.doomforge.deep.core.VhalPhase;
import dev.doomforge.deep.core.VhalStages.Stage;
import dev.doomforge.progress.ProgressRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Registers what this part draws, and keeps the sparks and smoke of the hall going. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class DeepClient {
    /** Blocks over the ground under which a piece of slag leaves no more smoke: it would be in the eyes of whoever it falls on. */
    private static final double TRAIL_ENDS = 4;
    static final ModelLayerLocation BODY = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "vhal"), "main");

    /** The one whose bar is shown. */
    private static Vhal current;

    private DeepClient() {
    }

    static Vhal current() {
        return current;
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BODY, VhalShape::create);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DeepRegistry.VHAL.get(), VhalRenderer::new);
        event.registerEntityRenderer(DeepRegistry.VHAL_SHADOW.get(), VhalShadowRenderer::new);
        event.registerEntityRenderer(DeepRegistry.FLOOR_MARK.get(), FloorMarkRenderer::new);
    }

    @SubscribeEvent
    public static void sky(RegisterDimensionSpecialEffectsEvent event) {
        event.register(Hall.DEEP.location(), new DeepSky());
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof Vhal vhal) {
            current = vhal;
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getEntity() == current) {
            current = null;
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity().level() instanceof ClientLevel level)) {
            return;
        }
        if (event.getEntity() instanceof Vhal vhal) {
            smoke(level, vhal);
        } else if (event.getEntity() instanceof FloorMark mark) {
            sparks(level, mark);
        }
    }

    /** From the two chimneys on his back; more as the fight goes on. */
    private static void smoke(ClientLevel level, Vhal vhal) {
        if (vhal.stage() == Stage.FALLING || vhal.tickCount % (vhal.phase() == VhalPhase.HAMMER ? 5 : 3) != 0) {
            return;
        }
        Vec3 back = Vec3.directionFromRotation(0, vhal.yBodyRot).scale(-0.75);
        double side = level.random.nextBoolean() ? 0.35 : -0.35;
        double x = vhal.getX() + back.x - back.z * side;
        double z = vhal.getZ() + back.z + back.x * side;
        level.addParticle(ParticleTypes.LARGE_SMOKE, x, vhal.getY() + 3.7, z, 0, 0.05, 0);
        if (vhal.phase() != VhalPhase.HAMMER) {
            level.addParticle(ProgressRegistry.EMBER.get(), x, vhal.getY() + 3.7, z, 0, 0.12, 0);
        }
    }

    private static void sparks(ClientLevel level, FloorMark mark) {
        int burning = mark.tickCount - mark.warn();
        RandomSource random = level.random;
        switch (mark.kind()) {
            case SLAG -> {
                if (burning < 0) {
                    float share = mark.tickCount / (float) mark.warn();
                    double y = mark.thrown().y * (1 - share) + 24 * share * (1 - share) + 0.3;
                    if (y > TRAIL_ENDS) {
                        level.addParticle(ParticleTypes.LARGE_SMOKE, mark.getX() + mark.thrown().x * (1 - share), mark.getY() + y,
                                mark.getZ() + mark.thrown().z * (1 - share), 0, 0, 0);
                    }
                } else if (burning < mark.burn() && random.nextInt(3) == 0) {
                    double a = random.nextDouble() * Mth.TWO_PI;
                    double r = Math.sqrt(random.nextDouble()) * mark.shape().size();
                    level.addParticle(random.nextBoolean() ? ParticleTypes.FLAME : ProgressRegistry.EMBER.get(), mark.getX() + Math.cos(a) * r,
                            mark.getY() + 0.1, mark.getZ() + Math.sin(a) * r, 0, 0.03, 0);
                }
            }
            case FIRE -> {
                if (burning >= 0 && burning < mark.burn()) {
                    Vec3 at = mark.position().add(Vec3.directionFromRotation(0, mark.getYRot()).scale(random.nextDouble() * mark.shape().size()));
                    level.addParticle(ParticleTypes.FLAME, at.x, at.y + 0.1, at.z, random.nextGaussian() * 0.02, 0.08, random.nextGaussian() * 0.02);
                }
            }
            case CHANNELS -> {
                for (int i = 0; i < 6; i++) {
                    int wedge = (int) mark.shape().size() + random.nextInt(HallPlan.THIRDS) * HallPlan.THIRDS;
                    double a = HallPlan.middle(wedge) + (random.nextDouble() - 0.5) * HallPlan.wedgeWidth();
                    double r = HallPlan.HEARTH + Math.sqrt(random.nextDouble()) * (HallPlan.FLOOR - HallPlan.HEARTH - 1);
                    double x = mark.getX() + Math.sin(a) * r;
                    double z = mark.getZ() + Math.cos(a) * r;
                    if (burning >= 0 && burning < mark.burn()) {
                        level.addParticle(ParticleTypes.FLAME, x, mark.getY() + 0.1, z, 0, 0.09, 0);
                    } else if (i < 2) {
                        level.addParticle(ParticleTypes.SMOKE, x, mark.getY() + 0.1, z, 0, 0.04, 0);
                    }
                }
            }
            case LIGHT -> {
                if (random.nextInt(4) == 0) {
                    level.addParticle(ParticleTypes.END_ROD, mark.getX() + random.nextGaussian() * 0.5, mark.getY() + 0.1,
                            mark.getZ() + random.nextGaussian() * 0.5, 0, 0.05, 0);
                }
            }
            case BLADE -> level.addParticle(ProgressRegistry.EMBER.get(), mark.getX() + (random.nextDouble() - 0.5) * 3, mark.getY(),
                    mark.getZ() + random.nextGaussian() * 0.1, 0, 0.01, 0);
        }
    }

    /** Ash and embers that rise from the lake below, around whoever looks. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || !Hall.is(mc.level)) {
            return;
        }
        RandomSource random = mc.level.random;
        Vec3 at = mc.player.position();
        for (int i = 0; i < 2; i++) {
            mc.level.addParticle(i == 0 ? ProgressRegistry.EMBER.get() : ParticleTypes.ASH, at.x + random.nextGaussian() * 11,
                    at.y + random.nextDouble() * 7 - 1, at.z + random.nextGaussian() * 11, 0, 0.05, 0);
        }
    }
}
