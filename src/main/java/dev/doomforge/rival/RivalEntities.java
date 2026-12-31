package dev.doomforge.rival;

import dev.doomforge.DoomForge;
import dev.doomforge.gear.GearItems;
import dev.doomforge.rival.core.ArcanistTuning;
import dev.doomforge.rival.core.KnightTuning;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The rivals, their eggs and the sword of the knight. */
public final class RivalEntities {
    public static final DeferredRegister<EntityType<?>> REGISTRY =
            DeferredRegister.create(Registries.ENTITY_TYPE, DoomForge.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<RuneKnight>> RUNE_KNIGHT = REGISTRY.register(
            "rune_knight", () -> EntityType.Builder.<RuneKnight>of(RuneKnight::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(8).build("rune_knight"));
    public static final DeferredHolder<EntityType<?>, EntityType<RenegadeArcanist>> RENEGADE_ARCANIST =
            REGISTRY.register("renegade_arcanist",
                    () -> EntityType.Builder.<RenegadeArcanist>of(RenegadeArcanist::new, MobCategory.MONSTER)
                            .sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(8).build("renegade_arcanist"));

    /** The size is that of a rival; {@link Oren#SCALE} and {@link Ysra#SCALE} make them bigger. */
    public static final DeferredHolder<EntityType<?>, EntityType<Oren>> OREN = REGISTRY.register(
            "oren", () -> EntityType.Builder.<Oren>of(Oren::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(8).build("oren"));
    public static final DeferredHolder<EntityType<?>, EntityType<Ysra>> YSRA = REGISTRY.register(
            "ysra", () -> EntityType.Builder.<Ysra>of(Ysra::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(8).build("ysra"));

    /** No egg nor {@code /summon} makes one, and he is not saved: there is one, and {@link ClavoBridge} has him. */
    public static final DeferredHolder<EntityType<?>, EntityType<Clavo>> CLAVO = REGISTRY.register(
            "clavo", () -> EntityType.Builder.<Clavo>of(Clavo::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(8).noSave().noSummon().build("clavo"));

    /** Iron with runes: worth the same in the hand, and nobody makes one. */
    public static final DeferredItem<SwordItem> RUNE_SWORD = GearItems.REGISTRY.registerItem("rune_sword",
            p -> new SwordItem(Tiers.IRON, p.rarity(Rarity.UNCOMMON)
                    .attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4F))));
    public static final DeferredItem<DeferredSpawnEggItem> RUNE_KNIGHT_EGG = GearItems.REGISTRY.register(
            "rune_knight_spawn_egg", () -> new DeferredSpawnEggItem(RUNE_KNIGHT, 0x23262D, 0x3DDC84, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> RENEGADE_ARCANIST_EGG = GearItems.REGISTRY.register(
            "renegade_arcanist_spawn_egg",
            () -> new DeferredSpawnEggItem(RENEGADE_ARCANIST, 0x2B2136, 0x3DDC84, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> OREN_EGG = GearItems.REGISTRY.register(
            "oren_spawn_egg", () -> new DeferredSpawnEggItem(OREN, 0x2D2C36, 0xE0561B, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> YSRA_EGG = GearItems.REGISTRY.register(
            "ysra_spawn_egg", () -> new DeferredSpawnEggItem(YSRA, 0xA99BC4, 0x3DDC84, new Item.Properties()));

    private RivalEntities() {
    }

    /** Loads the class, so that the items above are there before their registry closes. */
    static void touch() {
    }

    static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(RUNE_KNIGHT.get(), Rival.attributes(KnightTuning.defaults().body()).build());
        event.put(RENEGADE_ARCANIST.get(), Rival.attributes(ArcanistTuning.defaults().body()).build());
        event.put(OREN.get(), Oren.attributes().build());
        event.put(YSRA.get(), Ysra.attributes().build());
        event.put(CLAVO.get(), Clavo.attributes().build());
    }

    /** By themselves they only come with {@link RivalSpawner}; this is for whatever else makes monsters appear. */
    static void onPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(RUNE_KNIGHT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(RENEGADE_ARCANIST.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
