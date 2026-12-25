package dev.doomforge.progress;

import dev.doomforge.path.Deeds;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.progress.net.NoticePayload;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** What a player has achieved. Kept on death. */
public final class Progress {
    private static GuideTargets guide =
            player -> GuideTargets.Answer.nothing(Component.translatable("guide.doomforge.no_structures"));
    private static DeepGate gate = new DeepGate() {
    };

    private Progress() {
    }

    /** Gives the embers this source is worth, as long as it still gives any to this player, and tells them. */
    public static void award(ServerPlayer player, EmberSource source) {
        int embers = ProgressAttachments.of(player).state().award(source);
        if (embers == 0) {
            return;
        }
        ProgressAttachments.sync(player);
        Deeds.look(player);
        NoticePayload.send(player, NoticePayload.Kind.EMBER,
                Component.translatable(embers == 1 ? "notice.doomforge.ember" : "notice.doomforge.embers", embers),
                Component.translatable("notice.doomforge.ember.detail"));
        chime(player, 1.4F);
    }

    /** For ever: a seal is written in the player, it is not something that can be lost. */
    public static void grantSeal(ServerPlayer player, Seal seal) {
        PlayerProgress progress = ProgressAttachments.of(player);
        if (!progress.state().grant(seal)) {
            return;
        }
        ProgressAttachments.sync(player);
        Deeds.look(player);
        NoticePayload.send(player, NoticePayload.Kind.SEAL,
                Component.translatable("notice.doomforge.seal", sealName(seal)),
                progress.state().doorOpen() ? Component.translatable("notice.doomforge.seal.all")
                        : Component.translatable("notice.doomforge.seal.detail", progress.state().seals().size()));
        chime(player, 0.7F);
    }

    public static boolean hasSeal(Player player, Seal seal) {
        return ProgressAttachments.of(player).state().has(seal);
    }

    public static Component sealName(Seal seal) {
        return Component.translatable("seal.doomforge." + seal.name().toLowerCase(Locale.ROOT));
    }

    /** Who decides where the guide ember points. */
    public static GuideTargets guide() {
        return guide;
    }

    public static void setGuide(GuideTargets targets) {
        guide = targets;
    }

    /** What is behind "Descend". */
    public static DeepGate gate() {
        return gate;
    }

    public static void setGate(DeepGate newGate) {
        gate = newGate;
    }

    private static void chime(ServerPlayer player, float pitch) {
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, pitch);
        player.playNotifySound(SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.35F, pitch);
    }
}
