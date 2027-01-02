package dev.doomforge.playtest;

import dev.doomforge.grave.Graves;
import dev.doomforge.place.PlaceBlocks;
import dev.doomforge.place.Places;
import dev.doomforge.place.core.AnvilRoom;
import dev.doomforge.place.core.Box;
import dev.doomforge.place.core.PlaceId;
import dev.doomforge.saga.SagaModule;
import dev.doomforge.saga.SagaRecord;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

/** The held days: into the Small Anvil, what cannot be done there, and every way out of it. */
final class PlaceScenes {
    private static final AnvilRoom ROOM = AnvilRoom.ALL.getFirst();
    /** On its floor, in the middle. */
    private static final Vec3 MIDDLE = new Vec3(ROOM.middleX() + 0.5, AnvilRoom.FLOOR + 1, ROOM.middleZ() + 0.5);
    /** On the embers. */
    private static final double RIM = 12.9;
    private static final float LOOKING = 37;

    private final Playtest t;
    /** Where they were when they went in. */
    private Vec3 from;

    PlaceScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return Scene.tagged("mundo", "c1", List.of(look(), sealed(), edge(), menu(), spared(), again(), shut(), relog(), left()));
    }

    private void server(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    private boolean ready() {
        return t.mc.level != null && Places.is(t.mc.level) && t.server(p -> Places.is(p.level()));
    }

    private boolean out() {
        return t.mc.player != null && t.mc.level != null && t.mc.level.dimension() == Level.OVERWORLD
                && t.server(p -> p.level().dimension() == Level.OVERWORLD);
    }

    private void enter() {
        t.holdLook = false;
        from = t.server(ServerPlayer::position);
        t.check("they go in", t.server(p -> Places.enter(p, PlaceId.SMALL_ANVIL)), "");
    }

    /** In the first room, with the saga on, from tick 0. */
    private Scene inside(String name) {
        return new Scene(name).at(-8, () -> {
            ArenaSettings.saga(true);
            t.holdLook = false;
            t.player().setYRot(LOOKING);
        }).at(0, this::enter).until(1, "they are in the room", 200, this::ready);
    }

    /** So far from the middle to the east and to the south. */
    private void stand(double east, double up, double south, float yaw) {
        server(p -> p.connection.teleport(MIDDLE.x + east, MIDDLE.y + up, MIDDLE.z + south, yaw, 10));
    }

    private void back(String how) {
        Vec3 at = t.server(ServerPlayer::position);
        t.check(how + " takes them back", out(), t.server(p -> p.level().dimension().location()));
        t.check("to the very place", at.distanceTo(from) < 0.05, at + " was " + from);
    }

    private void film(double east, double up, double south, double atUp) {
        t.film(MIDDLE.add(east, up, south), MIDDLE.add(0, atUp, 0));
    }

    private static int wrong(ServerLevel held) {
        Box all = ROOM.bounds();
        int wrong = 0;
        for (BlockPos pos : BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())) {
            if (held.getBlockState(pos) != PlaceBlocks.state(ROOM.at(pos.getX(), pos.getY(), pos.getZ()))) {
                wrong++;
            }
        }
        return wrong;
    }

    private void intact(String when) {
        int wrong = t.server(p -> wrong(p.serverLevel()));
        t.check(when + " the room is as it is drawn", wrong == 0, wrong + " blocks");
    }

    private Scene look() {
        long[] took = new long[1];
        return new Scene("place-anvil").at(-8, () -> ArenaSettings.saga(true)).at(0, () -> {
            long start = System.nanoTime();
            enter();
            took[0] = (System.nanoTime() - start) / 1_000_000;
        }).until(1, "they are in the room", 200, this::ready).at(20, () -> {
            t.check("alone in the first room", t.server(p -> Places.room(p).orElse(null) == ROOM && p.serverLevel().getEntities((Entity) null,
                    new AABB(p.blockPosition()).inflate(40), e -> !(e instanceof Player)).isEmpty()), took[0] + " ms");
            Vec3 at = t.server(ServerPlayer::position);
            t.check("standing on its floor", at.distanceTo(MIDDLE.add(0, 0, AnvilRoom.ARRIVAL)) < 0.1 && t.player().onGround(), at);
            t.check("the client knows the room too", Places.room(t.player()).orElse(null) == ROOM, t.player().position());
            intact("just made");
            t.shot("arrival");
        }).at(24, () -> t.view(CameraType.THIRD_PERSON_BACK)).at(28, () -> t.shot("behind"))
                .at(30, () -> film(17, 11, 17, 0)).at(34, () -> t.shot("above"))
                .at(36, () -> film(24, -7, 14, -1)).at(40, () -> t.shot("under"))
                .at(42, () -> film(0, 30, 0.1, 0)).at(46, () -> t.shot("plan"))
                .at(48, () -> {
                    t.view(CameraType.FIRST_PERSON);
                    stand(0, 0, -10.5, 180);
                }).at(54, () -> t.shot("rim"));
    }

    private Scene sealed() {
        return inside("place-sealed").at(20, () -> {
            t.give(0, new ItemStack(Items.STONE, 8));
            t.give(1, new ItemStack(Items.LAVA_BUCKET));
            t.give(2, new ItemStack(Items.FLINT_AND_STEEL));
            t.give(3, new ItemStack(Items.ENDER_PEARL, 2));
            server(p -> p.connection.teleport(MIDDLE.x, MIDDLE.y, MIDDLE.z + 5, 180, 60));
        }).at(26, () -> t.tap(t.mc.options.keyUse)).at(30, () -> {
            t.check("no block is placed", t.server(p -> p.getInventory().getItem(0).getCount()) == 8, "");
            t.player().getInventory().selected = 1;
        }).at(34, () -> t.tap(t.mc.options.keyUse)).at(38, () -> {
            t.check("no bucket is emptied", t.server(p -> p.getInventory().getItem(1).is(Items.LAVA_BUCKET)), "");
            t.player().getInventory().selected = 2;
        }).at(42, () -> t.tap(t.mc.options.keyUse)).at(46, () -> {
            server(p -> p.setGameMode(GameType.CREATIVE));
            t.check("nothing is broken, not even in creative",
                    t.server(p -> !p.gameMode.destroyBlock(BlockPos.containing(MIDDLE.add(0, -1, 3)))), "");
            t.player().getInventory().selected = 0;
        }).at(50, () -> t.tap(t.mc.options.keyUse)).at(54, () -> {
            server(p -> p.serverLevel().explode(null, MIDDLE.x, MIDDLE.y, MIDDLE.z, 6, true, Level.ExplosionInteraction.BLOCK));
        }).at(58, () -> {
            intact("after all that");
            server(p -> {
                p.setGameMode(GameType.SURVIVAL);
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
                p.startFallFlying();
            });
        }).at(62, () -> {
            t.check("nobody flies there", t.server(p -> !p.isFallFlying()), "");
            t.player().getInventory().selected = 3;
            stand(0, 0, -9, 180);
        }).at(68, () -> t.tap(t.mc.options.keyUse)).at(150, () -> {
            Vec3 at = t.server(ServerPlayer::position);
            t.check("no pearl leaves the room", at.distanceTo(MIDDLE.add(0, 0, -9)) < 0.5, at);
            t.check("nor does one that was thrown before going in", t.server(p -> pearl(p, p.server.overworld()).isCanceled()), "");
            t.check("one thrown inside moves them inside", !t.server(p -> pearl(p, p.serverLevel()).isCanceled()), "");
            server(Places::leave);
        }).until(152, "they are out", 200, this::out).at(156, () -> t.check("one that stayed inside does not bring them back",
                t.server(p -> pearl(p, p.server.getLevel(Places.HELD)).isCanceled()), ""));
    }

    /** What Minecraft asks when a pearl of this player falls in the middle of the room, in that dimension. */
    private static EntityTeleportEvent.EnderPearl pearl(ServerPlayer player, ServerLevel where) {
        ThrownEnderpearl pearl = new ThrownEnderpearl(where, player);
        return EventHooks.onEnderPearlLand(player, MIDDLE.x, MIDDLE.y, MIDDLE.z, pearl, 5,
                BlockHitResult.miss(MIDDLE, Direction.DOWN, BlockPos.containing(MIDDLE)));
    }

    private Scene edge() {
        float[] health = new float[1];
        return inside("place-edge").at(20, () -> {
            health[0] = t.health(t.player());
            stand(RIM, 0, 0, -90);
        }).at(25, () -> stand(6, 0, 0, -90)).at(44, () -> {
            t.check("whoever only crosses the rim stays", this.ready(), t.server(ServerPlayer::position));
            stand(RIM, 0, 0, -90);
        }).at(48, () -> t.shot("on-the-rim")).until(49, "the rim takes them", 60, this::out).at(60, () -> {
            back("the rim");
            t.check("looking where they looked", Math.abs(t.player().getYRot() - LOOKING) < 1, t.player().getYRot());
            t.check("it does not hurt", t.health(t.player()) >= health[0], t.health(t.player()));
            t.shot("back");
        }).at(64, this::enter).until(65, "they are in again", 200, this::ready).at(84, () -> stand(16, 0, 0, -90))
                .until(86, "falling takes them", 100, this::out).at(100, () -> {
                    back("falling off");
                    t.check("nor does that", t.health(t.player()) >= health[0], t.health(t.player()));
                });
    }

    /** The button, in the smallest window that Minecraft allows, and the way back when somebody has built on it. */
    private Scene menu() {
        return inside("place-menu").at(8, () -> t.mc.getWindow().setWindowed(640, 480)).at(12, () -> {
            t.interfaceScale(2);
            server(p -> {
                ServerLevel world = p.server.overworld();
                world.setBlockAndUpdate(BlockPos.containing(from), Blocks.STONE.defaultBlockState());
                world.setBlockAndUpdate(BlockPos.containing(from).above(), Blocks.STONE.defaultBlockState());
            });
        }).at(20, () -> t.mc.setScreen(new PauseScreen(true))).at(24, () -> t.shot("menu")).at(28, () -> {
            Button leave = leaveButton();
            t.check("the menu has the way out", leave != null, "");
            if (leave == null) {
                return;
            }
            boolean clear = t.mc.screen.children().stream().noneMatch(other -> other != leave && other instanceof Button b
                    && b.getY() < leave.getY() + leave.getHeight() && leave.getY() < b.getY() + b.getHeight());
            t.check("whole, and over no other", clear && leave.getY() >= 0 && leave.getY() + leave.getHeight() <= t.mc.screen.height,
                    leave.getY() + " of " + t.mc.screen.height);
            leave.onPress();
        }).until(30, "the menu takes them", 100, this::out).at(44, () -> {
            Vec3 at = t.server(ServerPlayer::position);
            t.check("over what was built there", at.distanceTo(from.add(0, 2, 0)) < 0.05, at + " was " + from);
            t.mc.setScreen(new PauseScreen(true));
        }).at(48, () -> {
            t.check("outside the menu is the usual", leaveButton() == null, "");
            t.mc.setScreen(null);
            t.mc.getWindow().setWindowed(854, 480);
        }).at(54, () -> { });
    }

    private Button leaveButton() {
        return t.mc.screen.children().stream().filter(each -> each instanceof Button b && b.getMessage().getContents()
                instanceof TranslatableContents words && words.getKey().equals("place.doomforge.leave")).map(Button.class::cast)
                .findFirst().orElse(null);
    }

    /** Nothing is lost there: not what is thrown, not a life. And whoever dies by a command finds their things outside. */
    private Scene spared() {
        return inside("place-spared").at(20, () -> {
            t.give(2, new ItemStack(Items.IRON_SWORD));
            t.give(4, new ItemStack(Items.DIAMOND, 5));
            t.player().getInventory().selected = 2;
        }).at(24, () -> t.tap(t.mc.options.keyDrop)).at(28, () -> t.player().getInventory().selected = 4)
                .at(30, () -> t.tap(t.mc.options.keyDrop)).at(36, () -> {
                    t.check("what they throw comes back to the same hand", t.server(p -> p.getInventory().getItem(2).is(Items.IRON_SWORD)
                            && p.getInventory().getItem(4).getCount() == 5), t.server(p -> p.getInventory().items.subList(0, 9).toString()));
                    t.check("and their game sees it", t.player().getInventory().getItem(2).is(Items.IRON_SWORD)
                            && t.player().getInventory().getItem(4).getCount() == 5, t.player().getInventory().items.subList(0, 9));
                    server(p -> p.hurt(p.damageSources().generic(), 1000));
                    t.check("half a heart is left", t.health(t.player()) == 1, t.health(t.player()));
                }).at(60, () -> {
                    server(p -> p.hurt(p.damageSources().generic(), 1000));
                    t.check("also of half a heart", t.health(t.player()) == 1, t.health(t.player()));
                    server(ServerPlayer::kill);
                }).at(70, () -> t.player().respawn()).until(72, "up again in the world", 200, this::out).at(84, () -> {
                    t.mc.setScreen(null);
                    t.check("the tombstone is where they came from", t.server(p -> Graves.of(p).all().stream().anyMatch(g ->
                            g.spot().dimension() == Level.OVERWORLD && g.spot().at().distanceTo(from) < 1)), t.server(p -> Graves.of(p).all()));
                });
    }

    /** Whatever was left in a room is gone for the next one, but their own things go with them. */
    private Scene again() {
        return inside("place-again").at(20, () -> {
            server(p -> {
                ServerLevel held = p.serverLevel();
                held.setBlockAndUpdate(BlockPos.containing(MIDDLE), Blocks.STONE.defaultBlockState());
                held.setBlockAndUpdate(BlockPos.containing(MIDDLE.add(3, -1, 0)), Blocks.AIR.defaultBlockState());
                Zombie zombie = EntityType.ZOMBIE.create(held);
                zombie.setNoAi(true);
                zombie.moveTo(MIDDLE.add(5, 0, 0));
                held.addFreshEntity(zombie);
                held.addFreshEntity(new ItemEntity(held, MIDDLE.x - 6, MIDDLE.y, MIDDLE.z, new ItemStack(Items.DIAMOND, 3)));
            });
            t.check("the room was changed", t.server(p -> wrong(p.serverLevel())) == 2, "");
        }).at(24, () -> server(Places::leave)).until(26, "they are out", 200, this::out).at(36, () -> {
            back("asking for it");
            t.check("with what was theirs", t.server(p -> p.getInventory().countItem(Items.DIAMOND)) == 3, "");
        }).at(40, this::enter).until(41, "they are in again", 200, this::ready).at(60, () -> {
            intact("the next time");
            t.check("and empty", t.server(p -> p.serverLevel().getEntities((Entity) null, new AABB(p.blockPosition()).inflate(40),
                    e -> !(e instanceof Player)).isEmpty()), "");
            // As if what they had written could not be read.
            server(p -> {
                p.removeData(SagaRecord.DATA);
                Places.leave(p);
            });
        }).until(62, "without a way back they go home", 200, this::out).at(74, () -> t.check("alive", t.player().isAlive(), t.player().position()));
    }

    private Scene shut() {
        return new Scene("place-shut").at(0, () -> {
            t.check("with the saga off nobody goes in", !t.server(p -> Places.enter(p, PlaceId.SMALL_ANVIL)), "");
            t.check("and nothing is written", !t.server(p -> p.hasData(SagaRecord.DATA)), "");
        }).at(4, () -> t.shot("closed")).at(30, () -> {
            ArenaSettings.saga(true);
            Zombie zombie = t.spawn(EntityType.ZOMBIE, 6, 0, false);
            server(p -> zombie.setTarget(p));
            t.check("nor with somebody after them", !t.server(p -> Places.enter(p, PlaceId.SMALL_ANVIL)), "");
            server(p -> zombie.discard());
        }).at(34, () -> {
            t.check("then they do", t.server(p -> Places.enter(p, PlaceId.SMALL_ANVIL)), "");
        }).until(36, "they are in the room", 200, this::ready).at(50, () -> {
            t.check("not from a room into another", !t.server(p -> Places.enter(p, PlaceId.SMALL_ANVIL)), "");
            t.check("they are still there", ready(), "");
        });
    }

    /** The world closes with them inside, and they are outside when it opens: with the saga on, and turned off meanwhile. */
    private Scene relog() {
        return inside("place-relog").at(2, () -> ArenaSettings.sagaForGood(true)).at(20, () -> t.give(4, new ItemStack(Items.DIAMOND, 5)))
                .at(24, t::leaveAndComeBack).until(26, "outside again", 1200, this::out).at(40, () -> {
                    back("closing the world");
                    t.check("with their things", t.server(p -> p.getInventory().countItem(Items.DIAMOND)) == 5, "");
                    t.shot("back");
                }).at(44, this::enter).until(45, "they are in again", 200, this::ready).at(64, () -> ArenaSettings.sagaForGood(false))
                .at(66, t::leaveAndComeBack).until(68, "outside again", 1200, this::out).at(82, () -> back("closing it with the saga off"));
    }

    /** Closed with a full pack and things of theirs on the floor, twice, and a monster that nobody took away. */
    private Scene left() {
        return inside("place-left").at(2, () -> ArenaSettings.sagaForGood(true)).at(20, () -> server(p -> {
            for (int i = 0; i < p.getInventory().items.size(); i++) {
                p.getInventory().items.set(i, new ItemStack(Items.WOODEN_SWORD));
            }
            ServerLevel held = p.serverLevel();
            held.addFreshEntity(new ItemEntity(held, MIDDLE.x - 6, MIDDLE.y, MIDDLE.z, new ItemStack(Items.DIAMOND, 3)));
            Zombie zombie = EntityType.ZOMBIE.create(held);
            zombie.setNoAi(true);
            zombie.setPersistenceRequired();
            zombie.moveTo(MIDDLE.add(5, 0, 0));
            held.addFreshEntity(zombie);
        })).at(24, t::leaveAndComeBack).until(26, "outside again", 1200, this::out).at(46, () -> {
            t.check("what did not fit is given to them outside, once", diamonds() == 3, diamonds());
            server(p -> p.getInventory().clearContent());
        }).at(50, t::leaveAndComeBack).until(52, "the world is there again", 1200, this::out).at(100, () -> {
            t.check("and not again", diamonds() <= 3, diamonds());
            ArenaSettings.saga(true);
            t.check("they go in", t.server(p -> Places.enter(p, PlaceId.SMALL_ANVIL)), "");
        }).until(102, "they are in the room", 200, this::ready).at(150, () -> {
            t.check("no monster was waiting", t.server(p -> p.serverLevel().getEntities((Entity) null,
                    new AABB(p.blockPosition()).inflate(40), e -> !(e instanceof Player)).isEmpty()), "");
            ArenaSettings.sagaForGood(false);
        }).at(230, () -> { }); // What is written is read again a while later, and would turn off the next scene.
    }

    /** Theirs or on the ground around them. */
    private int diamonds() {
        return t.server(p -> p.getInventory().countItem(Items.DIAMOND) + p.serverLevel().getEntitiesOfClass(ItemEntity.class,
                p.getBoundingBox().inflate(12), i -> i.getItem().is(Items.DIAMOND)).stream().mapToInt(i -> i.getItem().getCount()).sum());
    }

    // ---- The samples

    /** The dimension is there in a world that was made without it, and going in and out changes nothing of theirs. */
    Scene sample(SampleWorld sample) {
        CompoundTag[] had = new CompoundTag[1];
        return new Scene("sample-place-" + sample.name()).tags("mundo", "c1").asLoaded().until(0, "the land is there", 2400, t::loaded).at(0, () -> {
            ArenaSettings.saga(true);
            server(SagaModule::meet);
            t.check("the held days have come to this world", t.server(p -> p.server.getLevel(Places.HELD) != null), "");
            had[0] = t.server(WorldRecord::take);
            enter();
        }).until(1, "they are in the room", 400, this::ready).at(20, () -> {
            intact("in an old world");
            t.shot("room");
            server(Places::leave);
        }).until(22, "they are out", 400, this::out).until(36, "the land is there", 2400, t::loaded).at(36, () -> {
            back("asking for it");
            kept("in and out", had[0]);
            enter();
        }).until(38, "they are in again", 400, this::ready).at(56, t::leaveAndComeBack).until(58, "outside again", 1200, this::out)
                .until(70, "the land is there", 2400, t::loaded).at(70, () -> {
                    back("closing the world");
                    kept("closed inside", had[0]);
                    t.check("the sample is as it was", sample.untouched(), sample.folder());
                });
    }

    private void kept(String when, CompoundTag had) {
        CompoundTag now = t.server(WorldRecord::take);
        for (String part : SagaScenes.KEPT) {
            List<String> lost = part.equals("saga") ? List.of() : WorldRecord.lost(had.getCompound(part), now.getCompound(part));
            t.check(when + ": " + part, lost.isEmpty(), lost);
        }
    }
}
