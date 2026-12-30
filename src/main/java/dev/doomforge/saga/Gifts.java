package dev.doomforge.saga;

import dev.doomforge.config.ProgressConfig;
import dev.doomforge.config.SagaConfig;
import dev.doomforge.progress.WorldSaves;
import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.saga.core.Gift;
import dev.doomforge.saga.core.Node;
import dev.doomforge.saga.core.Skills;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;

/**
 * The only place that answers whether the saga has taught something to a player. The same on both sides, but a client
 * only knows about its own player: ask the server, or send what has to be seen, for anybody else.
 */
public final class Gifts {
    private static final StreamCodec<RegistryFriendlyByteBuf, Set<Gift>> SET_CODEC =
            StreamCodec.of((buf, gifts) -> buf.writeEnumSet(EnumSet.copyOf(gifts), Gift.class),
                    buf -> buf.readEnumSet(Gift.class));

    /** What somebody may do for a while without having learnt it. Never saved: leaving or dying gives it back. */
    private static final Supplier<AttachmentType<Set<Gift>>> LENT = SagaRecord.REGISTRY.register("saga_lent",
            () -> AttachmentType.<Set<Gift>>builder(() -> EnumSet.noneOf(Gift.class))
                    .sync((holder, to) -> holder == to, SET_CODEC).build());

    private Gifts() {
    }

    /** Loads the class, and with it what it registers. */
    static void register() {
    }

    /** Whether they can use it now: theirs or lent, and open in this server. Never while the saga is off. */
    public static boolean has(Player player, Gift gift) {
        if (!SagaConfig.enabled() || !SagaConfig.gift(gift)) {
            return false;
        }
        return !ProgressConfig.enabled() || SagaRecord.of(player).skills().has(gift) || lent(player).contains(gift);
    }

    private static Set<Gift> lent(Player player) {
        Set<Gift> lent = player.getExistingDataOrNull(LENT);
        return lent == null ? Set.of() : lent;
    }

    /**
     * For ever, and told to them, each once. Those they had, and those that this server gives to nobody, are left out.
     *
     * @return whether any was new
     */
    public static boolean give(ServerPlayer player, Collection<Gift> gifts) {
        if (!SagaConfig.enabled()) {
            return false;
        }
        Set<Gift> fresh = EnumSet.noneOf(Gift.class);
        for (Gift gift : gifts) {
            if (SagaConfig.gift(gift) && !SagaRecord.of(player).skills().has(gift)) {
                fresh.add(gift);
            }
        }
        if (fresh.isEmpty()) {
            return false;
        }
        SagaRecord.change(player, saga -> saga.skills(skills -> skills.with(fresh)));
        for (Gift gift : fresh) {
            NoticePayload.send(player, NoticePayload.Kind.GIFT,
                    Component.translatable("notice.doomforge.gift", Component.translatable("gift.doomforge." + gift.id())),
                    Component.translatable("gift.doomforge." + gift.id() + ".about"));
        }
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.playNotifySound(SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.35F, 1.0F);
        WorldSaves.soon(player.server);
        return true;
    }

    public static boolean give(ServerPlayer player, Gift gift) {
        return give(player, List.of(gift));
    }

    /** Exactly these and no others, until {@link #giveBack}: for a place where things are tried before having them. */
    public static void lend(ServerPlayer player, Collection<Gift> gifts) {
        Set<Gift> lent = EnumSet.noneOf(Gift.class);
        lent.addAll(gifts);
        player.setData(LENT, lent);
    }

    public static void giveBack(ServerPlayer player) {
        if (player.hasData(LENT)) {
            player.removeData(LENT);
        }
    }

    /** The creative buttons: all that this version teaches, without a word, or nothing. Not while the saga is off. */
    public static void setAll(ServerPlayer player, boolean all) {
        if (SagaConfig.enabled()) {
            Set<Gift> gifts = all ? Gift.allBuilt() : Set.of();
            Set<Node> nodes = all ? Node.allBuilt() : Set.of();
            SagaRecord.change(player, saga -> saga.skills(old -> new Skills(gifts, nodes, all ? Skills.gradeBuilt() : 0,
                    old.chosen())));
        }
    }
}
