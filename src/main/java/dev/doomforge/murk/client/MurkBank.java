package dev.doomforge.murk.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import dev.doomforge.DoomForge;
import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.MurkView;
import java.io.IOException;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The fog from outside, so that one sees it before walking into it. Its {@link BankShape} is made again only
 * when the player has walked a while or something has changed; each frame just draws it.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class MurkBank {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/effect/murk_mist.png");
    private static final int FURTHEST = 192;
    private static final int WALKED = 16;
    /** Chunks go on arriving: every so often it looks again. */
    private static final int AGAIN_TICKS = 60;

    /** Added to its colour in the dark: against the night sky it has to be seen too. */
    private static final float PALE_AT_NIGHT = 0.07F;

    private static final Part SHEETS = new Part();
    private static final Part PUFFS = new Part();
    private static MurkView madeFor;
    private static ClientLevel madeIn;
    private static int originX;
    private static int originZ;
    private static int age;

    /** One of the two meshes, with its shader. */
    private static final class Part {
        private ShaderInstance shader;
        private VertexBuffer mesh;
        private boolean empty = true;

        void put(@Nullable MeshData data) {
            empty = data == null;
            if (data == null) {
                return;
            }
            if (mesh == null) {
                mesh = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            }
            mesh.bind();
            mesh.upload(data);
            VertexBuffer.unbind();
        }

        void draw(Matrix4f pose) {
            if (!empty && shader != null) {
                mesh.bind();
                mesh.drawWithShader(pose, RenderSystem.getProjectionMatrix(), shader);
                VertexBuffer.unbind();
            }
        }
    }

    private MurkBank() {
    }

    @SubscribeEvent
    public static void onShaders(RegisterShadersEvent event) throws IOException {
        register(event, "murk_sheet", s -> SHEETS.shader = s);
        register(event, "murk_puff", s -> PUFFS.shader = s);
    }

    private static void register(RegisterShadersEvent event, String name, Consumer<ShaderInstance> use)
            throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, name),
                DefaultVertexFormat.POSITION_TEX_COLOR), use);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.getCameraEntity() == null || level.dimension() != Level.OVERWORLD
                || !MurkConfig.enabled() || level.getDifficulty() == Difficulty.PEACEFUL) {
            clear();
            madeFor = null;
            madeIn = null;
            return;
        }
        Vec3 at = mc.getCameraEntity().position();
        MurkView view = level.getData(MurkAttachments.VIEW);
        if (view == madeFor && level == madeIn && ++age < AGAIN_TICKS
                && Math.abs(at.x - originX) <= WALKED && Math.abs(at.z - originZ) <= WALKED) {
            return;
        }
        madeFor = view;
        madeIn = level;
        age = 0;
        originX = Mth.floor(at.x / BankShape.CELL) * BankShape.CELL;
        originZ = Mth.floor(at.z / BankShape.CELL) * BankShape.CELL;
        if (view.mist() == null) {
            clear();
            return;
        }
        int blocks = Math.min(FURTHEST, (mc.options.getEffectiveRenderDistance() + 1) * 16);
        BankShape shape = new BankShape(level, view, originX, originZ, blocks / BankShape.CELL);
        if (shape.isEmpty()) {
            clear();
        } else {
            SHEETS.put(shape.sheets());
            PUFFS.put(shape.puffs());
        }
    }

    private static void clear() {
        SHEETS.empty = true;
        PUFFS.empty = true;
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        // Before the particles: they write their depth, and would leave holes in it.
        // Inside, the fog itself hides everything this could show.
        float seen = 1 - ClientMurk.shown() * Mth.lerp(ClientMurk.gold(), 1, 0.5F);
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || SHEETS.empty && PUFFS.empty
                || seen <= 0.01F) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        Vec3 c = ClientMurk.colour();
        float pale = PALE_AT_NIGHT * (1 - (float) Math.min(1, Math.max(c.x, Math.max(c.y, c.z)) * 2));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.setShaderColor((float) c.x + pale, (float) c.y + pale, (float) c.z + pale, seen);
        Matrix4f pose = new Matrix4f(RenderSystem.getModelViewMatrix()).translate((float) (originX - camera.x),
                (float) -camera.y, (float) (originZ - camera.z));
        SHEETS.draw(pose);
        PUFFS.draw(pose);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }
}
