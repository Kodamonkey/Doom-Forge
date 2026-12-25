package dev.doomforge.combat;

import dev.doomforge.DoomForge;
import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Per-player combat data. Never saved; except the streak, each side runs its own. It starts clean on every player object. */
public final class CombatAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    public static final Supplier<AttachmentType<CombatData>> DATA =
            REGISTRY.register("combat_data", () -> AttachmentType.builder(() -> new CombatData()).build());

    /** Hits in a row, sent to the player and to everyone watching: with a full streak the weapon glows. */
    public static final Supplier<AttachmentType<Integer>> STREAK = REGISTRY.register("streak",
            () -> AttachmentType.builder(() -> 0).sync(ByteBufCodecs.VAR_INT).build());

    private CombatAttachments() {
    }

    public static int streak(Player player) {
        return player.getData(STREAK);
    }

    public static CombatData data(Player player) {
        return player.getData(DATA);
    }
}
