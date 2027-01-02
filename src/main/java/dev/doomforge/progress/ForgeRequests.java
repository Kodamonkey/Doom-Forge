package dev.doomforge.progress;

import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.config.ProgressConfig;
import dev.doomforge.gear.GearItems;
import dev.doomforge.lesson.Lessons;
import dev.doomforge.lesson.core.LessonPlan;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.Hints;
import dev.doomforge.path.core.Deed;
import dev.doomforge.path.core.Hint;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.Purchase;
import dev.doomforge.progress.core.Tempering;
import dev.doomforge.progress.net.ForgeRequestPayload;
import dev.doomforge.progress.net.NextStepPayload;
import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.saga.Gifts;
import dev.doomforge.sorcery.QuickChoice;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the forge's screen asks for. The server decides everything again with its own data. */
public final class ForgeRequests {
    /** Blocks on top of the player's own reach, for one who drifted a little with the screen open. */
    private static final double SLACK = 4.0;

    private ForgeRequests() {
    }

    public static void onRequest(ServerPlayer player, ForgeRequestPayload payload) {
        if (payload.action() == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        switch (payload.action()) {
            case LEARN_ALL -> setAll(player, List.of(Ability.values()));
            case FORGET_ALL -> setAll(player, List.of());
            case WHAT_NEXT -> PacketDistributor.sendToPlayer(player, new NextStepPayload(Progress.guide().step(player),
                    player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)));
            default -> {
                if (atForge(player, payload.forge())) {
                    atForge(player, payload);
                } else {
                    refuse(player, "refused.doomforge.not_at_forge");
                }
            }
        }
    }

    private static void atForge(ServerPlayer player, ForgeRequestPayload payload) {
        switch (payload.action()) {
            case LEARN -> {
                if (payload.arg() >= 0 && payload.arg() < Ability.values().length) {
                    learn(player, Ability.values()[payload.arg()]);
                }
            }
            case MELT -> melt(player);
            case TEMPER -> temper(player, payload.arg());
            case TRAVEL -> payload.target().ifPresent(target -> travel(player, payload.forge(), target));
            case DESCEND -> descend(player);
            case QUICK_SPELL -> {
                if (QuickChoice.choose(player, payload.arg())) {
                    sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.2F);
                }
            }
            case TRY -> {
                if (payload.arg() >= 0 && payload.arg() < Ability.values().length) {
                    Lessons.tryOut(player, Ability.values()[payload.arg()]);
                }
            }
            case LESSON, KNOW_LESSON -> {
                if (payload.arg() >= 0 && payload.arg() < LessonPlan.values().length) {
                    LessonPlan plan = LessonPlan.values()[payload.arg()];
                    if (payload.action() == ForgeRequestPayload.Action.LESSON) {
                        Lessons.start(player, plan);
                    } else {
                        Lessons.know(player, plan);
                    }
                }
            }
            case LEARN_ALL, FORGET_ALL, WHAT_NEXT -> throw new IllegalStateException("Not tied to a forge: " + payload.action());
        }
    }

    private static boolean atForge(ServerPlayer player, BlockPos pos) {
        return player.level().isLoaded(pos) && player.canInteractWithBlock(pos, SLACK)
                && ForgeBlock.isLit(player.level().getBlockState(pos));
    }

    private static void setAll(ServerPlayer player, List<Ability> abilities) {
        if (player.isCreative()) {
            ProgressAttachments.of(player).state().setKnown(abilities);
            ProgressAttachments.sync(player);
            Gifts.setAll(player, !abilities.isEmpty());
        }
    }

    private static void learn(ServerPlayer player, Ability ability) {
        if (!ProgressConfig.enabled()) {
            return;
        }
        Purchase result = ProgressAttachments.of(player).state().learn(ability);
        if (result == Purchase.OK && ability == Ability.DEEP_FLASK) {
            EmberFlaskItem.refill(player); // The fire is right there.
        }
        // Also when refused: whatever this client believed was wrong.
        ProgressAttachments.sync(player);
        switch (result) {
            case OK -> {
                sound(player, SoundEvents.ANVIL_USE, 0.6F, 1.1F);
                Deeds.look(player);
                if (Form.of(ability).isPresent()) {
                    Hints.give(player, Hint.FORMS);
                }
            }
            case OWNED -> {
            }
            case LOCKED -> refuse(player, "refused.doomforge.locked");
            case POOR -> refuse(player, "refused.doomforge.poor");
        }
    }

    private static void melt(ServerPlayer player) {
        ProgressAttachments.of(player).state().melt();
        ProgressAttachments.sync(player);
        sound(player, SoundEvents.LAVA_EXTINGUISH, 0.6F, 0.8F);
    }

    private static void temper(ServerPlayer player, int slot) {
        Inventory inventory = player.getInventory();
        if (slot < 0 || slot >= inventory.getContainerSize()) {
            return;
        }
        ItemStack weapon = inventory.getItem(slot);
        int level = Tempers.level(weapon);
        if (!Tempers.canTemper(weapon) || level >= Tempering.MAX_LEVEL) {
            refuse(player, "refused.doomforge.not_temperable");
            return;
        }
        int cost = Tempering.cost(level);
        if (!player.hasInfiniteMaterials() && !pay(inventory, GearItems.VESPERITE_INGOT.get(), cost)) {
            refuse(player, "refused.doomforge.ingots");
            return;
        }
        inventory.setItem(slot, Tempers.at(weapon, level + 1));
        inventory.setChanged();
        if (level + 1 >= Tempering.MAX_LEVEL) {
            Deeds.done(player, Deed.FULL_TEMPER);
        }
        sound(player, SoundEvents.SMITHING_TABLE_USE, 1.0F, 0.8F + level * 0.08F);
        sound(player, SoundEvents.ANVIL_USE, 0.5F, 0.8F + level * 0.08F);
    }

    /** All or nothing. */
    private static boolean pay(Inventory inventory, Item item, int count) {
        if (inventory.countItem(item) < count) {
            return false;
        }
        for (int slot = 0; slot < inventory.getContainerSize() && count > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int taken = Math.min(count, stack.getCount());
                stack.shrink(taken);
                count -= taken;
            }
        }
        return true;
    }

    private static void travel(ServerPlayer player, BlockPos from, GlobalPos target) {
        PlayerProgress progress = ProgressAttachments.of(player);
        ServerLevel level = player.server.getLevel(target.dimension());
        if (!progress.knowsForge(target) || level == null
                || target.dimension() == player.level().dimension() && target.pos().equals(from)) {
            return;
        }
        if (Forges.chased(player)) {
            refuse(player, "refused.doomforge.chased");
            return;
        }
        BlockState there = level.getBlockState(target.pos()); // Loads the chunk: it is about to be stood on.
        if (!ForgeBlock.isLit(there)) {
            if (!(there.getBlock() instanceof ForgeBlock)) {
                progress.forgetForge(target);
                ProgressAttachments.sync(player);
            }
            refuse(player, "refused.doomforge.forge_gone");
            return;
        }
        Optional<Vec3> spot = Forges.standBeside(level, target.pos());
        if (spot.isEmpty()) {
            refuse(player, "refused.doomforge.forge_buried");
            return;
        }
        burst(player);
        Vec3 at = spot.get();
        float yaw = ServerPlayer.RespawnPosAngle.of(at, target.pos()).yaw();
        player.stopRiding();
        player.resetFallDistance();
        player.teleportTo(level, at.x, at.y, at.z, yaw, 0);
        Forges.rest(player, target.pos());
        burst(player);
        NoticePayload.send(player, NoticePayload.Kind.FORGE, Forges.name(target.pos()),
                Component.translatable("notice.doomforge.travelled"));
    }

    private static void burst(ServerPlayer player) {
        ParticleOptions ember = ProgressRegistry.EMBER.get();
        player.serverLevel().sendParticles(ember, player.getX(), player.getY(0.5), player.getZ(), 40, 0.3, 0.6, 0.3, 0.08);
        sound(player, SoundEvents.FIRECHARGE_USE, 0.8F, 0.7F);
    }

    private static void descend(ServerPlayer player) {
        if (!ProgressAttachments.of(player).state().doorOpen()) {
            refuse(player, "refused.doomforge.seals");
            return;
        }
        Optional<Component> refusal = Progress.gate().refusal(player);
        if (refusal.isPresent()) {
            NoticePayload.send(player, NoticePayload.Kind.REFUSED, refusal.get(), Component.empty());
        } else {
            Progress.gate().descend(player);
        }
    }

    private static void refuse(ServerPlayer player, String key) {
        NoticePayload.send(player, NoticePayload.Kind.REFUSED, Component.translatable(key), Component.empty());
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
