package dev.doomforge.saga;

import dev.doomforge.config.SagaConfig;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.murk.Murk;
import dev.doomforge.progress.Forges;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** What the saga saves, what it teaches and how it reaches whoever was already playing. */
public final class SagaModule {
    private SagaModule() {
    }

    /** Called once by {@code DoomForge}, after the parts it builds on. */
    public static void register(IEventBus modBus) {
        Gifts.register();
        SagaRecord.REGISTRY.register(modBus);
        Forges.onRest(Arrivals::onRest);
        // After what the first version still owed them has been settled.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SagaModule::onLogin);
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            meet(player);
        }
    }

    /**
     * Brings a world and a player of any version up to the saga. Each step looks at what is already there: again, it
     * changes nothing. Nothing at all while the saga is off.
     */
    public static void meet(ServerPlayer player) {
        if (!SagaConfig.enabled()) {
            return;
        }
        if (DeepAttachments.of(player).victories() > 0 && !Murk.golden(player.server.overworld())) {
            Murk.turnGolden(player.server); // Beaten when the fog did not change yet, or in another world.
        }
        SagaWorld.open(player.server);
        SagaRecord.open(player);
    }
}
