package dev.doomforge.lesson;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.StreakState;
import dev.doomforge.place.Places;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.saga.Gifts;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.stamina.Stamina;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Unbreakable;
import net.neoforged.neoforge.attachment.AttachmentType;

/**
 * All that a player had when they went into a lesson, exactly as it was. Inside they spend and break what they want, and are
 * lent what they lack; on leaving, whichever way it is, this is put back and nothing else goes out with them.
 *
 * <p>It is saved together with the player, so that it is still there if the game dies in the middle of a lesson. While there
 * is one, they are in a lesson.
 */
public final class Belongings {
    static final Supplier<AttachmentType<CompoundTag>> KEPT = LessonModule.ATTACHMENTS.register("lesson_kept",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).build());

    private Belongings() {
    }

    /** Loads the class, and with it what it registers. */
    static void register() {
    }

    /** On the server: they are in a lesson or trying something, and nothing that they do there counts outside. */
    public static boolean kept(Player player) {
        return player.hasData(KEPT);
    }

    /** From here on everything that they have is on loan. */
    static void keep(ServerPlayer player) {
        // What is on the cursor or being crafted goes back to the pack first.
        player.closeContainer();
        CompoundTag kept = new CompoundTag();
        Inventory pack = player.getInventory();
        kept.put("pack", pack.save(new ListTag()));
        kept.putInt("selected", pack.selected);
        kept.putFloat("health", player.getHealth());
        kept.putFloat("absorption", player.getAbsorptionAmount());
        CompoundTag food = new CompoundTag();
        player.getFoodData().addAdditionalSaveData(food);
        kept.put("food", food);
        kept.putInt("air", player.getAirSupply());
        kept.putInt("fire", player.getRemainingFireTicks());
        kept.putInt("frozen", player.getTicksFrozen());
        kept.putInt("levels", player.experienceLevel);
        kept.putFloat("progress", player.experienceProgress);
        kept.putInt("experience", player.totalExperience);
        ListTag effects = new ListTag();
        player.getActiveEffects().forEach(effect -> effects.add(effect.save()));
        kept.put("effects", effects);

        kept.putFloat("stamina", Stamina.state(player).amount());
        SorceryState sorcery = SorceryAttachments.state(player);
        SorceryAttachments.CODEC.encodeStart(NbtOps.INSTANCE, sorcery).ifSuccess(tag -> kept.put("sorcery", tag));
        kept.putInt("edge", sorcery.edgeTicks());
        kept.putInt("flask", ProgressAttachments.of(player).state().storedCharges());
        kept.putInt("streak", CombatAttachments.data(player).streak.hits());
        player.setData(KEPT, kept);
    }

    /** They never went in. */
    static void forget(ServerPlayer player) {
        player.removeData(KEPT);
    }

    /** Puts everything back. Nothing if nothing is kept, so that every way out may ask for it. */
    static void giveBack(ServerPlayer player) {
        if (!kept(player)) {
            return;
        }
        CompoundTag kept = player.getData(KEPT);
        player.removeData(KEPT);
        Abilities.giveBack(player);
        Gifts.giveBack(player);

        // None of it is anything but a copy of what is about to come back.
        Places.theirThings(player).forEach(Entity::discard);
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        player.inventoryMenu.getCraftSlots().clearContent();
        player.closeContainer();
        Inventory pack = player.getInventory();
        pack.load(kept.getList("pack", Tag.TAG_COMPOUND));
        pack.selected = Inventory.isHotbarSlot(kept.getInt("selected")) ? kept.getInt("selected") : 0;
        player.setExperienceLevels(kept.getInt("levels"));
        player.experienceProgress = kept.getFloat("progress");
        player.totalExperience = kept.getInt("experience");
        ProgressAttachments.of(player).state().fillFlask(kept.getInt("flask"));
        ProgressAttachments.sync(player);
        if (player.isDeadOrDying()) {
            return; // The rest dies with them.
        }

        player.removeAllEffects();
        effects(kept).forEach(player::addEffect);
        player.setHealth(kept.getFloat("health"));
        player.setAbsorptionAmount(kept.getFloat("absorption"));
        player.getFoodData().readAdditionalSaveData(kept.getCompound("food"));
        player.setAirSupply(kept.getInt("air"));
        player.setRemainingFireTicks(kept.getInt("fire"));
        player.setTicksFrozen(kept.getInt("frozen"));
        bars(player, kept);
        if (player.connection != null) {
            player.connection.send(new ClientboundSetCarriedItemPacket(pack.selected));
            player.inventoryMenu.broadcastFullState();
        }
    }

    private static List<MobEffectInstance> effects(CompoundTag kept) {
        List<MobEffectInstance> effects = new ArrayList<>();
        for (Tag each : kept.getList("effects", Tag.TAG_COMPOUND)) {
            MobEffectInstance effect = MobEffectInstance.load((CompoundTag) each);
            if (effect != null) {
                effects.add(effect);
            }
        }
        return effects;
    }

    private static void bars(ServerPlayer player, CompoundTag kept) {
        Stamina.state(player).drain(Stamina.tuning(player));
        Stamina.restore(player, kept.getFloat("stamina"));
        SorceryAttachments.CODEC.parse(NbtOps.INSTANCE, kept.getCompound("sorcery")).ifSuccess(was -> player.setData(
                SorceryAttachments.STATE, new SorceryState(was.essence(), was.regenDelay(), was.cooldownsCopy(), was.aegisTicks(),
                        was.aegisFacing(), false, kept.getInt("edge"))));
        player.setData(SorceryAttachments.EDGE, kept.getInt("edge") > 0);
        StreakState streak = CombatAttachments.data(player).streak;
        streak.lose();
        streak.giveBack(kept.getInt("streak"), player.level().getGameTime());
        player.setData(CombatAttachments.STREAK, streak.hits());
    }

    /** What they carry is as good as new, and stays so. Once, on the way in: a weapon that changes in the hand loses its strike. */
    static void mend(ServerPlayer player) {
        Inventory pack = player.getInventory();
        for (int slot = 0; slot < pack.getContainerSize(); slot++) {
            ItemStack stack = pack.getItem(slot);
            if (stack.isDamageableItem()) {
                stack.setDamageValue(0);
                stack.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
            }
        }
    }

    /** Everything full, as at the start of each attempt. */
    static void refresh(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5);
        player.getFoodData().setExhaustion(0);
        player.setAirSupply(player.getMaxAirSupply());
        player.clearFire();
        player.setTicksFrozen(0);
        Stamina.restore(player, Stamina.tuning(player).max());
        SorceryAttachments.state(player).setEssence(SorceryStats.tuning(player).maxEssence());
        player.syncData(SorceryAttachments.STATE);
    }
}
