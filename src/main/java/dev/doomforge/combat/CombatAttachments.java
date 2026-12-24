package dev.doomforge.combat;

import dev.doomforge.DoomForge;
import java.util.function.Supplier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Per-player combat data. Neither saved nor synced: each side runs its own and starts clean on every player object. */
public final class CombatAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    public static final Supplier<AttachmentType<CombatData>> DATA =
            REGISTRY.register("combat_data", () -> AttachmentType.builder(() -> new CombatData()).build());

    private CombatAttachments() {
    }

    public static CombatData data(Player player) {
        return player.getData(DATA);
    }
}
