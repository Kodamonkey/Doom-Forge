package dev.doomforge.foe;

import dev.doomforge.DoomForge;
import dev.doomforge.foe.core.GroupTurns;
import dev.doomforge.foe.core.Opening;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What the blows of the monsters keep on each entity. None of it is saved: whoever is loaded again starts afresh. */
final class FoeAttachments {
    static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    /** On a mob, server only: the attack it is making. */
    static final Supplier<AttachmentType<Strikes>> STRIKES =
            REGISTRY.register("strikes", () -> AttachmentType.builder(holder -> new Strikes((Mob) holder)).build());

    /** What everybody sees of it. */
    static final Supplier<AttachmentType<FoeMove>> MOVE = REGISTRY.register("foe_move",
            () -> AttachmentType.builder(() -> FoeMove.NONE).sync(new FoeMove.Sync()).build());

    /** Game time until which it is staggered. Server only. */
    static final Supplier<AttachmentType<Long>> STAGGERED =
            REGISTRY.register("staggered", () -> AttachmentType.builder(() -> 0L).build());

    /** Whether a critical is there for the taking. Server only: what clients see of it is in {@link #MOVE}. */
    static final Supplier<AttachmentType<Opening>> OPENING =
            REGISTRY.register("opening", () -> AttachmentType.builder(() -> new Opening()).build());

    /** On a player, server only: who may attack it now. */
    static final Supplier<AttachmentType<GroupTurns>> TURNS =
            REGISTRY.register("attack_turns", () -> AttachmentType.builder(() -> new GroupTurns()).build());

    /** On a mob, server only: what it knows of the players around it. */
    static final Supplier<AttachmentType<Alertness>> ALERTNESS =
            REGISTRY.register("alertness", () -> AttachmentType.builder(holder -> new Alertness((Mob) holder)).build());

    /** On a mob, server only: ash in its eyes. */
    static final Supplier<AttachmentType<Blindness>> BLINDNESS =
            REGISTRY.register("blindness", () -> AttachmentType.builder(() -> new Blindness()).build());

    /** On a player, server only: how much of them there is to see. */
    static final Supplier<AttachmentType<Exposure>> EXPOSURE =
            REGISTRY.register("exposure", () -> AttachmentType.builder(holder -> new Exposure((ServerPlayer) holder)).build());

    private FoeAttachments() {
    }
}
