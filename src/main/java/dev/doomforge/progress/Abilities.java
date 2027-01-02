package dev.doomforge.progress;

import dev.doomforge.config.ProgressConfig;
import dev.doomforge.progress.core.Ability;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;

/**
 * The only place that answers whether a player knows something. The same on both sides, but a client only knows
 * about its own player: ask the server, or send what has to be seen, for anybody else.
 */
public final class Abilities {
    private static final StreamCodec<RegistryFriendlyByteBuf, Set<Ability>> SET_CODEC =
            StreamCodec.of((buf, abilities) -> buf.writeEnumSet(EnumSet.copyOf(abilities), Ability.class),
                    buf -> buf.readEnumSet(Ability.class));

    /** What somebody may do for a while without having learnt it. Never saved: leaving or dying gives it back. */
    private static final Supplier<AttachmentType<Set<Ability>>> LENT = ProgressAttachments.REGISTRY.register("lent",
            () -> AttachmentType.<Set<Ability>>builder(() -> EnumSet.noneOf(Ability.class))
                    .sync((holder, to) -> holder == to, SET_CODEC).build());

    private Abilities() {
    }

    /** Loads the class, and with it what it registers. */
    static void register() {
    }

    /** Whether they can use it now: theirs or lent. */
    public static boolean has(Player player, Ability ability) {
        return learnt(player, ability) || lent(player, ability);
    }

    /** Whether it is theirs: what the tree shows and what opens the next one. */
    public static boolean learnt(Player player, Ability ability) {
        return !ProgressConfig.enabled() || ProgressAttachments.of(player).state().knows(ability);
    }

    private static boolean lent(Player player, Ability ability) {
        Set<Ability> lent = player.getExistingDataOrNull(LENT);
        return lent != null && lent.contains(ability);
    }

    /** Exactly these and no others, until {@link #giveBack}: for a place where things are tried before having them. */
    public static void lend(ServerPlayer player, Collection<Ability> abilities) {
        Set<Ability> lent = EnumSet.noneOf(Ability.class);
        lent.addAll(abilities);
        player.setData(LENT, lent);
    }

    public static void giveBack(ServerPlayer player) {
        if (player.hasData(LENT)) {
            player.removeData(LENT);
        }
    }
}
