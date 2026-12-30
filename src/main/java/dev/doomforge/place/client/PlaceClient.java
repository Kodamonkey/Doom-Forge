package dev.doomforge.place.client;

import dev.doomforge.DoomForge;
import dev.doomforge.place.Places;
import dev.doomforge.place.net.LeavePlacePayload;
import dev.doomforge.progress.ProgressRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** What is seen in the places of the held days, and the way out of them in the pause menu. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class PlaceClient {
    private static final int BUTTON_WIDTH = 204;
    private static final int GAP = 4;

    private PlaceClient() {
    }

    @SubscribeEvent
    public static void sky(RegisterDimensionSpecialEffectsEvent event) {
        event.register(Places.HELD.location(), new PlaceSky());
    }

    /** Under the last button of the menu, as wide as it is. */
    @SubscribeEvent
    public static void onMenu(ScreenEvent.Init.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(event.getScreen() instanceof PauseScreen menu) || !menu.showsPauseMenu() || mc.level == null || !Places.is(mc.level)) {
            return;
        }
        int bottom = 0;
        for (GuiEventListener each : event.getListenersList()) {
            if (each instanceof Button button) {
                bottom = Math.max(bottom, button.getY() + button.getHeight());
            }
        }
        event.addListener(Button.builder(Component.translatable("place.doomforge.leave"), button -> {
            mc.setScreen(null); // Alone in their world, it stands still until then.
            PacketDistributor.sendToServer(new LeavePlacePayload());
        }).bounds((menu.width - BUTTON_WIDTH) / 2, Math.min(bottom + GAP, menu.height - Button.DEFAULT_HEIGHT), BUTTON_WIDTH,
                Button.DEFAULT_HEIGHT).build());
    }

    /** Ash and embers that rise from below, around whoever looks. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || !Places.is(mc.level)) {
            return;
        }
        RandomSource random = mc.level.random;
        Vec3 at = mc.player.position();
        for (int i = 0; i < 3; i++) {
            mc.level.addParticle(i > 0 ? ProgressRegistry.EMBER.get() : ParticleTypes.ASH, at.x + random.nextGaussian() * 11,
                    at.y + random.nextDouble() * 7 - 2, at.z + random.nextGaussian() * 11, 0, 0.08, 0);
        }
    }
}
