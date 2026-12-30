package dev.doomforge.playtest;

import dev.doomforge.deep.DeepHall;
import dev.doomforge.deep.Hall;
import dev.doomforge.deep.Vhal;
import dev.doomforge.foe.Strikes;
import dev.doomforge.gear.GearItems;
import dev.doomforge.grave.Graves;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkHeartBlock;
import dev.doomforge.murk.MurkHeartEntity;
import dev.doomforge.path.PlaceSearch;
import dev.doomforge.path.PlayerPath;
import dev.doomforge.path.core.KnownPlaces;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.path.core.Road;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.GuideTargets;
import dev.doomforge.progress.Keepsakes;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.progress.net.ForgeRequestPayload;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.ruin.EmberTrapEntity;
import dev.doomforge.ruin.foundry.FoundryPiece;
import dev.doomforge.ruin.foundry.core.RoomKind;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.SnbtPrinterTagVisitor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Makes the worlds of samples/worlds: plays one road from its beginning to the ending and keeps the world at three points
 * of it. It is kept here, outside of every source set, because it is only needed once per release. To use it:
 *
 * <ol>
 * <li>On the code of the version to keep, copy this file next to Playtest.java and add
 *     {@code all.addAll(new SampleScenes(this).all());} to the list of scenes in {@code Playtest.start}.</li>
 * <li>{@code ./gradlew runPlaytest -Pterrain=7 -Pscenes=samples}. Every check has to pass: it also reads each world back.</li>
 * <li>For each folder it leaves in build/playtest/samples:
 *     {@code python tools/pack_world.py build/playtest/samples/<point> samples/worlds/<new name>}. Never over an old one.</li>
 * <li>Open each with {@code -Pworld=samples/worlds/<new name>}, and undo the first step.</li>
 * </ol>
 *
 * It does not fight: each guardian comes out of its trap and is struck down with one health left. From that blow on it is a
 * victory like any other. The player's things are given to them.
 */
final class SampleScenes {
    private final Playtest t;
    private Scene s;
    private int now;

    private BlockPos forge;
    private BlockPos home;
    private BlockPos place;
    private BlockPos trap;
    private BlockPos heart;
    private Vec3 far;
    private Vec3 left;
    private Rival knight;
    private CompoundTag record;

    SampleScenes(Playtest t) {
        this.t = t;
    }

    private void server(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    private void then(int later, Runnable step) {
        now += later;
        s.at(now, step);
    }

    private void wait(String what, int most, BooleanSupplier happened) {
        now += 2;
        s.until(now, what, most, happened);
        s.at(now, () -> { });
    }

    private void land() {
        wait("the land is there", 3000, t::loaded);
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("doomforge", name);
    }

    List<Scene> all() {
        return Scene.tagged("mundo", "c0", List.of(road()));
    }

    private Scene road() {
        s = new Scene("samples").inTerrain();
        now = -11;
        begins();
        dies();
        settles();
        heals();
        visit(PlaceKind.BASTION);
        then(2, () -> t.shot("bastion"));
        keep("no-guardians");
        beats(PlaceKind.BASTION, "oath");
        keep("only-oren");
        beats(PlaceKind.TOWER, "veiled_needle");
        beats(PlaceKind.FOUNDRY, "anvilbreaker");
        ending();
        keep("vhal-dead");
        return s;
    }

    // The beginning.

    private void begins() {
        then(0, () -> {
            t.renderDistance(6);
            server(p -> {
                p.setData(ProgressAttachments.PROGRESS, new PlayerProgress());
                p.setData(PlayerPath.DATA, new PlayerPath(KnownPlaces.NONE, Set.of()));
                p.getInventory().clearContent();
                Keepsakes.onLogin(new PlayerEvent.PlayerLoggedInEvent(p));
                place = find(p, PlaceKind.FORGE);
            });
            goTo(place);
        });
        land();
        then(1, () -> {
            forge = t.server(p -> BlockPos.withinManhattanStream(place, 30, 12, 30)
                    .filter(b -> p.serverLevel().getBlockState(b).getBlock() instanceof ForgeBlock).map(BlockPos::immutable).findFirst().orElse(null));
            t.check("there is a forge", forge != null, forge);
            beside(forge, true);
        });
        then(9, () -> t.tap(t.mc.options.keyUse));
        then(6, () -> t.check("lit by hand", t.server(p -> ForgeBlock.isLit(p.serverLevel().getBlockState(forge))), forge));
        then(50, () -> t.mc.setScreen(null));
        then(10, () -> t.shot("forge"));
    }

    private static BlockPos find(ServerPlayer p, PlaceKind kind) {
        PlaceSearch search = new PlaceSearch(p.server.overworld(), p.blockPosition(), GuideTargets.RANGE,
                List.of(new Road.Leg(kind, 1)), (k, at) -> false, List.of());
        Optional<PlaceSearch.Found> found;
        do {
            found = search.next();
        } while (found.isPresent() && !search.isThere(found.get()).join());
        return found.orElseThrow().at();
    }

    private void goTo(BlockPos at) {
        t.view(net.minecraft.client.CameraType.FIRST_PERSON);
        t.mc.setScreen(null);
        t.travel(at.getX() + 0.5, at.getY() + 4, at.getZ() + 0.5, GameType.CREATIVE);
    }

    private void beside(BlockPos fire, boolean facing) {
        Direction to = Direction.from2DDataValue(t.server(p -> RuinScenes.stand(p.serverLevel(), fire)));
        BlockPos from = fire.relative(to, 2);
        left = Vec3.atBottomCenterOf(from);
        t.holdLook = false;
        server(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(p.serverLevel(), from.getX() + 0.5, from.getY(), from.getZ() + 0.5,
                    (facing ? to.getOpposite() : to).toYRot(), facing ? 30 : -35);
        });
    }

    // A death, and who waits because of it.

    private static ItemStack named(ServerPlayer p, ItemStack stack, String name, int sharpness) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        stack.enchant(p.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SHARPNESS), sharpness);
        return stack;
    }

    private void dies() {
        then(1, () -> server(p -> {
            p.getInventory().add(named(p, new ItemStack(Items.GOLDEN_SWORD), "Perdida", 1));
            p.getInventory().add(new ItemStack(Items.COBBLESTONE, 20));
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            p.giveExperiencePoints(120);
            far = null;
            for (int angle = 0; angle < 360 && far == null; angle += 15) {
                int x = forge.getX() + (int) Math.round(36 * Math.cos(Math.toRadians(angle)));
                int z = forge.getZ() + (int) Math.round(36 * Math.sin(Math.toRadians(angle)));
                BlockPos top = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
                boolean flat = BlockPos.betweenClosedStream(top.offset(-2, 0, -2), top.offset(2, 1, 2)).allMatch(b ->
                        p.serverLevel().getBlockState(b).getCollisionShape(p.serverLevel(), b).isEmpty() && p.serverLevel().getFluidState(b).isEmpty())
                        && BlockPos.betweenClosedStream(top.offset(-2, -1, -2), top.offset(2, -1, 2)).allMatch(b ->
                        p.serverLevel().getBlockState(b).isSolidRender(p.serverLevel(), b));
                if (flat && Math.abs(top.getY() - forge.getY()) < 16) {
                    far = Vec3.atBottomCenterOf(top);
                }
            }
            t.check("there is flat ground for the fight", far != null, far);
            p.teleportTo(p.serverLevel(), far.x, far.y, far.z - 1, 0, 0);
        }));
        then(20, () -> knight = knight());
        then(40, () -> t.shot("knight"));
        then(1, () -> server(p -> {
            mortal(p);
            Strikes.harm(knight, KnightBlows.chain(KnightTuning.defaults(), 1).blows().getFirst(), p);
        }));
        then(6, () -> {
            t.check("dead, and it waits", t.server(p -> p.isDeadOrDying() && knight.waiting()), t.player().getHealth());
            t.player().respawn();
        });
        then(6, () -> t.mc.setScreen(null));
        land();
        then(1, () -> {
            t.check("back at the forge", t.server(p -> p.position().closerThan(Vec3.atCenterOf(forge), 6)), t.player().position());
            t.check("with a tombstone", t.server(p -> Graves.of(p).visible().size()) == 1, "");
        });
        // Another one, and this time the player wins.
        then(1, () -> {
            beside(forge, false);
            knight = null;
        });
        then(10, () -> knight = knight());
        then(20, () -> t.shot("another"));
        wait("it falls", 400, () -> t.server(p -> {
            strike(p, knight);
            return !knight.isAlive();
        }));
        then(60, () -> t.check("still one waits", t.server(p -> dev.doomforge.rival.RivalRecord.marks(p).size()) == 1, ""));
    }

    private Rival knight() {
        return t.server(p -> {
            Rival rival = RivalEntities.RUNE_KNIGHT.get().create(p.serverLevel());
            rival.setPersistenceRequired();
            Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
            rival.moveTo(at.x, at.y, at.z, p.getYRot() + 180, 0);
            p.serverLevel().addFreshEntity(rival);
            return rival;
        });
    }

    /** With one health left, by the player's own blow. */
    private static void strike(ServerPlayer p, LivingEntity foe) {
        if (foe.isAlive()) {
            foe.setHealth(1);
            foe.invulnerableTime = 0;
            foe.hurt(p.damageSources().playerAttack(p), 500);
        }
    }

    private static void mortal(ServerPlayer p) {
        try {
            var spared = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            spared.setAccessible(true);
            spared.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        p.setHealth(1);
        p.invulnerableTime = 0;
    }

    // What they own.

    private void settles() {
        then(1, () -> server(p -> {
            var bag = p.getInventory();
            bag.setItem(3, named(p, new ItemStack(Items.IRON_SWORD), "Vieja", 2));
            bag.setItem(4, new ItemStack(GearItems.VESPERITE_SWORD.get()));
            ItemStack box = new ItemStack(Items.SHULKER_BOX);
            box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.BOOK))));
            bag.setItem(5, box);
            bag.setItem(6, new ItemStack(Items.BREAD, 12));
            bag.setItem(7, new ItemStack(GearItems.VESPERITE_INGOT.get(), 9));
            bag.setItem(20, new ItemStack(Items.TORCH, 33));
            ItemStack plate = new ItemStack(Items.IRON_CHESTPLATE);
            plate.setDamageValue(37);
            p.setItemSlot(EquipmentSlot.CHEST, plate);
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(BuiltInRegistries.ITEM.get(id("vesperite_boots"))));
            p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            p.getEnderChestInventory().setItem(4, new ItemStack(Items.EMERALD, 2));
            p.giveExperiencePoints(400);
            // The second forge first: where it stands is where they live.
            var level = p.serverLevel();
            List<BlockPos> free = new ArrayList<>(BlockPos.betweenClosedStream(forge.offset(-9, -2, -9), forge.offset(9, 3, 9)).map(BlockPos::immutable)
                    .filter(b -> level.isEmptyBlock(b) && level.isEmptyBlock(b.above()) && level.isEmptyBlock(b.east()) && level.isEmptyBlock(b.east().above())
                            && level.isEmptyBlock(b.west()) && level.isEmptyBlock(b.west().above())
                            && level.getBlockState(b.below()).isSolidRender(level, b.below()) && level.getBlockState(b.east().below()).isSolidRender(level, b.east().below())
                            && b.distManhattan(forge) > 3)
                    .sorted(Comparator.comparingDouble(b -> b.distSqr(forge))).toList());
            home = take(free);
            BlockPos chest = take(free);
            BlockPos bed = take(free);
            BlockPos husk = take(free);
            level.setBlockAndUpdate(home, ProgressRegistry.FORGE.get().defaultBlockState());
            BlockState unlit = level.getBlockState(home);
            unlit.useWithoutItem(level, p, new BlockHitResult(Vec3.atCenterOf(home), Direction.UP, home, false));
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            Container inside = (Container) level.getBlockEntity(chest);
            inside.setItem(0, new ItemStack(Items.DIAMOND_SWORD));
            inside.setItem(13, new ItemStack(Items.BREAD, 5));
            inside.setItem(26, dev.doomforge.progress.Tempers.at(new ItemStack(Items.IRON_SWORD), 1));
            BlockState red = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
            level.setBlock(bed, red.setValue(BedBlock.PART, BedPart.FOOT), 3);
            level.setBlock(bed.east(), red.setValue(BedBlock.PART, BedPart.HEAD), 3);
            Husk guest = EntityType.HUSK.create(level);
            guest.setCustomName(Component.literal("Viejo"));
            guest.setNoAi(true);
            guest.setPersistenceRequired();
            guest.moveTo(husk.getX() + 0.5, husk.getY(), husk.getZ() + 0.5, 0, 0);
            level.addFreshEntity(guest);
        }));
        then(55, () -> t.mc.setScreen(null));
        then(1, () -> beside(home, true));
        then(5, () -> {
            t.check("two forges", t.server(p -> ProgressAttachments.of(p).forges().size()) == 2, home);
            learn(Ability.DOUBLE_JUMP, Ability.BOLT);
            PacketDistributor.sendToServer(new ForgeRequestPayload(Action.TEMPER, home, 4, Optional.empty()));
            PacketDistributor.sendToServer(new ForgeRequestPayload(Action.TEMPER, home, 4, Optional.empty()));
        });
        then(5, () -> {
            t.check("two learnt and one ember left", t.server(p -> ProgressAttachments.of(p).state().known().size() == 2
                    && ProgressAttachments.of(p).state().embers() == 1), t.server(p -> ProgressAttachments.of(p).state().embers()));
            t.check("the sword is tempered", t.server(p -> dev.doomforge.progress.Tempers.level(p.getInventory().getItem(4))) == 2, "");
            t.shot("home");
        });
        then(3, () -> { });
    }

    private static BlockPos take(List<BlockPos> free) {
        BlockPos one = free.removeFirst();
        free.removeIf(b -> b.distManhattan(one) < 4);
        return one;
    }

    private void learn(Ability... all) {
        for (Ability each : all) {
            PacketDistributor.sendToServer(new ForgeRequestPayload(Action.LEARN, home, each.ordinal(), Optional.empty()));
        }
    }

    // Places.

    private <T extends BlockEntity> List<T> around(ServerPlayer p, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (int i = -7; i <= 7; i++) {
            for (int j = -7; j <= 7; j++) {
                LevelChunk chunk = p.serverLevel().getChunkSource().getChunkNow(p.chunkPosition().x + i, p.chunkPosition().z + j);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream().filter(type::isInstance).map(type::cast).forEach(found::add);
                }
            }
        }
        found.sort(Comparator.comparingDouble(e -> e.getBlockPos().distSqr(p.blockPosition())));
        return found;
    }

    private void visit(PlaceKind kind) {
        then(1, () -> {
            place = t.server(p -> find(p, kind));
            goTo(place);
        });
        land();
        wait("it is on the map", 200, () -> t.server(p -> PlayerPath.of(p).places().all().stream()
                .anyMatch(k -> k.kind() == kind && k.x() == place.getX() && k.z() == place.getZ())));
    }

    private void heals() {
        visit(PlaceKind.HEART);
        then(1, () -> server(p -> {
            heart = around(p, MurkHeartEntity.class).getFirst().getBlockPos();
            strong(p);
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(p.serverLevel(), heart.getX() + 0.5, heart.getY() + 1, heart.getZ() + 0.5, 0, 20);
        }));
        then(40, () -> t.shot("heart"));
        wait("its waves are beaten", 3000, () -> t.server(p -> {
            p.serverLevel().getEntitiesOfClass(Mob.class, new AABB(heart).inflate(30), Mob::isAlive).forEach(m -> strike(p, m));
            return p.serverLevel().getBlockState(heart).getValue(MurkHeartBlock.LOOK) == MurkHeartBlock.Look.OPEN;
        }));
        then(2, () -> server(p -> p.gameMode.destroyBlock(heart)));
        then(20, () -> {
            t.check("the fog around it is gone", t.server(p -> Murk.healedNear(p.serverLevel(), place, 64)), heart);
            t.check("and it gave an ember", t.server(p -> ProgressAttachments.of(p).state().embers()) == 2, "");
            t.shot("healed");
        });
        then(5, () -> { });
    }

    private static void strong(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12000, 4, false, false));
    }

    /** The last room of the foundry, which is far below and far from its mouth. */
    private BlockPos hall() {
        return t.server(p -> p.serverLevel().structureManager().startsForStructure(new ChunkPos(place),
                st -> BuiltInRegistries.STRUCTURE_TYPE.getKey(st.type()).getPath().contains("foundry")).stream()
                .flatMap(start -> start.getPieces().stream()).filter(piece -> piece instanceof FoundryPiece room && room.room().kind() == RoomKind.HALL)
                .map(piece -> piece.getBoundingBox().getCenter()).findFirst().orElse(place));
    }

    private EmberTrapEntity entity(ServerPlayer p) {
        return p.serverLevel().getBlockEntity(trap) instanceof EmberTrapEntity e ? e : null;
    }

    /** Its guardian comes out of its trap and is struck down; from there on everything is what a victory does. */
    private void beats(PlaceKind kind, String trophy) {
        Seal seal = kind.seal().orElseThrow();
        visit(kind);
        then(1, () -> {
            if (kind == PlaceKind.FOUNDRY) {
                goTo(hall());
            }
        });
        land();
        then(1, () -> server(p -> {
            trap = around(p, EmberTrapEntity.class).stream().filter(e -> e.arena().isPresent()).map(BlockEntity::getBlockPos).findFirst().orElseThrow();
            BlockPos in = entity(p).arena().orElseThrow().centre();
            strong(p);
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(p.serverLevel(), in.getX() + 0.5, in.getY() + 0.1, in.getZ() + 5.5, 180, 0);
        }));
        wait("it comes out", 1200, () -> t.server(p -> guardian(p) != null));
        then(60, () -> t.shot(seal.name().toLowerCase()));
        wait("it falls", 1200, () -> t.server(p -> {
            LivingEntity boss = guardian(p);
            if (boss != null) {
                strike(p, boss);
            }
            return Progress.hasSeal(p, seal);
        }));
        then(100, () -> { });
        wait("its weapon is picked up", 400, () -> t.server(p -> {
            p.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(trap).inflate(40)).stream()
                    .filter(i -> i.isAlive() && !i.hasPickUpDelay()).findFirst()
                    .ifPresent(i -> p.teleportTo(p.serverLevel(), i.getX(), i.getY(), i.getZ(), 0, 0));
            return p.getInventory().countItem(BuiltInRegistries.ITEM.get(id(trophy))) == 1;
        }));
        then(1, () -> goTo(place));
        land();
        wait("the place is cleared", 200, () -> t.server(p -> PlayerPath.of(p).places().all().stream().anyMatch(k -> k.kind() == kind && k.cleared())));
        then(1, () -> t.check("nobody will come out again", t.server(p -> p.serverLevel().getChunkAt(trap) != null
                && entity(p) != null && entity(p).phase().name().equals("SPENT")), t.server(p -> entity(p) == null ? null : entity(p).phase())));
    }

    private LivingEntity guardian(ServerPlayer p) {
        EmberTrapEntity here = entity(p);
        return here != null && here.guardian().map(p.serverLevel()::getEntity).orElse(null) instanceof LivingEntity boss && boss.isAlive() ? boss : null;
    }

    // The end.

    private void ending() {
        goHome(true);
        then(5, () -> {
            learn(Ability.AIR_DASH, Ability.FIRM_GUARD, Ability.STEADY_PULSE, Ability.PLUNGE, Ability.REPULSION, Ability.AEGIS, Ability.DEEP_FLASK, Ability.LONG_BREATH);
            t.check("three seals", t.server(p -> ProgressAttachments.of(p).state().seals().size()) == 3, "");
        });
        then(5, () -> PacketDistributor.sendToServer(new ForgeRequestPayload(Action.DESCEND, home, 0, Optional.empty())));
        wait("the way down", 600, () -> Hall.is(t.mc.level) && t.server(p -> Hall.is(p.level()) && DeepHall.smith() != null));
        then(40, () -> server(p -> {
            strong(p);
            p.connection.teleport(Hall.MIDDLE.x, Hall.MIDDLE.y, Hall.MIDDLE.z + 9, 180, 5);
            Vhal vhal = DeepHall.smith();
            vhal.obey(true);
            vhal.hurt(vhal.damageSources().playerAttack(p), 1);
        }));
        then(55, () -> share(0.6F));
        then(70, () -> share(0.3F));
        then(5, () -> t.shot("vhal"));
        then(78, () -> server(p -> {
            Vhal vhal = DeepHall.smith();
            vhal.moveTo(Hall.MIDDLE.x, Hall.MIDDLE.y, Hall.MIDDLE.z + 3, 0, 0);
            vhal.setHealth(vhal.getMaxHealth() * 0.1F);
            vhal.perform(vhal.blows().judgement(), p);
        }));
        then(14, () -> server(p -> {
            Vhal vhal = DeepHall.smith();
            vhal.endJudgement();
            vhal.setHealth(1);
            vhal.invulnerableTime = 0;
            vhal.hurt(vhal.damageSources().playerAttack(p), 60);
        }));
        then(16, () -> { });
        wait("the ending", 1000, () -> t.server(p -> DeepHall.open()));
        then(20, () -> {
            t.shot("after-vhal");
            server(p -> p.connection.teleport(Hall.MIDDLE.x, Hall.MIDDLE.y, Hall.MIDDLE.z + 23.6, 180, 0));
        });
        wait("back in the world", 400, () -> t.mc.level.dimension() == Level.OVERWORLD && t.server(p -> p.level().dimension() == Level.OVERWORLD));
        land();
        then(4, () -> t.check("the Murk is golden", t.server(p -> Murk.golden(p.level())), ""));
    }

    private void share(float health) {
        server(p -> DeepHall.smith().setHealth(DeepHall.smith().getMaxHealth() * health));
    }

    // Home, and the world as it is.

    private void goHome(boolean facing) {
        then(1, () -> goTo(home));
        land();
        then(1, () -> beside(home, facing));
        then(10, () -> t.mc.setScreen(null));
    }

    private void keep(String name) {
        goHome(false);
        then(1, () -> server(p -> {
            p.removeAllEffects();
            // As any right click on it.
            p.serverLevel().getBlockState(home).useWithoutItem(p.serverLevel(), p, new BlockHitResult(Vec3.atCenterOf(home), Direction.UP, home, false));
            p.getInventory().selected = 0;
        }));
        then(20, () -> {
            t.mc.setScreen(null);
            t.player().getInventory().selected = 0;
            t.check("the ember of the road is in hand", t.player().getMainHandItem().is(ProgressRegistry.GUIDE_EMBER.get()), t.player().getMainHandItem());
        });
        then(5, () -> t.tap(t.mc.options.keyUse));
        wait("the ember answers", 1200, () -> t.server(p -> ProgressAttachments.of(p).lastSpark().isPresent()));
        then(100, () -> t.shot(name));
        then(5, () -> leave(null));
        wait("inside again", 1200, () -> t.mc.player != null && t.mc.level != null);
        land();
        then(80, () -> {
            t.check("still where they were left", t.server(p -> p.position().distanceTo(left)) < 0.1, t.player().position() + " and " + left);
            record = t.server(WorldRecord::take);
            leave(name);
        });
        wait("inside once more", 1200, () -> t.mc.player != null && t.mc.level != null);
        land();
        then(80, () -> {
            List<String> lost = t.server(p -> WorldRecord.lost(record, WorldRecord.take(p)));
            t.check(name + ": this same version reads all of it", lost.isEmpty(), lost);
        });
    }

    private void leave(String copyAs) {
        t.mc.level.disconnect();
        t.mc.disconnect(new GenericMessageScreen(Component.literal("playtest")));
        if (copyAs != null) {
            Path game = t.mc.gameDirectory.toPath().toAbsolutePath().normalize();
            Path to = game.resolve("samples").resolve(copyAs);
            try {
                if (Files.exists(to)) {
                    try (Stream<Path> old = Files.walk(to)) {
                        old.sorted(Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
                    }
                }
                Path from = game.resolve("saves").resolve("playtest");
                try (Stream<Path> files = Files.walk(from)) {
                    for (Path file : files.toList()) {
                        Path copy = to.resolve("world").resolve(from.relativize(file).toString());
                        if (Files.isDirectory(file)) {
                            Files.createDirectories(copy);
                        } else if (!file.endsWith("session.lock")) {
                            Files.copy(file, copy);
                        }
                    }
                }
                Files.writeString(to.resolve("saved.snbt"), new SnbtPrinterTagVisitor().visit(record) + "\n");
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }
        t.mc.createWorldOpenFlows().openWorld("playtest", () -> t.check("the world opens again", false, "refused"));
    }
}
