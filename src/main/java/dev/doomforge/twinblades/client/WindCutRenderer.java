package dev.doomforge.twinblades.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.sorcery.client.EnergyQueue;
import dev.doomforge.twinblades.TwinBladesEntities;
import dev.doomforge.twinblades.WindCut;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The cut of air in flight. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class WindCutRenderer extends EntityRenderer<WindCut> {
    private static final float FADES_IN = 1.5F;
    private static final float FADES_OUT = 2.5F;

    private WindCutRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TwinBladesEntities.WIND_CUT.get(), WindCutRenderer::new);
    }

    @Override
    public void render(WindCut cut, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        Vec3 way = cut.getDeltaMovement();
        float age = cut.tickCount + partialTick;
        float left = (float) (FormSpec.of(Form.WIND_BLADE).reach() / WindCut.SPEED) - age;
        float strength = Mth.clamp(0.35F + age / FADES_IN, 0, 1) * Mth.clamp(left / FADES_OUT, 0.15F, 1);
        if (way.lengthSqr() > 1.0E-8) {
            EnergyQueue.draw(poses, buffers, (at, out) -> AirCutLook.draw(at, out, way, (float) WindCut.HALF_WIDTH,
                    age * (float) WindCut.SPEED, strength));
        }
        super.render(cut, yaw, partialTick, poses, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(WindCut cut) {
        return TextureAtlas.LOCATION_BLOCKS; // Never used: nothing here has a texture.
    }
}
