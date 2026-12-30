package dev.doomforge.foe.client;

import dev.doomforge.DoomForge;
import dev.doomforge.foe.core.FaceOff;
import dev.doomforge.foe.net.FaceOffPayload;
import java.util.Set;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** A face-off is on: two thin black bars and silence. The camera and the keys are still the player's. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class FaceOffSign {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "face_off");
    /** Share of the height of the screen that each bar takes. */
    private static final float BAR = 0.075f;
    private static final float TICKS_IN = 6;
    private static final float TICKS_OUT = 10;
    /** The server says when it ends; without word from it, this is the longest there is. */
    private static final int LONGEST = FaceOff.GIVES_UP + 40;
    /** Whoever makes a noise so near the duellist is the duellist. */
    private static final double ITSELF = 2;
    /** The only warning of some who take no turns. */
    private static final Set<ResourceLocation> WARNINGS = Set.of(SoundEvents.CREEPER_PRIMED.getLocation(),
            SoundEvents.GHAST_WARN.getLocation(), SoundEvents.EVOKER_PREPARE_ATTACK.getLocation());

    private static Level level;
    private static int mob = -1;
    private static int ticks;
    private static float shown;
    private static float before;

    private FaceOffSign() {
    }

    /** Network entry point. */
    public static void onFaceOff(FaceOffPayload payload) {
        if (!payload.on()) {
            if (mob == payload.mob()) {
                mob = -1;
            }
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        level = mc.level;
        mob = payload.mob();
        ticks = 0;
        mc.getSoundManager().stop(null, SoundSource.MUSIC);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.LODESTONE_COMPASS_LOCK, 0.7f, 1));
    }

    /** Whom this player faces, or -1. */
    public static int mob() {
        return mob;
    }

    /** How far in the bars are, from 0 to 1. */
    public static float shown() {
        return shown;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != level) {
            mob = -1;
            shown = before = 0;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (mob != -1 && (++ticks > LONGEST || !(mc.level.getEntity(mob) instanceof LivingEntity one && one.isAlive()))) {
            mob = -1;
        }
        before = shown;
        shown = mob != -1 ? Math.min(1, shown + 1 / TICKS_IN) : Math.max(0, shown - 1 / TICKS_OUT);
    }

    /** Neither music, nor weather, nor the voices of the others, but for a warning. */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        SoundInstance sound = event.getOriginalSound();
        Entity one = mob == -1 || Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(mob);
        if (one == null) {
            return;
        }
        boolean silenced = switch (sound.getSource()) {
            case MUSIC, AMBIENT, WEATHER -> true;
            case HOSTILE, NEUTRAL -> !sound.isRelative() && !WARNINGS.contains(sound.getLocation())
                    && one.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) > ITSELF * ITSELF;
            default -> false;
        };
        if (silenced) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerBelowAll(LAYER, FaceOffSign::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        float in = Mth.lerp(delta.getGameTimeDeltaPartialTick(false), before, shown);
        if (in <= 0 || Minecraft.getInstance().options.hideGui) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int bar = Math.round(height * BAR * in * (2 - in));
        graphics.fill(0, 0, width, bar, 0xFF000000);
        graphics.fill(0, height - bar, width, height, 0xFF000000);
    }
}
