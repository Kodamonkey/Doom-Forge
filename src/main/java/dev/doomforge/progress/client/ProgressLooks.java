package dev.doomforge.progress.client;

import dev.doomforge.DoomForge;
import dev.doomforge.progress.EmberFlaskItem;
import dev.doomforge.progress.ProgressRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** How the flask, the embers and the smoke look. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ProgressLooks {
    private static final int EMBER_TEXT = 0xFFD257;
    private static final int EMPTY_TEXT = 0x9A8F94;

    private ProgressLooks() {
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ProgressRegistry.EMBER_FLASK.get(),
                ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "empty"),
                (stack, level, entity, seed) -> ClientProgress.flaskEmptiness()));
    }

    @SubscribeEvent
    public static void onParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ProgressRegistry.EMBER.get(), EmberParticle.Provider::new);
        event.registerSpriteSet(ProgressRegistry.FORGE_SMOKE.get(), ForgeSmokeParticle.Provider::new);
    }

    @SubscribeEvent
    public static void onDecorations(RegisterItemDecorationsEvent event) {
        event.register(ProgressRegistry.EMBER_FLASK, ProgressLooks::drawCharges);
    }

    /** The drinks left, where other items show how many there are. */
    private static boolean drawCharges(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        if (Minecraft.getInstance().player == null) {
            return false;
        }
        int charges = EmberFlaskItem.charges(Minecraft.getInstance().player);
        String text = Integer.toString(charges);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.drawString(font, text, x + 17 - font.width(text), y + 9, charges > 0 ? EMBER_TEXT : EMPTY_TEXT, true);
        graphics.pose().popPose();
        return true;
    }
}
