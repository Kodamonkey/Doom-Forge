package dev.doomforge.combat.client;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.mobility.client.HudRoom;
import dev.doomforge.mobility.core.StaminaBar;
import dev.doomforge.stamina.Stamina;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** One mark for each hit of the streak, beside the stamina bar. Full, they shine; without stamina for it, they do not. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class StreakHud {
    private static final ResourceLocation LAYER_ID = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "streak");
    private static final ResourceLocation EMPTY = sprite("streak_empty");
    private static final ResourceLocation HIT = sprite("streak_hit");
    private static final ResourceLocation FULL = sprite("streak_full");
    private static final int SIZE = 9;
    private static final int STEP = 8;
    /** From the middle of the screen: past the end of the stamina bar. */
    private static final int LEFT = 44;

    private StreakHud() {
    }

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "hud/" + name);
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        // After the vanilla rows, like the bars: by then they say how far up they reach this frame.
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, LAYER_ID, StreakHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.options.hideGui || player == null || !ClientConfig.showStreak()
                || !CombatWeapons.isComboWeapon(player.getMainHandItem())) {
            return;
        }
        int hits = CombatAttachments.streak(player);
        if (hits <= 0) {
            return;
        }
        CriticalTuning critical = GuardConfig.critical(CombatWeapons.kind(player.getMainHandItem()));
        boolean ready = hits >= critical.streakHits() && Stamina.state(player).covers(critical.cost());
        int x = graphics.guiWidth() / 2 + LEFT;
        int y = graphics.guiHeight() - StaminaBar.bottomOffset(Math.max(mc.gui.leftHeight, mc.gui.rightHeight)) - 7;
        HudRoom.taken(graphics.guiHeight() - y);
        for (int i = 0; i < critical.streakHits(); i++) {
            graphics.blitSprite(ready ? FULL : i < hits ? HIT : EMPTY, x + i * STEP, y, SIZE, SIZE);
        }
    }
}
