package dev.doomforge.place;

import dev.doomforge.DoomForge;
import dev.doomforge.config.SagaConfig;
import dev.doomforge.deep.Hall;
import dev.doomforge.place.core.AnvilRoom;
import dev.doomforge.place.core.Box;
import dev.doomforge.place.core.Drawing;
import dev.doomforge.place.core.LeftThings;
import dev.doomforge.place.core.PlaceId;
import dev.doomforge.place.core.PlacePlan;
import dev.doomforge.place.core.WayBack;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.saga.Pages;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.core.Page;
import dev.doomforge.saga.core.Section;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Into the places of the held days and out of them. Where each player came from is in their own record from the moment
 * they go in, and whoever opens the world inside a place is taken back there: neither leaving the game nor a server that
 * stops can lose anybody.
 */
public final class Places {
    /** The one dimension of all of them. */
    public static final ResourceKey<Level> HELD = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "held_days"));

    /** Blocks that somebody is lifted if what was air when they left is not any more. */
    private static final int LIFT = 3;
    /** Somebody who crawls. If this fits, so do they. */
    private static final double LOW = 0.6;

    /** See {@link AnvilRoom#onRim}. */
    private static final Map<UUID, Integer> ON_RIM = new HashMap<>();
    /** Those who opened the world inside a place, and for how many ticks they have been waiting to be taken out of it. */
    private static final Map<UUID, Integer> RETURNING = new HashMap<>();
    /** Whatever happens. Fewer than it takes to fall from a place to where the void hurts. */
    private static final int LONGEST_WAIT = 60;
    private static final List<Consumer<ServerPlayer>> BEFORE_LEAVING = new CopyOnWriteArrayList<>();

    private Places() {
    }

    public static boolean is(Level level) {
        return level.dimension() == HELD;
    }

    /** Both sides: the room of the Small Anvil that they are in. */
    public static Optional<AnvilRoom> room(Player player) {
        return is(player.level()) ? Drawing.around(player.getX(), player.getZ())
                .flatMap(plan -> plan instanceof AnvilRoom room ? Optional.of(room) : Optional.empty()) : Optional.empty();
    }

    // In.

    /** Why this player cannot go into that place now, or nothing if they can. */
    public static Optional<Component> refusal(ServerPlayer player, PlaceId place) {
        ServerLevel held = player.server.getLevel(HELD);
        if (!SagaConfig.enabled() || held == null) {
            return no("place_closed");
        }
        // One leads to another only if that is not where they are, nor the hall of the last smith, which nobody leaves so.
        if (!player.isAlive() || player.isSpectator() || Hall.is(player.level())
                || is(player.level()) && Drawing.around(player.getX(), player.getZ()).filter(in -> in.place() == place).isPresent()) {
            return no("place_from_here");
        }
        if (Forges.chased(player)) {
            return no("chased");
        }
        return switch (place) {
            case SMALL_ANVIL -> free(held).isEmpty() ? no("small_anvil_full") : Optional.empty();
        };
    }

    private static Optional<Component> no(String why) {
        return Optional.of(Component.translatable("refused.doomforge." + why));
    }

    /** The first room with nobody in it, dead or alive. */
    private static Optional<AnvilRoom> free(ServerLevel held) {
        return AnvilRoom.ALL.stream().filter(room -> held.players().stream()
                .noneMatch(other -> room.bounds().column(other.getX(), other.getZ()))).findFirst();
    }

    /**
     * Takes the player there, from wherever they are, into the place as it is drawn. If it cannot be, they are told why
     * and nothing happens.
     *
     * @return whether they are in
     */
    public static boolean enter(ServerPlayer player, PlaceId place) {
        Optional<Component> refusal = refusal(player, place);
        if (refusal.isPresent()) {
            NoticePayload.send(player, NoticePayload.Kind.REFUSED, refusal.get(), Component.empty());
            return false;
        }
        ServerLevel held = player.server.getLevel(HELD);
        AnvilRoom room = free(held).orElseThrow();
        player.stopRiding();
        WayBack from = new WayBack(player.level().dimension().location().toString(), player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot());
        // The floor has to be there before anybody stands on it.
        PlaceBlocks.restore(held, room);
        clear(held, room);
        ON_RIM.remove(player.getUUID());
        RETURNING.remove(player.getUUID());
        SagaRecord.change(player, saga -> saga.page(Section.TRAVEL, page -> from.to(page, place)));
        burst(player);
        carry(player, new Way(held, new Vec3(room.middleX() + 0.5, AnvilRoom.FLOOR + 1, room.middleZ() + 0.5 + AnvilRoom.ARRIVAL),
                AnvilRoom.ARRIVAL_YAW, 0));
        if (!is(player.level())) {
            return false; // Another mod did not let them.
        }
        burst(player);
        player.displayClientMessage(Component.translatable("place.doomforge." + place.id() + ".way_out"), true);
        return true;
    }

    // Out.

    /**
     * For whoever lends something in there. Called before a player is taken out or left without this dimension by leaving
     * the game or by its end, while they are still inside and before what is on the floor is gathered for them. It may be
     * called again for the same one. Register once, while the mod loads.
     */
    public static void beforeLeaving(Consumer<ServerPlayer> listener) {
        BEFORE_LEAVING.add(listener);
    }

    /** What lies on the floor of their room. Nothing if somebody else is in it: then it may not be theirs. */
    public static List<ItemEntity> theirThings(ServerPlayer player) {
        return !is(player.level()) ? List.of() : Drawing.around(player.getX(), player.getZ())
                .filter(plan -> alone(player.serverLevel(), plan, player))
                .map(plan -> player.serverLevel().getEntitiesOfClass(ItemEntity.class, all(plan))).orElse(List.of());
    }

    /**
     * Takes them back to where they were when they came in, with whatever of theirs is still on the floor. From anywhere
     * in the held days, however they got there; nothing if they are somewhere else.
     */
    public static void leave(ServerPlayer player) {
        if (!is(player.level())) {
            return;
        }
        BEFORE_LEAVING.forEach(listener -> listener.accept(player));
        ServerLevel held = player.serverLevel();
        Optional<PlacePlan> in = Drawing.around(player.getX(), player.getZ());
        // Somebody else may have gone into the room of whoever left the game in it. Then nothing there is theirs.
        Optional<PlacePlan> own = in.filter(plan -> alone(held, plan, player));
        List<ItemStack> tooMuch = own.map(plan -> pickUp(held, plan, player)).orElse(List.of());
        PlaceId place = in.map(PlacePlan::place).orElse(PlaceId.SMALL_ANVIL);
        burst(player);
        carry(player, wayOut(player, place));
        player.displayClientMessage(Component.empty(), true); // How to leave, if they have only just gone in.
        tooMuch.forEach(stack -> player.drop(stack, false));
        if (is(player.level())) {
            return; // Another mod did not let them. Their way back stays.
        }
        own.ifPresent(plan -> clear(held, plan));
        ON_RIM.remove(player.getUUID());
        RETURNING.remove(player.getUUID());
        SagaRecord.change(player, saga -> saga.page(Section.TRAVEL, page -> WayBack.forget(page, place)));
        giveLeft(player);
        burst(player);
    }

    /** Where they were when they went into the place where they are now. */
    static Optional<WayBack> wayBack(ServerPlayer player) {
        return Drawing.around(player.getX(), player.getZ())
                .flatMap(plan -> WayBack.from(SagaRecord.of(player).page(Section.TRAVEL), plan.place()));
    }

    /** Nothing if that world does not exist any more. */
    static Optional<ServerLevel> level(MinecraftServer server, WayBack back) {
        return Optional.ofNullable(ResourceLocation.tryParse(back.dimension()))
                .map(id -> server.getLevel(ResourceKey.create(Registries.DIMENSION, id)));
    }

    private static Way wayOut(ServerPlayer player, PlaceId place) {
        return WayBack.from(SagaRecord.of(player).page(Section.TRAVEL), place).flatMap(back -> level(player.server, back)
                .filter(level -> !is(level) || Drawing.around(back.x(), back.z()).filter(in -> in.place() != place).isPresent())
                .flatMap(level -> room(player, level, new Vec3(back.x(), back.y(), back.z()))
                        .map(at -> new Way(level, at, back.yaw(), back.pitch())))).orElseGet(() -> home(player));
    }

    /** That point or just over it, if somebody has built there since. Nothing if they built a lot. */
    private static Optional<Vec3> room(ServerPlayer player, ServerLevel level, Vec3 at) {
        level.getChunkAt(BlockPos.containing(at)); // What is not loaded would seem to be air.
        for (int up = 0; up <= LIFT; up++) {
            Vec3 there = at.add(0, up, 0);
            if (level.noCollision(player, AABB.ofSize(there.add(0, LOW / 2, 0), LOW, LOW, LOW).deflate(1.0E-5))) {
                return Optional.of(there);
            }
        }
        return Optional.empty();
    }

    /** Where they would wake up after dying. */
    private static Way home(ServerPlayer player) {
        DimensionTransition home = player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
        if (is(home.newLevel()) || Hall.is(home.newLevel())) {
            ServerLevel world = player.server.overworld();
            return new Way(world, world.getSharedSpawnPos().getBottomCenter(), 0, 0);
        }
        return new Way(home.newLevel(), home.pos(), home.yRot(), home.xRot());
    }

    private record Way(ServerLevel level, Vec3 at, float yaw, float pitch) {
    }

    private static void carry(ServerPlayer player, Way to) {
        player.stopFallFlying();
        player.ejectPassengers();
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.teleportTo(to.level(), to.at().x, to.at().y, to.at().z, Set.of(), to.yaw(), to.pitch());
    }

    private static void burst(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ProgressRegistry.EMBER.get(), player.getX(), player.getY(0.5), player.getZ(), 40, 0.3, 0.6, 0.3, 0.08);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    // What is in a place besides its drawing.

    private static AABB all(PlacePlan plan) {
        Box box = plan.bounds();
        return new AABB(box.minX(), Drawing.MIN_Y, box.minZ(), box.maxX() + 1, Drawing.MIN_Y + Drawing.HEIGHT, box.maxZ() + 1);
    }

    private static boolean alone(ServerLevel held, PlacePlan plan, ServerPlayer player) {
        return held.players().stream().noneMatch(other -> other != player && plan.bounds().column(other.getX(), other.getZ()));
    }

    /** Only what has already been read from the disk: see {@link #onJoin}. */
    private static void clear(ServerLevel held, PlacePlan plan) {
        held.getEntities((Entity) null, all(plan), entity -> !(entity instanceof Player)).forEach(Entity::discard);
    }

    /** Everything on the floor goes to their pack. Returns what does not fit: all of it, if they are dead. */
    private static List<ItemStack> pickUp(ServerLevel held, PlacePlan plan, ServerPlayer player) {
        List<ItemStack> tooMuch = new ArrayList<>();
        for (ItemEntity item : held.getEntitiesOfClass(ItemEntity.class, all(plan))) {
            ItemStack stack = item.getItem().copy();
            item.discard();
            if (player.isAlive()) {
                player.getInventory().add(stack);
            }
            if (!stack.isEmpty()) {
                tooMuch.add(stack);
            }
        }
        return tooMuch;
    }

    /** They will not be here to pick it up: what does not fit in their pack waits in their record, saved together with it. */
    private static void putAway(ServerPlayer player) {
        if (!is(player.level())) {
            return;
        }
        BEFORE_LEAVING.forEach(listener -> listener.accept(player));
        ServerLevel held = player.serverLevel();
        Drawing.around(player.getX(), player.getZ()).filter(plan -> alone(held, plan, player)).ifPresent(plan -> {
            List<ItemStack> tooMuch = pickUp(held, plan, player);
            if (tooMuch.isEmpty()) {
                return;
            }
            if (!SagaConfig.enabled()) { // Nothing can be written: it waits on the floor.
                tooMuch.forEach(stack -> held.addFreshEntity(new ItemEntity(held, player.getX(), player.getY(), player.getZ(), stack)));
                return;
            }
            List<Page> things = tooMuch.stream().map(stack -> Pages.read((CompoundTag) stack.save(player.registryAccess()))).toList();
            SagaRecord.change(player, saga -> saga.page(Section.TRAVEL, page -> LeftThings.and(page, things)));
        });
    }

    /** Once, for it is taken from their record first. With the saga off it cannot be, so it waits. */
    private static void giveLeft(ServerPlayer player) {
        List<Page> left = LeftThings.of(SagaRecord.of(player).page(Section.TRAVEL));
        if (left.isEmpty() || !SagaConfig.enabled()) {
            return;
        }
        List<ItemStack> things = new ArrayList<>();
        List<Page> unknown = new ArrayList<>(); // Of a mod that is not here now.
        for (Page thing : left) {
            ItemStack.parse(player.registryAccess(), Pages.write(thing)).ifPresentOrElse(things::add, () -> unknown.add(thing));
        }
        SagaRecord.change(player, saga -> saga.page(Section.TRAVEL, page -> LeftThings.only(page, unknown)));
        for (ItemStack stack : things) {
            player.getInventory().add(stack);
            if (!stack.isEmpty()) {
                player.drop(stack, false);
            }
        }
    }

    // Looking after them.

    /** After everybody has moved, so that nobody is taken away in the middle of it. */
    static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel held && is(held)) {
            List.copyOf(held.players()).forEach(Places::watch);
        }
    }

    private static void watch(ServerPlayer player) {
        Integer waited = RETURNING.get(player.getUUID());
        if (waited != null && player.isAlive()) {
            if (waited >= LONGEST_WAIT || allRead(player)) {
                leave(player);
            }
            RETURNING.computeIfPresent(player.getUUID(), (who, ticks) -> ticks + 1);
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.getAbilities().flying) {
            ON_RIM.remove(player.getUUID());
            return;
        }
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        Optional<AnvilRoom> room = room(player);
        int onRim = room.map(in -> in.onRim(ON_RIM.getOrDefault(player.getUUID(), 0), player.getX(), player.getY(), player.getZ(),
                player.onGround())).orElse(0);
        ON_RIM.put(player.getUUID(), onRim);
        if (room.isEmpty() || AnvilRoom.leaves(onRim)) {
            leave(player);
        }
    }

    /**
     * Minecraft reads what lies in a piece of ground after the ground itself, some ticks later. If the game died with things
     * of theirs on the floor, they are not there yet when the player is.
     */
    private static boolean allRead(ServerPlayer player) {
        Box box = Drawing.around(player.getX(), player.getZ()).map(PlacePlan::bounds).orElse(null);
        if (box == null) {
            return true;
        }
        for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
            for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
                if (!player.serverLevel().areEntitiesLoaded(ChunkPos.asLong(x, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whoever left the game from inside, or was inside when it stopped. Also with the saga off by now. */
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        if (!is(player.level())) {
            giveLeft(player);
        } else if (Drawing.around(player.getX(), player.getZ()).filter(plan -> alone(player.serverLevel(), plan, player)).isPresent()) {
            RETURNING.put(player.getUUID(), 0);
        } else {
            leave(player);
        }
    }

    /**
     * No creature of a room outlives a game that died: it would come back from the disk among whoever is there by then. Things
     * may, for whoever left them.
     */
    static void onJoin(EntityJoinLevelEvent event) {
        Entity who = event.getEntity();
        if (event.loadedFromDisk() && is(event.getLevel()) && !(who instanceof Player) && !(who instanceof ItemEntity)
                && Drawing.around(who.getX(), who.getZ()).filter(plan -> plan instanceof AnvilRoom).isPresent()) {
            event.setCanceled(true);
        }
    }

    /** Before they are saved: the next one in this room would find their things. */
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            putAway(player);
            ON_RIM.remove(player.getUUID());
            RETURNING.remove(player.getUUID());
        }
    }

    /** Before anybody is saved. A server that stops does not wait for those who are thrown out to have left. */
    static void onServerStopping(ServerStoppingEvent event) {
        event.getServer().getPlayerList().getPlayers().forEach(Places::putAway);
    }

    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            putAway(player);
            RETURNING.remove(player.getUUID());
        }
    }

    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            giveLeft(player);
        }
    }

    static void onServerStopped(ServerStoppedEvent event) {
        ON_RIM.clear();
        RETURNING.clear();
    }
}
