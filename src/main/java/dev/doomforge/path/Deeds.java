package dev.doomforge.path;

import dev.doomforge.DoomForge;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.deep.DeepVictory;
import dev.doomforge.deep.Hall;
import dev.doomforge.lesson.Lessons;
import dev.doomforge.path.core.Deed;
import dev.doomforge.path.core.PastDeeds;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.Tempers;
import dev.doomforge.progress.core.Tempering;
import dev.doomforge.rival.RivalRecord;
import java.util.function.Supplier;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tells the advancements what a player has done. Cheap to call again for something done long ago. */
public final class Deeds {
    public static final DeferredRegister<CriterionTrigger<?>> REGISTRY =
            DeferredRegister.create(Registries.TRIGGER_TYPE, DoomForge.MOD_ID);
    private static final Supplier<DeedTrigger> TRIGGER = REGISTRY.register("deed", DeedTrigger::new);

    private Deeds() {
    }

    public static void done(ServerPlayer player, Deed deed) {
        if (Lessons.in(player)) {
            return; // Learning it is not having done it.
        }
        TRIGGER.get().trigger(player, deed.id());
    }

    /** Whatever can be told from what is saved of them. After anything of it changes, and on joining. */
    public static void look(ServerPlayer player) {
        PlayerProgress progress = ProgressAttachments.of(player);
        PastDeeds.of(progress.state(), progress.forges().size(), kind -> RivalRecord.victories(player, kind),
                DeepAttachments.of(player).victories()).forEach(deed -> done(player, deed));
    }

    static void onLogin(ServerPlayer player) {
        look(player);
        if (player.getInventory().contains(stack -> Tempers.level(stack) >= Tempering.MAX_LEVEL)) {
            done(player, Deed.FULL_TEMPER);
        }
    }

    static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTo() == Hall.DEEP) {
            done(player, Deed.DEEP_FORGE);
        }
    }

    static void onVictory(DeepVictory victory) {
        done(victory.player(), Deed.VHAL);
        if (victory.echo() > 0) {
            done(victory.player(), Deed.ECHO);
        }
        if (!victory.drank()) {
            done(victory.player(), Deed.VHAL_DRY);
        }
    }
}
