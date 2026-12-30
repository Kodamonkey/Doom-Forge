package dev.doomforge.place;

import java.util.function.Predicate;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** Dimensions where nobody breaks nor places anything, not even in creative, and nothing is born by itself. */
public final class Sealed {
    private final Predicate<Level> here;

    private Sealed(Predicate<Level> here) {
        this.here = here;
    }

    /** Once for each dimension, while the mod loads. */
    public static void seal(IEventBus bus, Predicate<Level> here) {
        Sealed sealed = new Sealed(here);
        bus.addListener(BlockEvent.BreakEvent.class, sealed::onBreak);
        bus.addListener(BlockEvent.EntityPlaceEvent.class, sealed::onPlace);
        bus.addListener(PlayerInteractEvent.RightClickBlock.class, sealed::onUseOnBlock);
        bus.addListener(PlayerInteractEvent.RightClickItem.class, sealed::onUse);
        bus.addListener(ExplosionEvent.Detonate.class, sealed::onExplosion);
        bus.addListener(FinalizeSpawnEvent.class, sealed::onSpawn);
    }

    private boolean in(Object level) {
        return level instanceof Level l && here.test(l);
    }

    private void onBreak(BlockEvent.BreakEvent event) {
        if (in(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    private void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (in(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    /** Asked on both sides, so that the client does not show what is not going to happen. */
    private void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (in(event.getLevel()) && changesThePlace(event.getItemStack().getItem())) {
            event.setUseItem(TriState.FALSE);
        }
    }

    private void onUse(PlayerInteractEvent.RightClickItem event) {
        Item item = event.getItemStack().getItem();
        if (in(event.getLevel()) && (item instanceof BucketItem || item instanceof BoatItem)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private static boolean changesThePlace(Item item) {
        return item instanceof BlockItem || item instanceof BucketItem || item instanceof HangingEntityItem
                || item instanceof ArmorStandItem || item instanceof EndCrystalItem || item instanceof FlintAndSteelItem
                || item instanceof FireChargeItem || item instanceof MinecartItem || item instanceof SpawnEggItem;
    }

    private void onExplosion(ExplosionEvent.Detonate event) {
        if (in(event.getLevel())) {
            event.getAffectedBlocks().clear();
        }
    }

    /** Whatever comes by itself has no place here. */
    private void onSpawn(FinalizeSpawnEvent event) {
        if (in(event.getLevel().getLevel()) && event.getEntity() instanceof Mob
                && event.getSpawnType() == MobSpawnType.NATURAL) {
            event.setSpawnCancelled(true);
        }
    }
}
