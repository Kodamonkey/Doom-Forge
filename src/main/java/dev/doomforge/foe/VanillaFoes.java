package dev.doomforge.foe;

import dev.doomforge.DoomForge;
import dev.doomforge.config.FoeConfig;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.FoeKind;
import dev.doomforge.foe.core.FoeRules;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;

/** Which monsters of Minecraft, or of other mods, warn before they strike, and how each one does it. */
final class VanillaFoes {
    /** {@code data/doomforge/tags/entity_type/warns_blows.json}. */
    static final TagKey<EntityType<?>> WARNS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "warns_blows"));

    private static final Map<EntityType<?>, FoeKind> KINDS = Map.ofEntries(
            Map.entry(EntityType.ZOMBIE, FoeKind.ZOMBIE),
            Map.entry(EntityType.HUSK, FoeKind.ZOMBIE),
            Map.entry(EntityType.ZOMBIE_VILLAGER, FoeKind.ZOMBIE),
            Map.entry(EntityType.DROWNED, FoeKind.ZOMBIE),
            Map.entry(EntityType.ZOMBIFIED_PIGLIN, FoeKind.ZOMBIFIED_PIGLIN),
            Map.entry(EntityType.SKELETON, FoeKind.SKELETON),
            Map.entry(EntityType.STRAY, FoeKind.SKELETON),
            Map.entry(EntityType.BOGGED, FoeKind.SKELETON),
            Map.entry(EntityType.WITHER_SKELETON, FoeKind.WITHER_SKELETON),
            Map.entry(EntityType.SPIDER, FoeKind.SPIDER_BITE),
            Map.entry(EntityType.CAVE_SPIDER, FoeKind.SPIDER_BITE),
            Map.entry(EntityType.VINDICATOR, FoeKind.VINDICATOR),
            Map.entry(EntityType.PIGLIN, FoeKind.PIGLIN),
            Map.entry(EntityType.PIGLIN_BRUTE, FoeKind.PIGLIN_BRUTE),
            Map.entry(EntityType.HOGLIN, FoeKind.HOGLIN),
            Map.entry(EntityType.ZOGLIN, FoeKind.HOGLIN),
            Map.entry(EntityType.ENDERMAN, FoeKind.ENDERMAN),
            Map.entry(EntityType.ENDERMITE, FoeKind.MITE),
            Map.entry(EntityType.SILVERFISH, FoeKind.MITE),
            Map.entry(EntityType.RAVAGER, FoeKind.RAVAGER),
            Map.entry(EntityType.BLAZE, FoeKind.BLAZE));

    private VanillaFoes() {
    }

    static FoeKind kind(Mob mob) {
        FoeKind kind = KINDS.getOrDefault(mob.getType(), FoeKind.OTHER);
        return mob instanceof Zombie && mob.isBaby() ? FoeKind.BABY : kind;
    }

    /** @param wide it is the turn of the wide one, for those that have one: see {@link FoeKind#sweeping} */
    static Attack attack(Mob mob, FoeKind kind, boolean wide, LivingEntity target) {
        float factor = FoeRules.damageFactor(kind.boosted(), mob.getAttributeValue(Attributes.ATTACK_DAMAGE),
                FoeConfig.damageFactor(), FoeConfig.damageCap());
        int windup = FoeConfig.windup(kind);
        int recovery = FoeConfig.recovery(kind);
        double reach = FoeRules.reach(mob.getBbWidth(), kind.extraReach());
        boolean high = FoeConfig.highSweeps() && FoeRules.sweepMeets(target.getY() - mob.getY());
        Attack attack = high ? kind.sweeping(windup, recovery, reach, wide) : kind.attack(windup, recovery, reach);
        return attack.harder(factor);
    }

    /** It strikes as in Minecraft for now: mounted, swimming, or with something to shoot with. */
    static boolean fightsItsOwnWay(Mob mob) {
        return mob.isPassenger() || mob.isVehicle() || shoots(mob)
                || mob instanceof Drowned && (mob.isInWater() || mob.isHolding(Items.TRIDENT));
    }

    static boolean shoots(Mob mob) {
        return mob.isHolding(stack -> stack.getItem() instanceof ProjectileWeaponItem weapon
                && mob.canFireProjectileWeapon(weapon));
    }
}
