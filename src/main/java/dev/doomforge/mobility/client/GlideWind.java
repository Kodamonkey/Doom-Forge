package dev.doomforge.mobility.client;

import dev.doomforge.mobility.MobilityAttachments;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** The air under the wings, for the one who glides. It fades in, and out once they close. */
final class GlideWind extends AbstractTickableSoundInstance {
    private static final float LOUDEST = 0.22F;
    private static final float STEP = 0.03F;

    private final LocalPlayer player;

    GlideWind(LocalPlayer player) {
        super(SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.pitch = 0.8F;
        this.relative = true;
    }

    @Override
    public void tick() {
        boolean gliding = !player.isRemoved() && MobilityAttachments.gliding(player);
        volume = Math.min(LOUDEST, volume + (gliding ? STEP : -STEP));
        if (volume <= 0) {
            stop();
        }
    }
}
