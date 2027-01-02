package dev.doomforge.progress.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.lesson.LessonView;
import dev.doomforge.progress.EmberFlaskItem;
import dev.doomforge.progress.net.NextStepPayload;
import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.progress.net.OpenForgePayload;
import dev.doomforge.progress.net.SparkPayload;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What the server says about the player's road, and the key that opens the tree. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientProgress {
    /** The forge whose screen is about to open, and how long until then. */
    @Nullable
    private static BlockPos opening;
    private static int openIn;

    private ClientProgress() {
    }

    public static void onOpen(OpenForgePayload payload) {
        opening = payload.forge();
        openIn = payload.delayTicks();
        openIfDue();
    }

    public static void onNotice(NoticePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.kind() == null || mc.player == null
                || payload.kind() == NoticePayload.Kind.HINT && !ClientConfig.showHints()) {
            return;
        }
        if (payload.kind() != NoticePayload.Kind.REFUSED) {
            if (payload.kind() == NoticePayload.Kind.FORGE && mc.screen instanceof ForgeScreen) {
                mc.setScreen(null); // Another forge: they have just walked out of its fire.
            }
            Notices.add(payload);
            return;
        }
        mc.player.playSound(SoundEvents.FIRE_EXTINGUISH, 0.4F, 0.8F);
        if (mc.screen instanceof ForgeScreen screen) {
            screen.complain(payload.title());
        } else {
            mc.player.displayClientMessage(payload.title(), true);
        }
    }

    public static void onSpark(SparkPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            GuideSpark.launch(player, payload.target());
        }
    }

    public static void onNextStep(NextStepPayload payload) {
        if (payload.step() != null && Minecraft.getInstance().screen instanceof ForgeScreen screen) {
            screen.guide().onAnswer(payload);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean pressed = false;
        while (ProgressKeys.TREE.consumeClick()) {
            pressed = true;
        }
        if (mc.player == null || mc.level == null || mc.isPaused()) {
            return;
        }
        // What they have to do in a lesson is read in the same place.
        Notices.tick(mc.screen == null && LessonView.of(mc.player).isEmpty(), mc.screen instanceof ForgeScreen);
        GuideSpark.tick(mc.level);
        if (opening != null) {
            openIn--;
            openIfDue();
        }
        if (pressed && mc.screen == null) {
            mc.setScreen(new ForgeScreen(null));
        }
    }

    private static void openIfDue() {
        Minecraft mc = Minecraft.getInstance();
        if (opening == null || openIn > 0) {
            return;
        }
        BlockPos forge = opening;
        opening = null;
        // Whoever walked away or opened something else in the meantime is not dragged back.
        if (mc.player != null && mc.player.isAlive() && mc.screen == null && mc.player.canInteractWithBlock(forge, 2)) {
            mc.setScreen(new ForgeScreen(forge));
        }
    }

    /** Static state must not leak into the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    /** Nothing waiting to be told, to open or to fly, and the guide on its first page. */
    public static void clear() {
        opening = null;
        Notices.clear();
        GuideSpark.clear();
        GuideTab.forget();
    }

    /** From 0, full, to 1, empty. */
    static float flaskEmptiness() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return 0;
        }
        int capacity = EmberFlaskItem.capacity(player);
        return capacity <= 0 ? 1 : 1 - (float) EmberFlaskItem.charges(player) / capacity;
    }
}
