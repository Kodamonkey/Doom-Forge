package dev.doomforge.sorcery.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryFacts;
import dev.doomforge.sorcery.core.CastDecision;
import dev.doomforge.sorcery.core.CastRules;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRejectedPayload;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import dev.doomforge.sorcery.server.SpellEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Sorcery keys on the client. It checks the rules against its synced copy of the essence to answer
 * at once, then asks the server. It never charges or records anything locally: the real state comes
 * back through the attachment sync.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientSorcery {
    private static final float FIZZLE_VOLUME = 0.3F;

    /** Repulsion key state at the previous tick, for rising-edge detection. */
    private static boolean repulsionWasDown;
    /** Client ticks since the last accepted local cast; drives the essence bar's visibility. */
    private static int ticksSinceCast = Integer.MAX_VALUE;

    private ClientSorcery() {
    }

    public static int ticksSinceCast() {
        return ticksSinceCast;
    }

    /** Static state must not leak into the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        repulsionWasDown = false;
        ticksSinceCast = Integer.MAX_VALUE;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (ticksSinceCast < Integer.MAX_VALUE) {
            ticksSinceCast++;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        // Same edge rule as the dash (ClientMobility): a real click while the key was up at the
        // previous tick. Held-key auto-repeat and the re-sync of held keys after a screen closes do
        // not cast. The click queue is drained every tick so it never piles up.
        boolean down = SorceryKeys.REPULSION.isDown();
        boolean clicked = false;
        while (SorceryKeys.REPULSION.consumeClick()) {
            clicked = true;
        }
        boolean edge = clicked && !repulsionWasDown;
        repulsionWasDown = down;
        if (player == null || mc.screen != null) {
            return;
        }
        // The bolt (V) and the aegis (B) are wired in Tasks 5 and 6.
        if (edge) {
            tryCast(player, Spell.REPULSION);
        }
    }

    /** Network handler for a refused cast. Runs on the main thread, on a client only. */
    public static void onRejected(SorceryRejectedPayload payload) {
        if (payload.spell() == null || payload.reason() == null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            fizzle(player);
        }
    }

    private static void tryCast(LocalPlayer player, Spell spell) {
        CastDecision decision = CastRules.decide(spell, 0, SorceryAttachments.state(player),
                SorceryFacts.read(player), ServerConfig.sorcery());
        if (!decision.accepted()) {
            fizzle(player);
            return;
        }
        if (spell == Spell.REPULSION) {
            player.playSound(SpellEffects.REPULSION_SOUND, SpellEffects.REPULSION_VOLUME, SpellEffects.REPULSION_PITCH);
        }
        ticksSinceCast = 0;
        Vector3f aim = Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector();
        PacketDistributor.sendToServer(
                new SorceryRequestPayload(SorceryAction.CAST, spell, 0, aim.x(), aim.y(), aim.z()));
    }

    /** A short local fizzle; only this player hears it. */
    private static void fizzle(LocalPlayer player) {
        player.playSound(SoundEvents.FIRE_EXTINGUISH, FIZZLE_VOLUME, 1.6F);
    }
}
