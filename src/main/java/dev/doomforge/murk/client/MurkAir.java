package dev.doomforge.murk.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.MurkBlocks;
import dev.doomforge.murk.MurkBreath;
import dev.doomforge.murk.core.BreathState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What floats and what is heard in the fog. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class MurkAir {
    private static final int FLAKES_PER_TICK = 7;
    private static final double AROUND = 14;
    /** Crossing the edge back and forth does not repeat its sound. */
    private static final int QUIET_TICKS = 80;
    /** From here on the heart is heard, faster and faster. */
    private static final int SHORT_TICKS = 60 * 20;

    private static Drone drone;
    private static boolean inside;
    private static int sinceEdge = QUIET_TICKS;
    private static int sinceBeat;
    private static boolean warned;

    private MurkAir() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            inside = false;
            warned = false;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        drift(mc);
        hear(mc, player);
    }

    private static void drift(Minecraft mc) {
        float shown = ClientMurk.shown();
        if (shown <= 0.05F) {
            return;
        }
        RandomSource random = mc.level.random;
        ParticleOptions flake = Murk.golden(mc.level) ? MurkBlocks.GOLD.get() : MurkBlocks.ASH.get();
        Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
        for (int i = 0; i < FLAKES_PER_TICK; i++) {
            double x = at.x + (random.nextDouble() - 0.5) * 2 * AROUND;
            double y = at.y + (random.nextDouble() - 0.4) * AROUND;
            double z = at.z + (random.nextDouble() - 0.5) * 2 * AROUND;
            if (random.nextFloat() < shown && Murk.veil(mc.level, x, y, z) > 0.3) {
                mc.level.addParticle(flake, x, y, z, 0, 0, 0);
            }
        }
    }

    private static void hear(Minecraft mc, LocalPlayer player) {
        boolean harmful = !Murk.golden(mc.level);
        if (harmful && ClientMurk.shown() > 0.05F && (drone == null || drone.isStopped())) {
            drone = new Drone();
            mc.getSoundManager().play(drone);
        }
        sinceEdge++;
        boolean now = MurkBreath.isLosing(player);
        if (now != inside && sinceEdge >= QUIET_TICKS) {
            sinceEdge = 0;
            if (now) {
                play(mc, SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), 0.6F, 0.7F);
            } else {
                play(mc, SoundEvents.PLAYER_BREATH, 0.5F, 0.8F);
            }
        }
        inside = now;

        BreathState breath = MurkAttachments.breath(player);
        int threshold = Math.min(SHORT_TICKS, MurkConfig.breath().maxTicks() / 3);
        boolean isShort = now && breath.left() < threshold;
        if (!isShort) {
            warned &= now;
            sinceBeat = 0;
            return;
        }
        if (!warned) {
            warned = true;
            player.displayClientMessage(Component.translatable("message.doomforge.murk.short_breath"), true);
        }
        if (++sinceBeat >= 14 + 26 * breath.left() / threshold) {
            sinceBeat = 0;
            play(mc, SoundEvents.WARDEN_HEARTBEAT, 0.9F, 0.9F);
        }
    }

    /** In the ears, not at a place. */
    private static void play(Minecraft mc, SoundEvent sound, float volume, float pitch) {
        mc.player.playNotifySound(sound, SoundSource.AMBIENT, volume, pitch);
    }

    /** A low wind for as long as the fog is around, as loud as it is thick. */
    private static final class Drone extends AbstractTickableSoundInstance {
        private static final float LOUDEST = 0.75F;

        Drone() {
            super(SoundEvents.AMBIENT_SOUL_SAND_VALLEY_LOOP.value(), SoundSource.AMBIENT,
                    SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            relative = true;
            pitch = 0.75F;
            volume = 0.01F;
        }

        @Override
        public void tick() {
            volume = LOUDEST * ClientMurk.shown() * (1 - ClientMurk.gold());
            if (volume <= 0 || Minecraft.getInstance().level == null) {
                stop();
            }
        }
    }
}
