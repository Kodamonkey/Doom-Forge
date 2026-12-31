package dev.doomforge.rival.client;

import dev.doomforge.DoomForge;
import dev.doomforge.grave.client.MapMarks;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.rival.RivalRecord;
import dev.doomforge.rival.Ysra;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The bodies of the rivals, and where they wait on the map. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class RivalClient {
    /** For whoever wears the same body with another skin, too. */
    public static final ModelLayerLocation KNIGHT = layer("rune_knight");
    public static final ModelLayerLocation ARCANIST = layer("renegade_arcanist");
    private static final ModelLayerLocation OREN = layer("oren");
    private static final ModelLayerLocation YSRA = layer("ysra");
    private static final ModelLayerLocation CLAVO = layer("clavo");
    private static final String SOURCE = "rival";

    /** What the map was told last, to tell it only of changes. */
    private static List<RivalRecord.Spot> told = List.of();

    private RivalClient() {
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, name), "main");
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(KNIGHT, KnightShape::create);
        event.registerLayerDefinition(ARCANIST, ArcanistShape::create);
        event.registerLayerDefinition(OREN, OrenShape::create);
        event.registerLayerDefinition(YSRA, YsraShape::create);
        event.registerLayerDefinition(CLAVO, ClavoShape::create);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RivalEntities.RUNE_KNIGHT.get(),
                c -> new RivalRenderer<>(c, new KnightModel<>(c.bakeLayer(KNIGHT)), "rune_knight"));
        event.registerEntityRenderer(RivalEntities.RENEGADE_ARCANIST.get(),
                c -> new RivalRenderer<>(c, new ArcanistModel<>(c.bakeLayer(ARCANIST)), "renegade_arcanist"));
        ClavoPoses.teach();
        event.registerEntityRenderer(RivalEntities.CLAVO.get(), c -> new RivalRenderer<>(c, new ClavoModel(c.bakeLayer(CLAVO)), "clavo"));
        SwornPoses.teach();
        event.registerEntityRenderer(RivalEntities.OREN.get(), c -> new OrenRenderer(c, new OrenModel(c.bakeLayer(OREN))));
        event.registerEntityRenderer(RivalEntities.YSRA.get(), c -> new SwornRenderer<Ysra, YsraModel>(c,
                new YsraModel(c.bakeLayer(YSRA)), "ysra", "shine_blade", Ysra.DIES, 10) {
            /** It goes with her: when she folds up to be somewhere else, and when she dies. */
            @Override
            protected float getShadowRadius(Ysra ysra) {
                float left = Math.min(1 - ysra.folded(1), 1 - (float) ysra.deathTime / Ysra.DIES);
                return super.getShadowRadius(ysra) * Math.max(0, left);
            }
        });
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        List<RivalRecord.Spot> spots = mc.player == null ? List.of() : RivalRecord.marks(mc.player);
        if (!spots.equals(told)) {
            told = spots;
            MapMarks.set(SOURCE, spots.stream().map(s -> new MapMarks.Mark(MapMarks.Kind.RIVAL, s.dimension(), s.at())).toList());
        }
    }
}
