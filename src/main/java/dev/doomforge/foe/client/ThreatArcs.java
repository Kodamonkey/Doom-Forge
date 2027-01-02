package dev.doomforge.foe.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.doomforge.DoomForge;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.EdgeSight;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.grave.client.MapHud;
import dev.doomforge.mobility.client.HudRoom;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * An arc to one side of the screen, or just under the crosshair for somebody right behind, with the silhouette of whoever is about to strike this player from where they
 * are not looking.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ThreatArcs {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "threat_arcs");
    private static final ResourceLocation ARC = FoeCues.texture("threat_arc");
    private static final ResourceLocation PERSON = FoeCues.texture("threat_person");
    private static final ResourceLocation BEAST = FoeCues.texture("threat_beast");
    private static final ResourceLocation SPIDER = FoeCues.texture("threat_spider");
    private static final ResourceLocation BOW = FoeCues.texture("threat_bow");
    private static final int ARC_WIDTH = 96;
    private static final int ARC_HEIGHT = 28;
    private static final int ICON = 16;
    /** Shares of the width and the height of the screen. */
    private static final float ACROSS = 0.36f;
    private static final float DOWN = 0.32f;
    /** Pixels from the bottom that the usual rows take with both of our bars over them. */
    private static final int BARS = 76;

    private record Threat(LivingEntity by, FoeMove move) {}

    private static final List<Threat> THREATS = new ArrayList<>();
    /** Somebody was about to strike this player when the last tick ended. */
    private static boolean warned;

    private ThreatArcs() {
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, LAYER, ThreatArcs::render);
    }

    static void startTick() {
        warned = THREATS.stream().anyMatch(threat -> striking(threat, 0));
        THREATS.clear();
    }

    static void notice(LivingEntity by, FoeMove move) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && move.target() == mc.player.getId() && by != mc.player && !move.feint()) {
            THREATS.add(new Threat(by, move));
        }
    }

    /**
     * Somebody is about to strike this player, in sight or not. The player moves before most mobs do in each tick, when
     * those have not been noticed yet: this is what the tick before knew.
     */
    public static boolean warned() {
        return warned;
    }

    private static boolean striking(Threat threat, float partialTick) {
        StrikePhase phase = threat.move.phase(threat.by, partialTick);
        return !threat.by.isRemoved() && (phase == StrikePhase.WINDUP || phase == StrikePhase.ACTIVE);
    }

    /** How many are drawn now, for the tests. */
    public static int shown() {
        int count = 0;
        for (Threat threat : THREATS) {
            if (hidden(threat, 1)) {
                count++;
            }
        }
        return count;
    }

    /** About to strike, and out of sight. */
    private static boolean hidden(Threat threat, float partialTick) {
        return striking(threat, partialTick) && outOfSight(threat.by, partialTick);
    }

    static boolean outOfSight(LivingEntity who, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 to = who.getEyePosition(partialTick).subtract(camera.getPosition());
        double aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        return !EdgeSight.seen(to.x, to.y, to.z, camera.getYRot(), camera.getXRot(), mc.options.fov().get(), aspect);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (THREATS.isEmpty() || mc.options.hideGui || mc.player == null || !ClientConfig.showThreatArcs()) {
            return;
        }
        for (Threat threat : THREATS) {
            float partialTick = delta.getGameTimeDeltaPartialTick(false);
            if (hidden(threat, partialTick)) {
                draw(graphics, mc.gameRenderer.getMainCamera(), threat, partialTick);
            }
        }
        graphics.setColor(1, 1, 1, 1);
    }

    private static void draw(GuiGraphics graphics, Camera camera, Threat threat, float partialTick) {
        float t = threat.move.elapsed(threat.by, partialTick);
        float near = Mth.clamp(t / threat.move.windup(), 0, 1);
        arc(graphics, camera, threat.by, partialTick, color(threat.move.power()), Mth.clamp(t / 2, 0, 1) * (0.75f + 0.25f * near),
                0.8f + 0.35f * near * near, () -> graphics.blit(icon(threat), -ICON / 2, -ICON / 2, 0, 0, ICON, ICON, ICON, ICON));
    }

    /** On the side of the screen where somebody is. {@code icon} is drawn around the origin. */
    static void arc(GuiGraphics graphics, Camera camera, LivingEntity who, float partialTick, int color, float alpha, float scale,
            Runnable icon) {
        Vec3 to = who.getPosition(partialTick).subtract(camera.getPosition());
        float bearing = EdgeSight.bearing(to.x, to.z, camera.getYRot());
        float x = graphics.guiWidth() * (0.5f + ACROSS * Mth.sin(bearing * Mth.DEG_TO_RAD));
        float cos = Mth.cos(bearing * Mth.DEG_TO_RAD);
        float down = graphics.guiHeight() * DOWN;
        if (cos < 0) {
            // Behind, it stays over the hearts and the bars, which are drawn on top of it.
            down = Math.min(down, Math.max(24, graphics.guiHeight() / 2f - Math.max(BARS, HudRoom.reached()) - 18));
        }
        float y = graphics.guiHeight() * 0.5f - down * cos;
        // The map is drawn over it: beside it, then.
        float sin = Math.abs(Mth.sin(bearing * Mth.DEG_TO_RAD));
        float wide = (ARC_WIDTH * Math.abs(cos) + ARC_HEIGHT * sin) * scale / 2;
        float tall = (ARC_WIDTH * sin + ARC_HEIGHT * Math.abs(cos)) * scale / 2;
        float middle = graphics.guiWidth() * 0.5f;
        float room = Math.max(0, (float) MapHud.beside(graphics, partialTick, (int) (y - tall), (int) (y + tall), x > middle) - wide);
        x = middle + Mth.clamp(x - middle, -room, room);
        RenderSystem.enableBlend();
        graphics.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, alpha);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().pushPose();
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(bearing));
        graphics.pose().scale(scale, scale, 1);
        graphics.blit(ARC, -ARC_WIDTH / 2, -ARC_HEIGHT / 2, 0, 0, ARC_WIDTH, ARC_HEIGHT, ARC_WIDTH, ARC_HEIGHT);
        graphics.pose().popPose();
        // Inside the arc, upright. Closer to it below, where the crosshair is near.
        float in = (17 - 9 * Math.max(0, -cos)) * scale;
        graphics.pose().translate(-Mth.sin(bearing * Mth.DEG_TO_RAD) * in, Mth.cos(bearing * Mth.DEG_TO_RAD) * in, 0);
        icon.run();
        graphics.pose().popPose();
        RenderSystem.disableBlend();
    }

    private static int color(BlowPower power) {
        return switch (power) {
            case NORMAL -> 0xFFE9C8;
            case STRONG -> 0x6CEB8C;
            case UNSTOPPABLE -> 0xFF5A46;
            case MAGIC -> 0xBE86FF;
        };
    }

    private static ResourceLocation icon(Threat threat) {
        if (threat.move.id().equals(FoeMove.BOW)) {
            return BOW;
        }
        if (threat.by instanceof Spider) {
            return SPIDER;
        }
        return threat.by.getBbWidth() >= threat.by.getBbHeight() * 0.8f ? BEAST : PERSON;
    }
}
