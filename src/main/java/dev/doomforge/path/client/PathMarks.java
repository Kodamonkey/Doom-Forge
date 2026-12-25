package dev.doomforge.path.client;

import dev.doomforge.DoomForge;
import dev.doomforge.grave.client.MapMarks;
import dev.doomforge.grave.client.MapMarks.Kind;
import dev.doomforge.grave.client.MapMarks.Mark;
import dev.doomforge.path.PlayerPath;
import dev.doomforge.path.core.KnownPlaces.Known;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** The road on the map: the forges of this player, the last spark, and the places they have come near to. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class PathMarks {
    private static final String SOURCE = "path";
    private static final int EVERY = 5;

    /** What the map was told last, to tell it only of changes. */
    private static List<Mark> told = List.of();

    private PathMarks() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.tickCount % EVERY != 0) {
            return;
        }
        List<Mark> marks = marks(ProgressAttachments.of(mc.player), PlayerPath.of(mc.player));
        if (!marks.equals(told)) {
            told = marks;
            MapMarks.set(SOURCE, marks);
        }
    }

    private static List<Mark> marks(PlayerProgress progress, PlayerPath path) {
        List<Mark> marks = new ArrayList<>();
        progress.forges().forEach(f -> marks.add(new Mark(Kind.FORGE, f.dimension(), Vec3.atCenterOf(f.pos()))));
        progress.lastSpark().ifPresent(s -> marks.add(new Mark(Kind.SPARK, s.dimension(), Vec3.atCenterOf(s.pos()))));
        for (Known place : path.places().all()) {
            // Of a lit forge the fire itself is marked, and of a broken heart there is nothing left.
            if (!place.cleared() || place.kind() != PlaceKind.FORGE && place.kind() != PlaceKind.HEART) {
                marks.add(new Mark(place.cleared() ? Kind.CLEARED : Kind.STRUCTURE, Level.OVERWORLD, place.x() + 0.5, place.y(), place.z() + 0.5));
            }
        }
        return marks;
    }

    /** The map has forgotten everything too. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        told = List.of();
    }
}
