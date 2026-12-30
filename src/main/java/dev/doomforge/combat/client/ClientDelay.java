package dev.doomforge.combat.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.net.DelayAnswerPayload;
import dev.doomforge.combat.net.DelayAskPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Answers when the server asks how far away this player is. In the tick, and not as soon as it is heard: a press waits
 * for the tick too, and what is measured is how long a press takes.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientDelay {
    private static final List<Integer> ASKED = new ArrayList<>();

    private ClientDelay() {
    }

    /** Network handler. Runs on the main thread, on a client only. */
    public static void onAsk(DelayAskPayload payload) {
        ASKED.add(payload.number());
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        if (!ASKED.isEmpty() && Minecraft.getInstance().getConnection() != null) {
            ASKED.forEach(number -> PacketDistributor.sendToServer(new DelayAnswerPayload(number, AnimClock.ticks())));
        }
        ASKED.clear();
    }
}
