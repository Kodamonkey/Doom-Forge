package dev.doomforge.ruin.foundry.client;

import dev.doomforge.DoomForge;
import dev.doomforge.ruin.foundry.FoundryBlocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** What the blocks of the foundry draw besides their models. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class FoundryRenderers {
    private FoundryRenderers() {
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(FoundryBlocks.DOOR_ENTITY.get(), FoundryDoorRenderer::new);
        event.registerBlockEntityRenderer(FoundryBlocks.FIRE_JET_ENTITY.get(), FireJetRenderer::new);
    }
}
