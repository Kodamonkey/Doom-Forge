package dev.doomforge.playtest;

import com.google.gson.JsonParser;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.gear.GearAttributes;
import dev.doomforge.gear.GearBlocks;
import dev.doomforge.gear.GearItems;
import dev.doomforge.gear.GearTab;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.sorcery.client.SorceryKeys;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.CameraType;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterials;
import net.minecraft.world.item.armortrim.TrimPatterns;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** The mod's own tools, weapons and armor. */
final class GearScenes {
    private static final String JOINTS = "doomforge_playtest:joints";
    private static final List<EquipmentSlot> ARMOR =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private final Playtest t;
    private Mob target;
    private int activeTicks;
    private float essenceBefore;
    private int essenceTick;

    GearScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return Scene.tagged("poder", "c0", List.of(data(), tab(), wall(), held("gear-held-1st", false).tags("cuerpo"),
                held("gear-held-3rd", true).tags("cuerpo"), armor(),
                blocks(), mining(), essence(), respawn(),
                combo("gear-greatsword", GearItems.VESPERITE_GREATSWORD, 12, 7.7625F).tags("core"),
                combo("gear-daggers", GearItems.VESPERITE_DAGGERS, 5, 3.0375F).tags("core"),
                combo("gear-sword", GearItems.VESPERITE_SWORD, 8, 4.875F).tags("core"),
                swing("gear-greatsword-1st", GearItems.VESPERITE_GREATSWORD, false, 0, 2, 4, 5, 6, 8, 10, 14, 17, 20, 26, 30, 32, 36, 40).tags("cuerpo"),
                swing("gear-greatsword-3rd", GearItems.VESPERITE_GREATSWORD, true, 0, 2, 4, 5, 6, 8, 10, 14, 17, 20, 26, 30, 32, 36, 40).tags("cuerpo"),
                swing("gear-daggers-1st", GearItems.VESPERITE_DAGGERS, false, 0, 1, 2, 3, 4, 6, 7, 8, 10, 11, 12, 13, 14, 16, 20).tags("cuerpo"),
                swing("gear-daggers-3rd", GearItems.VESPERITE_DAGGERS, true, 0, 1, 2, 3, 4, 6, 7, 8, 10, 11, 12, 13, 14, 16, 20).tags("cuerpo"),
                leftHanded().tags("cuerpo"), daggersAndSpell().tags("cuerpo"), reach().tags("core"),
                changeWeapon().tags("core"), changeWhileClicking().tags("core")));
    }

    private static List<ItemStack> items() {
        return GearItems.REGISTRY.getEntries().stream().map(i -> new ItemStack(i.get())).toList();
    }

    private void wear(ItemLike... pieces) {
        t.server(p -> {
            for (int i = 0; i < ARMOR.size(); i++) {
                p.setItemSlot(ARMOR.get(i), i < pieces.length ? new ItemStack(pieces[i]) : ItemStack.EMPTY);
            }
            return null;
        });
    }

    private void wearAll() {
        wear(GearItems.VESPERITE_HELMET, GearItems.VESPERITE_CHESTPLATE, GearItems.VESPERITE_LEGGINGS,
                GearItems.VESPERITE_BOOTS);
    }

    private void put(BlockPos pos, Block block) {
        t.server(p -> p.serverLevel().setBlockAndUpdate(pos, block.defaultBlockState()));
    }

    private BlockPos at(int left, int up, int ahead) {
        return BlockPos.containing(t.x + left, t.y + up, t.z + ahead);
    }

    /** What no picture shows. */
    private Scene data() {
        return new Scene("gear-data").at(0, () -> {
            checkLooks();
            checkWords();
            checkTags();
            t.server(p -> {
                checkRecipes(p);
                checkWorld(p);
                return null;
            });
        });
    }

    private void checkLooks() {
        Set<String> bad = new TreeSet<>();
        for (ItemStack stack : items()) {
            BakedModel model = t.mc.getItemRenderer().getModel(stack, t.mc.level, t.player(), 0);
            if (model == t.mc.getModelManager().getMissingModel() || hasMissingTexture(model)) {
                bad.add(stack.toString());
            }
        }
        for (var block : GearBlocks.REGISTRY.getEntries()) {
            BakedModel model = t.mc.getBlockRenderer().getBlockModel(block.get().defaultBlockState());
            if (model == t.mc.getModelManager().getMissingModel() || hasMissingTexture(model)) {
                bad.add(block.getId().toString());
            }
        }
        for (int layer = 1; layer <= 2; layer++) {
            ResourceLocation id = id("textures/models/armor/vesperite_layer_" + layer + ".png");
            if (t.mc.getResourceManager().getResource(id).isEmpty()) {
                bad.add(id.toString());
            }
        }
        t.check("no missing models or textures", bad.isEmpty(), bad);
    }

    private static boolean hasMissingTexture(BakedModel model) {
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, RandomSource.create()));
        for (Direction side : Direction.values()) {
            quads.addAll(model.getQuads(null, side, RandomSource.create()));
        }
        return quads.isEmpty() || quads.stream()
                .anyMatch(q -> q.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation()));
    }

    private void checkWords() {
        List<String> untranslated = new ArrayList<>();
        items().stream().map(ItemStack::getDescriptionId).filter(k -> !I18n.exists(k)).forEach(untranslated::add);
        for (String key : List.of("itemGroup.doomforge", GearAttributes.MAX_ESSENCE.get().getDescriptionId(),
                GearAttributes.ESSENCE_REGEN.get().getDescriptionId())) {
            if (!I18n.exists(key)) {
                untranslated.add(key);
            }
        }
        t.check("everything has a name", untranslated.isEmpty(), untranslated);
        t.check("both languages have the same keys", keys("en_us").equals(keys("es_es")), keys("es_es").size());
        List<String> tooltip = new ItemStack(GearItems.VESPERITE_HELMET.get())
                .getTooltipLines(Item.TooltipContext.of(t.mc.level), t.player(), TooltipFlag.NORMAL).stream()
                .map(Component::getString).toList();
        t.check("the helmet tells what it does for a caster",
                tooltip.contains("+10 Max Essence") && tooltip.contains("Full set: +25% Essence Regeneration"), tooltip);
    }

    private Set<String> keys(String language) {
        try (Reader reader = t.mc.getResourceManager().openAsReader(id("lang/" + language + ".json"))) {
            return new TreeSet<>(JsonParser.parseReader(reader).getAsJsonObject().keySet());
        } catch (IOException e) {
            return Set.of(e.toString());
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, path);
    }

    private void checkTags() {
        t.check("kinds of weapon", CombatWeapons.kind(new ItemStack(GearItems.VESPERITE_GREATSWORD.get())) == WeaponKind.HEAVY
                && CombatWeapons.kind(new ItemStack(GearItems.VESPERITE_DAGGERS.get())) == WeaponKind.LIGHT
                && CombatWeapons.kind(new ItemStack(GearItems.VESPERITE_SWORD.get())) == WeaponKind.NORMAL
                && CombatWeapons.kind(new ItemStack(Items.IRON_SWORD)) == WeaponKind.NORMAL, "");
        long combo = items().stream().filter(CombatWeapons::isComboWeapon).count();
        t.check("three combo weapons, the sword of the rune knight and four of the guardians", combo == 8, combo);
        long trimmable = items().stream().filter(s -> s.is(ItemTags.TRIMMABLE_ARMOR)).count();
        t.check("four pieces of armor take trims", trimmable == 4, trimmable);
    }

    private void checkRecipes(ServerPlayer p) {
        ItemStack v = new ItemStack(GearItems.VESPERITE_INGOT.get());
        ItemStack s = new ItemStack(Items.STICK);
        ItemStack o = ItemStack.EMPTY;
        ItemStack raw = new ItemStack(GearItems.RAW_VESPERITE.get());
        crafts(p, GearItems.VESPERITE_SWORD, 1, 3, v, v, s);
        crafts(p, GearItems.VESPERITE_GREATSWORD, 3, 3, o, v, v, v, v, v, s, v, o);
        crafts(p, GearItems.VESPERITE_DAGGERS, 3, 2, v, o, v, s, o, s);
        crafts(p, GearItems.VESPERITE_PICKAXE, 3, 3, v, v, v, o, s, o, o, s, o);
        crafts(p, GearItems.VESPERITE_AXE, 2, 3, v, v, v, s, o, s);
        crafts(p, GearItems.VESPERITE_SHOVEL, 1, 3, v, s, s);
        crafts(p, GearItems.VESPERITE_HOE, 2, 3, v, v, o, s, o, s);
        crafts(p, GearItems.VESPERITE_HELMET, 3, 2, v, v, v, v, o, v);
        crafts(p, GearItems.VESPERITE_CHESTPLATE, 3, 3, v, o, v, v, v, v, v, v, v);
        crafts(p, GearItems.VESPERITE_LEGGINGS, 3, 3, v, v, v, v, o, v, v, o, v);
        crafts(p, GearItems.VESPERITE_BOOTS, 3, 2, v, o, v, v, o, v);
        crafts(p, GearItems.VESPERITE_BLOCK, 3, 3, v, v, v, v, v, v, v, v, v);
        crafts(p, GearItems.RAW_VESPERITE_BLOCK, 3, 3, raw, raw, raw, raw, raw, raw, raw, raw, raw);
        crafts(p, GearItems.VESPERITE_INGOT, 1, 1, new ItemStack(GearItems.VESPERITE_BLOCK.get()));
        crafts(p, GearItems.RAW_VESPERITE, 1, 1, new ItemStack(GearItems.RAW_VESPERITE_BLOCK.get()));
        List<String> cold = new ArrayList<>();
        for (ItemLike ore : List.of(GearItems.RAW_VESPERITE, GearItems.VESPERITE_ORE, GearItems.DEEPSLATE_VESPERITE_ORE)) {
            SingleRecipeInput in = new SingleRecipeInput(new ItemStack(ore));
            boolean furnace = p.serverLevel().getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, p.serverLevel())
                    .filter(r -> r.value().getResultItem(p.registryAccess()).is(GearItems.VESPERITE_INGOT)).isPresent();
            boolean blast = p.serverLevel().getRecipeManager().getRecipeFor(RecipeType.BLASTING, in, p.serverLevel())
                    .filter(r -> r.value().getResultItem(p.registryAccess()).is(GearItems.VESPERITE_INGOT)).isPresent();
            if (!furnace || !blast) {
                cold.add(ore.asItem().toString());
            }
        }
        t.check("raw vesperite and both ores smelt and blast", cold.isEmpty(), cold);
        var recipes = p.getServer().getRecipeManager().getRecipeIds()
                .filter(r -> r.getNamespace().equals(DoomForge.MOD_ID)).toList();
        var unlocked = p.getServer().getAdvancements().getAllAdvancements().stream()
                .flatMap(a -> a.value().rewards().recipes().stream()).collect(java.util.stream.Collectors.toSet());
        var locked = recipes.stream().filter(r -> !unlocked.contains(r)).toList();
        t.check("every recipe is unlocked by something", recipes.size() >= 21 && locked.isEmpty(),
                recipes.size() + " " + locked);
    }

    private void crafts(ServerPlayer p, ItemLike result, int width, int height, ItemStack... grid) {
        ItemStack made = p.serverLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(width, height, List.of(grid)), p.serverLevel())
                .map(r -> r.value().getResultItem(p.registryAccess())).orElse(ItemStack.EMPTY);
        t.check("crafts " + result.asItem(), made.is(result.asItem()), made);
    }

    private void checkWorld(ServerPlayer p) {
        var ore = ResourceKey.create(Registries.PLACED_FEATURE, id("vesperite_ore"));
        var biomes = p.registryAccess().registryOrThrow(Registries.BIOME);
        t.check("the ore generates in the overworld only", generates(biomes.getOrThrow(Biomes.PLAINS), ore)
                && generates(biomes.getOrThrow(Biomes.DEEP_DARK), ore)
                && !generates(biomes.getOrThrow(Biomes.NETHER_WASTES), ore), "");
        var enchantments = p.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        Enchantment sharpness = enchantments.getOrThrow(Enchantments.SHARPNESS);
        Enchantment sweeping = enchantments.getOrThrow(Enchantments.SWEEPING_EDGE);
        Enchantment fortune = enchantments.getOrThrow(Enchantments.FORTUNE);
        Enchantment protection = enchantments.getOrThrow(Enchantments.PROTECTION);
        t.check("vanilla enchantments fit", sharpness.canEnchant(new ItemStack(GearItems.VESPERITE_GREATSWORD.get()))
                && sweeping.canEnchant(new ItemStack(GearItems.VESPERITE_DAGGERS.get()))
                && fortune.canEnchant(new ItemStack(GearItems.VESPERITE_PICKAXE.get()))
                && protection.canEnchant(new ItemStack(GearItems.VESPERITE_BOOTS.get()))
                && !sharpness.canEnchant(new ItemStack(GearItems.VESPERITE_BOOTS.get())), "");
        ItemStack sword = new ItemStack(GearItems.VESPERITE_SWORD.get());
        t.check("repaired with its ingot", sword.getItem().isValidRepairItem(sword, new ItemStack(GearItems.VESPERITE_INGOT.get()))
                && !sword.getItem().isValidRepairItem(sword, new ItemStack(Items.IRON_INGOT)), "");
    }

    private static boolean generates(Biome biome,
            ResourceKey<PlacedFeature> feature) {
        return biome.getGenerationSettings().features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal())
                .stream().anyMatch(f -> f.is(feature));
    }

    private Scene tab() {
        return new Scene("gear-tab").at(-8, () -> t.server(p -> p.setGameMode(GameType.CREATIVE)))
                .at(0, () -> {
                    try {
                        var selected = CreativeModeInventoryScreen.class.getDeclaredField("selectedTab");
                        selected.setAccessible(true);
                        selected.set(null, GearTab.TAB.get());
                        t.mc.setScreen(new CreativeModeInventoryScreen(t.player(), t.mc.level.enabledFeatures(), false));
                        // Other parts of the mod put their own there too.
                        t.check("the tab holds everything", items().stream().allMatch(i -> GearTab.TAB.get()
                                        .getDisplayItems().stream().anyMatch(d -> d.is(i.getItem()))),
                                GearTab.TAB.get().getDisplayItems().size());
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }).shots(t, 3).at(5, () -> t.player().closeContainer());
    }

    /** Everything in item frames. */
    private Scene wall() {
        return new Scene("gear-wall").at(-10, () -> {
            t.pitch = 0;
            t.server(p -> {
                List<ItemStack> items = items();
                for (int i = 0; i < 21; i++) {
                    BlockPos pos = at(3 - i % 7, 2 - i / 7, 4);
                    p.serverLevel().setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
                    if (i < items.size()) {
                        ItemFrame frame = new ItemFrame(p.serverLevel(), pos.north(), Direction.NORTH);
                        frame.setItem(items.get(i), false);
                        p.serverLevel().addFreshEntity(frame);
                    }
                }
                return null;
            });
        }).shots(t, 5);
    }

    private static final List<ItemLike> HELD = List.of(GearItems.VESPERITE_SWORD, GearItems.VESPERITE_GREATSWORD,
            GearItems.VESPERITE_DAGGERS, GearItems.VESPERITE_PICKAXE, GearItems.VESPERITE_AXE,
            GearItems.VESPERITE_SHOVEL, GearItems.VESPERITE_HOE, GearItems.VESPERITE_INGOT);

    private Scene held(String name, boolean outside) {
        Scene s = new Scene(name).at(-10, () -> {
            for (int i = 0; i < HELD.size(); i++) {
                t.give(i, new ItemStack(HELD.get(i)));
            }
            if (outside) {
                t.orbit(215, 8, 3);
            }
        });
        for (int i = 0; i < HELD.size(); i++) {
            int slot = i;
            s.at(i * 24, () -> t.player().getInventory().selected = slot).shots(t, i * 24 + 23);
        }
        if (outside) {
            s.at(8 * 24, () -> {
                t.player().getInventory().selected = 1;
                t.orbit(100, 8, 3);
            }).shots(t, 8 * 24 + 23).at(9 * 24, () -> {
                t.player().getInventory().selected = 2;
                t.orbit(20, 8, 3);
            }).shots(t, 9 * 24 + 23);
        }
        return s;
    }

    private Scene armor() {
        return new Scene("gear-armor").at(-10, () -> {
            t.orbit(180, 5, 2.6);
            wearAll();
            t.give(0, new ItemStack(GearItems.VESPERITE_SWORD.get()));
        }).shots(t, 0).at(1, () -> t.orbit(215, 5, 2.6)).shots(t, 2).at(3, () -> t.orbit(0, 5, 2.6)).shots(t, 4)
                .at(5, () -> t.orbit(90, 5, 2.6)).shots(t, 6)
                .at(7, () -> PlayerAnimations.play(t.player().getId(), JOINTS, false))
                .at(8, () -> t.orbit(150, 10, 2.8)).shots(t, 10).at(11, () -> t.orbit(60, 10, 2.8)).shots(t, 12)
                .at(13, () -> t.orbit(300, 10, 2.8)).shots(t, 14).at(15, () -> t.orbit(200, 10, 2.8)).shots(t, 16)
                .at(17, () -> PlayerAnimations.stop(t.player().getId(), JOINTS)).at(18, this::wearTrimmed)
                .at(24, () -> t.orbit(215, 5, 2.2)).shots(t, 25).at(26, () -> t.orbit(20, 5, 2.2)).shots(t, 27);
    }

    /** The same with a trim and an enchanted sword: what Minecraft draws on top has to fit. */
    private void wearTrimmed() {
        wearAll();
        t.server(p -> {
            var trim = new ArmorTrim(p.registryAccess().holderOrThrow(TrimMaterials.GOLD),
                    p.registryAccess().holderOrThrow(TrimPatterns.SENTRY));
            ARMOR.forEach(slot -> p.getItemBySlot(slot).set(DataComponents.TRIM, trim));
            p.getMainHandItem().enchant(p.registryAccess().holderOrThrow(Enchantments.SHARPNESS), 1);
            return null;
        });
    }

    /** By day and in the dark, where the veins of the ore show. */
    private Scene blocks() {
        return new Scene("gear-blocks").at(-10, () -> {
            t.pitch = 0;
            for (int x = -3; x <= 3; x++) {
                for (int up = 0; up < 4; up++) {
                    put(at(x, up, 4), up < 2 ? Blocks.DEEPSLATE : Blocks.STONE);
                }
            }
            put(at(2, 2, 4), GearBlocks.VESPERITE_ORE.get());
            put(at(1, 3, 4), GearBlocks.VESPERITE_ORE.get());
            put(at(1, 2, 4), GearBlocks.VESPERITE_ORE.get());
            put(at(2, 1, 4), GearBlocks.DEEPSLATE_VESPERITE_ORE.get());
            put(at(1, 0, 4), GearBlocks.DEEPSLATE_VESPERITE_ORE.get());
            put(at(-1, 1, 3), GearBlocks.RAW_VESPERITE_BLOCK.get());
            put(at(-2, 1, 3), GearBlocks.VESPERITE_BLOCK.get());
            put(at(-1, 0, 3), GearBlocks.VESPERITE_BLOCK.get());
            put(at(-2, 0, 3), GearBlocks.RAW_VESPERITE_BLOCK.get());
        }).shots(t, 10).at(11, () -> t.server(p -> {
            p.serverLevel().setDayTime(18000);
            return null;
        })).shots(t, 40);
    }

    private Scene mining() {
        return new Scene("gear-mining").at(-10, () -> {
            t.pitch = 0;
            t.give(0, new ItemStack(GearItems.VESPERITE_PICKAXE.get()));
            put(at(0, 1, 2), GearBlocks.DEEPSLATE_VESPERITE_ORE.get());
        }).at(0, () -> {
            holdsMouse(true);
            t.press(t.mc.options.keyAttack);
        }).shots(t, 12).at(45, () -> {
            t.release(t.mc.options.keyAttack);
            holdsMouse(t.mc.isWindowActive());
            t.server(p -> {
                t.check("the pickaxe mines the ore", p.serverLevel().getBlockState(at(0, 1, 2)).isAir(), "");
                int raw = p.serverLevel().getEntitiesOfClass(ItemEntity.class,
                        p.getBoundingBox().inflate(6), e -> e.getItem().is(GearItems.RAW_VESPERITE)).size()
                        + p.getInventory().countItem(GearItems.RAW_VESPERITE.get());
                t.check("and it drops raw vesperite", raw == 1, raw);
                var ore = GearBlocks.VESPERITE_ORE.get().defaultBlockState();
                t.check("stone is not enough, iron is", !new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(ore)
                        && new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(ore), "");
                ItemStack pickaxe = new ItemStack(GearItems.VESPERITE_PICKAXE.get());
                t.check("vesperite mines diamond but not obsidian",
                        pickaxe.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState())
                                && !pickaxe.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "");
                return null;
            });
        });
    }

    /** Minecraft only goes on mining while it holds the mouse, and it does not take it with its window behind another one. */
    private void holdsMouse(boolean holds) {
        try {
            var held = MouseHandler.class.getDeclaredField("mouseGrabbed");
            held.setAccessible(true);
            held.setBoolean(t.mc.mouseHandler, holds);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The same on both sides, or the bar would lie. */
    private void checkMaximum(String what, float expected) {
        float server = t.server(p -> SorceryStats.tuning(p).maxEssence());
        float client = SorceryStats.tuning(t.player()).maxEssence();
        t.check(what, server == expected && client == expected, server + " and " + client);
    }

    private void setEssence(float value) {
        t.server(p -> {
            SorceryAttachments.state(p).setEssence(value);
            p.syncData(SorceryAttachments.STATE);
            return null;
        });
    }

    private void startMeasuring() {
        setEssence(50);
        essenceBefore = 50;
        essenceTick = t.server(p -> p.tickCount);
    }

    private float regenPerSecond() {
        return t.server(p -> 20 * (SorceryAttachments.state(p).essence() - essenceBefore) / (p.tickCount - essenceTick));
    }

    private Scene essence() {
        return new Scene("gear-essence").at(0, () -> checkMaximum("100 without armor", 100))
                .at(1, () -> wear(GearItems.VESPERITE_HELMET))
                .at(6, () -> checkMaximum("one piece adds 10", 110))
                .at(7, () -> wear(GearItems.VESPERITE_HELMET, GearItems.VESPERITE_CHESTPLATE, GearItems.VESPERITE_LEGGINGS))
                .at(12, () -> checkMaximum("three pieces add 30", 130)).at(13, this::startMeasuring).at(43, () -> {
                    float rate = regenPerSecond();
                    t.check("three pieces recover as usual", Math.abs(rate - 4) < 0.05, rate);
                }).at(44, this::wearAll).at(49, () -> checkMaximum("the set adds 40", 140))
                .at(50, this::startMeasuring).shots(t, 60).at(80, () -> {
                    float rate = regenPerSecond();
                    t.check("the full set recovers 25% faster", Math.abs(rate - 5) < 0.05, rate);
                    setEssence(139);
                }).at(95, () -> {
                    float server = t.essence();
                    float client = SorceryAttachments.state(t.player()).essence();
                    t.check("fills up to the new maximum", server == 140 && client == 140, server + " and " + client);
                    boolean saved = t.server(p -> p.getAttribute(GearAttributes.ESSENCE_REGEN).save().contains("modifiers"));
                    t.check("the bonus is not saved with the player", !saved, saved);
                }).at(96, this::wear).at(102, () -> {
                    checkMaximum("back to 100 without it", 100);
                    float server = t.essence();
                    float client = SorceryAttachments.state(t.player()).essence();
                    t.check("taking it off clamps the essence", server == 100 && client == 100, server + " and " + client);
                    double regen = t.server(p -> p.getAttributeValue(GearAttributes.ESSENCE_REGEN));
                    t.check("and the bonus goes", regen == 1, regen);
                });
    }

    /** Minecraft reports the armor as just put on, which is what gives the bonus back; the same as on joining. */
    private Scene respawn() {
        return new Scene("gear-respawn").at(-10, () -> {
            keepInventory(true);
            wearAll();
        }).at(0, () -> t.server(p -> {
            p.kill();
            return null;
        })).at(8, () -> t.player().respawn()).at(20, () -> {
            t.mc.setScreen(null);
            t.mc.gui.getChat().clearMessages(true); // Or the news of the death shows in the next pictures.
            keepInventory(false);
            checkMaximum("the set works after dying with it on", 140);
            double server = t.server(p -> p.getAttributeValue(GearAttributes.ESSENCE_REGEN));
            double client = t.player().getAttributeValue(GearAttributes.ESSENCE_REGEN);
            t.check("and so does its bonus", server == 1.25 && client == 1.25, server + " and " + client);
        }).at(21, this::wear).at(26, () -> {
            checkMaximum("and both go with the armor", 100);
            double regen = t.server(p -> p.getAttributeValue(GearAttributes.ESSENCE_REGEN));
            t.check("no bonus left behind", regen == 1, regen);
        });
    }

    private void keepInventory(boolean on) {
        t.server(p -> {
            p.serverLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(on, p.getServer());
            return null;
        });
    }

    private ComboState combo() {
        return CombatAttachments.data(t.player()).combo;
    }

    private void click() {
        t.tap(t.mc.options.keyAttack);
    }

    /** One hit: how long it lasts and what it takes from a mob without armor. */
    private Scene combo(String name, ItemLike weapon, int ticks, float damage) {
        return new Scene(name).at(-10, () -> {
            t.give(0, new ItemStack(weapon));
            target = t.spawn(EntityType.HUSK, 2, 0, false);
            t.server(p -> {
                target.getAttribute(Attributes.ARMOR).setBaseValue(0);
                target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
                target.setHealth(40);
                return null;
            });
            activeTicks = 0;
        }).at(0, this::click).during(1, 24, () -> activeTicks += combo().active() ? 1 : 0).at(25, () -> {
            t.check("ticks of the first hit", activeTicks == ticks, activeTicks);
            float lost = 40 - t.health(target);
            t.check("damage of the first hit", Math.abs(lost - damage) < 0.01, lost);
        });
    }

    private Scene swing(String name, ItemLike weapon, boolean outside, int... ticks) {
        int last = ticks[ticks.length - 1];
        return new Scene(name).at(-10, () -> {
            t.give(0, new ItemStack(weapon));
            if (outside) {
                t.orbit(140, 8, 3.4);
            }
        }).during(0, last * 5 / 8, this::click).shots(t, ticks);
    }

    private Scene leftHanded() {
        return new Scene("gear-left").at(-10, () -> {
            t.mainHand(HumanoidArm.LEFT);
            t.give(0, new ItemStack(GearItems.VESPERITE_DAGGERS.get()));
            t.give(1, new ItemStack(GearItems.VESPERITE_GREATSWORD.get()));
        }).at(0, this::click).shots(t, 0, 1, 2, 4).at(12, () -> t.orbit(180, 8, 3.4)).at(16, this::click)
                .shots(t, 14, 17, 18, 20).at(30, () -> t.player().getInventory().selected = 1).at(44, this::click)
                .shots(t, 42, 48, 50, 53).at(60, () -> t.view(CameraType.FIRST_PERSON)).at(64, this::click)
                .shots(t, 62, 68, 70, 73);
    }

    /** The other hand puts its dagger away to cast, and takes it back. */
    private Scene daggersAndSpell() {
        return new Scene("gear-daggers-spell").at(-10, () -> t.give(0, new ItemStack(GearItems.VESPERITE_DAGGERS.get())))
                .at(0, () -> t.press(SorceryKeys.BOLT)).shots(t, -1, 6, 14).at(15, () -> t.release(SorceryKeys.BOLT))
                .shots(t, 17, 20, 30).at(31, () -> t.orbit(180, 8, 3.4)).at(50, () -> t.press(SorceryKeys.BOLT))
                .shots(t, 49, 60).at(65, () -> t.release(SorceryKeys.BOLT)).shots(t, 67, 85);
    }

    private Scene reach() {
        Scene s = new Scene("gear-reach");
        List<ItemLike> weapons = List.of(GearItems.VESPERITE_GREATSWORD, GearItems.VESPERITE_SWORD, GearItems.VESPERITE_DAGGERS);
        double[] ahead = {3.8, 3.8, 3.0, 3.0};
        ItemLike[] with = {weapons.get(0), weapons.get(1), weapons.get(1), weapons.get(2)};
        boolean[] lands = {true, false, true, false};
        for (int i = 0; i < ahead.length; i++) {
            int n = i;
            int start = i * 34;
            s.at(start, () -> {
                t.give(0, new ItemStack(with[n]));
                if (target != null) {
                    t.server(p -> {
                        target.discard();
                        return null;
                    });
                }
                target = t.spawn(EntityType.HUSK, ahead[n], 0, false);
            }).at(start + 12, this::click).at(start + 32, () -> {
                float hp = t.health(target);
                t.check(with[n].asItem() + (lands[n] ? " reaches " : " does not reach ") + ahead[n] + " blocks",
                        (hp < 20) == lands[n], hp);
            });
        }
        return s;
    }

    private Scene changeWeapon() {
        return new Scene("gear-change").at(-10, () -> {
            t.give(0, new ItemStack(GearItems.VESPERITE_GREATSWORD.get()));
            t.give(1, new ItemStack(GearItems.VESPERITE_DAGGERS.get()));
            target = t.spawn(EntityType.HUSK, 2.0, 0, false);
        }).at(0, this::click).at(2, () -> t.tap(t.mc.options.keyHotbarSlots[1])).at(4, () -> {
            t.check("changing weapon cuts the hit", !combo().active(), combo().active());
            click();
        }).at(10, () -> t.check("the next one waits for its recovery", !combo().active() && combo().buffered(),
                combo().active())).at(11, () -> t.check("the cut hit did no damage", t.health(target) == 20,
                t.health(target))).at(14, () -> t.check("then the daggers strike", combo().active(), ""))
                .shots(t, 14, 15, 16).at(24, () -> {
                    float lost = 20 - t.health(target);
                    t.check("with their own damage", lost > 2 && lost < 3.1, lost);
                });
    }

    /** The click and the hotbar key in the same tick: the server has to know the new weapon before the hit. */
    private Scene changeWhileClicking() {
        return new Scene("gear-change-click").at(-10, () -> {
            t.give(0, new ItemStack(GearItems.VESPERITE_GREATSWORD.get()));
            t.give(1, new ItemStack(GearItems.VESPERITE_DAGGERS.get()));
            target = t.spawn(EntityType.HUSK, 2.0, 0, false);
        }).at(0, () -> {
            click();
            t.tap(t.mc.options.keyHotbarSlots[1]);
        }).at(20, () -> {
            float lost = 20 - t.health(target);
            t.check("the new weapon strikes", lost > 2 && lost < 3.1, lost);
        });
    }
}
