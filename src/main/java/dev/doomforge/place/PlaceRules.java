package dev.doomforge.place;

import dev.doomforge.grave.GraveRule;
import dev.doomforge.grave.GraveRules;
import dev.doomforge.grave.GraveSpot;
import dev.doomforge.place.core.WayBack;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What can and cannot be done in the held days, besides what {@link Sealed} forbids. In the Small Anvil nothing is lost. */
final class PlaceRules implements GraveRule {
    /** Half a heart. */
    private static final float SPARED = 1;

    private PlaceRules() {
    }

    static void register(IEventBus bus) {
        GraveRules.register(new PlaceRules());
        Sealed.seal(bus, Places::is);
        bus.addListener(PlaceRules::onPearl);
        bus.addListener(PlaceRules::onChorus);
        bus.addListener(PlaceRules::onToss);
        bus.addListener(PlaceRules::onIncoming);
        bus.addListener(EventPriority.LOWEST, PlaceRules::onDamage);
    }

    /**
     * Since 1.21 a pearl brings whoever threw it from any dimension: one thrown before going in would take them out by a way
     * that is not one, and one thrown inside would bring them back.
     */
    private static void onPearl(EntityTeleportEvent.EnderPearl event) {
        Level pearl = event.getPearlEntity().level();
        if (pearl != event.getEntity().level() && (Places.is(pearl) || Places.is(event.getEntity().level()))) {
            event.setCanceled(true);
        } else {
            keepInside(event);
        }
    }

    private static void onChorus(EntityTeleportEvent.ChorusFruit event) {
        keepInside(event);
    }

    private static void keepInside(EntityTeleportEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Places.is(player.level())
                && !Places.room(player).filter(in -> in.holds(event.getTargetX(), event.getTargetY(), event.getTargetZ())).isPresent()) {
            ((ICancellableEvent) event).setCanceled(true);
        }
    }

    /** What they throw away comes back to them, to the same hand. */
    private static void onToss(ItemTossEvent event) {
        // Not when they die: the tombstone is already gathering it all.
        if (event.getPlayer() instanceof ServerPlayer player && player.isAlive() && Places.room(player).isPresent()) {
            Inventory pack = player.getInventory();
            ItemStack stack = event.getEntity().getItem();
            pack.add(pack.getSelected().isEmpty() ? pack.selected : -1, stack);
            if (stack.isEmpty()) {
                event.setCanceled(true);
            }
        }
    }

    /** The edge of the world is measured from its middle, and a small one would not reach as far as the places. */
    private static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypes.OUTSIDE_BORDER) && Places.is(event.getEntity().level())) {
            event.setCanceled(true);
        }
    }

    /** It hurts as anywhere, down to half a heart. */
    private static void onDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && Places.room(player).isPresent()
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float most = Math.max(0, player.getHealth() + player.getAbsorptionAmount() - SPARED);
            event.setNewDamage(Math.min(event.getNewDamage(), most));
        }
    }

    /** Whoever dies all the same, by a command, finds their things where they came in from. */
    @Nullable
    @Override
    public GraveSpot place(ServerPlayer dead, DamageSource cause, GraveSpot proposed) {
        if (!Places.is(dead.level())) {
            return null;
        }
        WayBack back = Places.wayBack(dead).orElse(null);
        ServerLevel level = back == null ? null : Places.level(dead.server, back).orElse(null);
        if (level == null || Places.is(level)) {
            return new GraveSpot(Level.OVERWORLD, dead.server.overworld().getSharedSpawnPos().getBottomCenter(), false);
        }
        Vec3 at = new Vec3(back.x(), back.y(), back.z());
        return new GraveSpot(level.dimension(), at, level.getBlockState(BlockPos.containing(at.add(0, -0.1, 0))).isAir());
    }
}
