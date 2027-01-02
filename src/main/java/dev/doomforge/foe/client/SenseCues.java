package dev.doomforge.foe.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.combat.client.ClientSilence;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.net.SensePayload;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Vector3f;

/**
 * What enemies know of this player: an eye that opens over each head, an amber arc for those out of sight and a heart
 * that beats faster. In calm and in a fight there is nothing to show.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class SenseCues {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "sense_arcs");
    /** Side by side: five steps of doubt, being found out, and one more for whoever can be killed in silence. */
    private static final ResourceLocation EYELID = FoeCues.texture("eyelid");
    private static final int FRAMES = 7;
    private static final int ICON = 14;
    private static final int AMBER = 0xFFB236;
    private static final int RED = 0xFF5A46;
    private static final int POP_TICKS = 5;
    private static final int SLOWEST_BEAT = 34;
    private static final int BEAT_PER_STEP = 5;

    private static final class Cue {
        int step;
        boolean spent;
        int since;
    }

    private static final Int2ObjectMap<Cue> CUES = new Int2ObjectOpenHashMap<>();
    private static int ticks;
    private static int beat;

    private SenseCues() {
    }

    /** Network entry point. */
    public static void onSense(SensePayload payload) {
        if (payload.step() == 0 && !payload.spent()) {
            CUES.remove(payload.mob());
            return;
        }
        Cue cue = CUES.computeIfAbsent(payload.mob(), id -> new Cue());
        if (payload.step() == Awareness.STEP_STARTLED && cue.step != payload.step()) {
            play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.7f, 0.7f));
        }
        cue.step = payload.step();
        cue.spent = payload.spent();
        cue.since = ticks;
    }

    /** From 0 to 7, as {@link Awareness#step}. */
    public static int step(LivingEntity mob) {
        Cue cue = CUES.get(mob.getId());
        return cue == null ? 0 : cue.step;
    }

    /** One of the hard ones that has had a silent strike in this fight: another would do nothing. */
    public static boolean spent(LivingEntity mob) {
        Cue cue = CUES.get(mob.getId());
        return cue != null && cue.spent;
    }

    private static boolean shown(int step) {
        return step > 0 && step < Awareness.STEP_FIGHT;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            CUES.clear();
            return;
        }
        if (CUES.isEmpty() || mc.isPaused()) {
            return;
        }
        ticks++;
        CUES.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        int most = 0;
        for (Cue cue : CUES.values()) {
            most = Math.max(most, cue.step < Awareness.STEP_STARTLED ? cue.step : 0);
        }
        beat++;
        if (most > 0 && beat >= SLOWEST_BEAT - BEAT_PER_STEP * most) {
            beat = 0;
            play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 1, 0.3f));
        }
    }

    private static void play(SimpleSoundInstance sound) {
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    static void draw(LivingEntity entity, Object model, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Cue cue = CUES.get(entity.getId());
        boolean white = ClientSilence.marks(entity);
        if (!white && (cue == null || !shown(cue.step)) || !entity.isAlive() || entity.isInvisible()) {
            return;
        }
        if (cue == null || !shown(cue.step)) {
            draw(entity, model, FRAMES, 1, partialTick, pose, buffers);
            return;
        }
        float pop = Mth.clamp(1 - (ticks - cue.since + partialTick) / POP_TICKS, 0, 1);
        draw(entity, model, white ? FRAMES : cue.step, 1 + (cue.step == Awareness.STEP_STARTLED ? 1.1f : 0.25f) * pop * pop, partialTick, pose, buffers);
    }

    private static void draw(LivingEntity entity, Object model, int frame, float grown, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float top = model instanceof PosesBlows poses ? poses.top(entity) : entity.getBbHeight();
        FoeCues.draw(entity, new Vector3f(0, top + 0.45f, 0), EYELID, (frame - 1f) / FRAMES, (float) frame / FRAMES,
                0.55f * FoeCues.size(entity) * grown, 0, partialTick, pose, buffers);
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, LAYER, SenseCues::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (CUES.isEmpty() || mc.options.hideGui || mc.player == null || !ClientConfig.showThreatArcs()) {
            return;
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        for (Int2ObjectMap.Entry<Cue> each : CUES.int2ObjectEntrySet()) {
            int step = each.getValue().step;
            if (shown(step) && mc.level.getEntity(each.getIntKey()) instanceof LivingEntity who && ThreatArcs.outOfSight(who, partialTick)) {
                ThreatArcs.arc(graphics, mc.gameRenderer.getMainCamera(), who, partialTick, step == Awareness.STEP_STARTLED ? RED : AMBER,
                        0.35f + 0.1f * step, 0.7f + 0.05f * step, () -> {
                            graphics.setColor(1, 1, 1, 1);
                            graphics.blit(EYELID, -ICON / 2, -ICON / 2, ICON, ICON, (step - 1) * 32, 0, 32, 32, FRAMES * 32, 32);
                        });
            }
        }
        graphics.setColor(1, 1, 1, 1);
    }

    /** How many arcs are drawn now, for the tests. */
    public static int arcs() {
        int count = 0;
        for (Int2ObjectMap.Entry<Cue> each : CUES.int2ObjectEntrySet()) {
            if (shown(each.getValue().step) && Minecraft.getInstance().level.getEntity(each.getIntKey()) instanceof LivingEntity who
                    && ThreatArcs.outOfSight(who, 1)) {
                count++;
            }
        }
        return count;
    }
}
