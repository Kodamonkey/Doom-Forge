package dev.doomforge.playtest;

import dev.doomforge.config.FoundryConfig;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.murk.Murk;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.rival.Arena;
import dev.doomforge.ruin.core.TrapPlan;
import dev.doomforge.ruin.foundry.CrucibleBlock;
import dev.doomforge.ruin.foundry.FireJetBlock;
import dev.doomforge.ruin.foundry.FoundryBlocks;
import dev.doomforge.ruin.foundry.FoundryDoorBlock;
import dev.doomforge.ruin.foundry.FoundryDoorEntity;
import dev.doomforge.ruin.foundry.LampBlock;
import dev.doomforge.ruin.foundry.PlateBlock;
import dev.doomforge.ruin.foundry.RoomBuilder;
import dev.doomforge.ruin.foundry.core.FoundryLayout;
import dev.doomforge.ruin.foundry.core.JetCycle;
import dev.doomforge.ruin.foundry.core.Room;
import dev.doomforge.ruin.foundry.core.RoomKind;
import dev.doomforge.ruin.foundry.core.Rooms;
import dev.doomforge.ruin.foundry.core.Side;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** The sunken foundry. The test world is flat and low, so a whole one hangs in the air, away from the other scenes. */
final class DungeonScenes {
    private static final int RISE = 20;
    private static final long SEED = 4;

    /** Who would live there and what would be written, for other parts of the mod place them. */
    private record Trap(BlockPos pos, TrapPlan plan, @Nullable Arena arena) {
    }

    private record Stone(BlockPos pos, Direction facing, String text) {
    }

    private final Playtest t;
    private final List<Trap> traps = new ArrayList<>();
    private final List<Stone> stones = new ArrayList<>();
    private List<Room> rooms;
    private BlockPos origin;
    private boolean built;

    DungeonScenes(Playtest t) {
        this.t = t;
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (t.playing("foundry-jets") && e.getEntity() instanceof ServerPlayer) {
                burns.add(e.getSource().getMsgId() + " " + e.getNewDamage());
            }
        });
    }

    List<Scene> all() {
        return Scene.tagged("mundo", "c0", List.of(surface(), look("foundry-upper", RoomKind.ENTRANCE, RoomKind.GALLERY, RoomKind.BARRACKS, RoomKind.CRUCIBLE,
                RoomKind.TREASURE), look("foundry-way", RoomKind.JETS, RoomKind.PIT, RoomKind.STAIRS),
                look("foundry-deep", RoomKind.CHAPEL, RoomKind.VESTIBULE, RoomKind.HALL), others("foundry-work-more", 0, 4,
                        RoomKind.GALLERY, RoomKind.BARRACKS, RoomKind.TREASURE), others("foundry-way-more", 4, 3,
                        RoomKind.JETS, RoomKind.PIT, RoomKind.STAIRS), dwellers().tags("enemigos"), jets(), jetsDash(), pit(), shell(),
                crucibles(), inside(), release(), loot()));
    }

    private final RoomBuilder.Dressing dressing = new RoomBuilder.Dressing() {
        @Override
        public void trap(ServerLevelAccessor level, BlockPos pos, TrapPlan plan, @Nullable Arena arena) {
            traps.add(new Trap(pos, plan, arena));
        }

        @Override
        public void stele(ServerLevelAccessor level, BlockPos pos, Direction facing, String text) {
            stones.add(new Stone(pos, facing, text));
        }
    };

    /** The same entrance with a gate where it fits. */
    static Room gated(Room entrance, int rise) {
        Side gate = Stream.of(Side.values()).filter(side -> Rooms.gateFits(entrance, side, rise)).findFirst().orElseThrow();
        return entrance.rising(gate, rise);
    }

    private void build() {
        if (built) {
            return;
        }
        built = true;
        FoundryLayout layout = FoundryLayout.of(SEED);
        rooms = new ArrayList<>(layout.rooms());
        rooms.set(rooms.indexOf(layout.entrance()), gated(layout.entrance(), RISE));
        origin = t.server(p -> dry(rooms, BlockPos.containing(t.x + 400, 60, t.z)));
        t.server(p -> {
            p.teleportTo(p.serverLevel(), origin.getX(), origin.getY() + 60, origin.getZ(), 0, 0);
            p.setNoGravity(true);
            RoomBuilder.buildAll(p.serverLevel(), rooms, origin, dressing);
            return null;
        });
        t.player().setNoGravity(true);
    }

    /** The first place that way where the world has no fog. */
    static BlockPos dry(List<Room> rooms, BlockPos from) {
        BlockPos at = from;
        while (true) {
            BlockPos here = at;
            if (rooms.stream().allMatch(r -> Murk.born(here.getX() + r.cx() * Room.PITCH, here.getZ() + r.cz() * Room.PITCH) == 0)) {
                return at;
            }
            at = at.east(80);
        }
    }

    private Room find(RoomKind kind) {
        return rooms.stream().filter(r -> r.kind() == kind).findFirst().orElseThrow();
    }

    /** From the room's own directions, entered from the north, to the world. */
    private Vec3 at(Room room, double a, double b, double c) {
        Side right = room.in().turn(1);
        Side ahead = room.ahead();
        return new Vec3(origin.getX() + 0.5 + room.cx() * Room.PITCH + right.dx * a + ahead.dx * c,
                origin.getY() + (room.lower() ? -Room.DROP : 0) + b,
                origin.getZ() + 0.5 + room.cz() * Room.PITCH + right.dz * a + ahead.dz * c);
    }

    private void stand(Room room, double a, double b, double c, float turn, float pitch) {
        Vec3 to = at(room, a, b, c);
        float yaw = yaw(room.ahead()) + turn;
        t.pitch = pitch;
        t.moved();
        t.server(p -> {
            p.setNoGravity(false);
            p.teleportTo(p.serverLevel(), to.x, to.y, to.z, yaw, pitch);
            p.resetFallDistance();
            return null;
        });
        t.player().setNoGravity(false);
    }

    static float yaw(Side side) {
        return switch (side) {
            case SOUTH -> 0;
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> 270;
        };
    }

    private Scene scene(String name) {
        return new Scene(name).at(-10, () -> {
            t.mc.options.renderDistance().set(8);
            t.holdLook = false;
            build();
        });
    }

    /** For {@link Playtest#loaded}: the server has to know how far it looks, or part of what is waited for never comes. */
    private Scene drawn(Scene scene) {
        return scene.at(-9, () -> t.mc.options.broadcastOptions());
    }

    private void end() {
        t.renderDistance(4);
        t.server(p -> {
            p.setNoGravity(false);
            return null;
        });
    }

    // How it looks.

    /** What one sees on entering each of those rooms, and then from inside. */
    private Scene look(String name, RoomKind... kinds) {
        Scene scene = drawn(scene(name));
        int tick = 30;
        for (RoomKind kind : kinds) {
            boolean stair = kind == RoomKind.ENTRANCE;
            scene.at(tick, () -> stand(find(kind), 0, stair ? RISE : 0, -9, 0, 5));
            scene.until(tick + 22, "it is drawn: " + kind, 800, t::loaded).at(tick + 22, () -> t.shot(kind.name().toLowerCase() + "-in"));
            scene.at(tick + 25, () -> {
                switch (kind) {
                    case JETS, PIT -> stand(find(kind), 3, 0, -6, 12, 15);
                    case HALL -> stand(find(kind), 9, 0, 14, 140, 0);
                    case ENTRANCE -> stand(find(kind), 6, RISE, -6, 60, 30);
                    case STAIRS -> stand(find(kind), 6, 0, -6, 60, 35);
                    case CHAPEL, CRUCIBLE -> stand(find(kind), 6, 0, 3, 130, 5); // Between two pillars.
                    case VESTIBULE -> stand(find(kind), 0, 0, 8, 180, 0); // From the great door, between the four smiths.
                    default -> stand(find(kind), 6, 0, 6, 135, 5);
                }
            });
            scene.until(tick + 40, "and from inside: " + kind, 800, t::loaded).at(tick + 40, () -> t.shot(kind.name().toLowerCase() + "-out"));
            tick += 45;
        }
        return scene.at(tick, this::end);
    }

    /** On the ground of the test world; what is under it falls out of the bottom of the world. */
    private Scene surface() {
        int away = 200;
        return scene("foundry-surface").at(0, () -> t.server(p -> {
            Room entrance = gated(new Room(RoomKind.ENTRANCE, false, 0, 0, Side.NORTH, Set.of(Side.SOUTH), 0, 11), RISE);
            BlockPos ground = BlockPos.containing(t.x - away, t.y, t.z);
            p.teleportTo(p.serverLevel(), ground.getX(), t.y + 70, ground.getZ(), 0, 0);
            RoomBuilder.buildAll(p.serverLevel(), List.of(entrance), ground.below(RISE), dressing);
            gate = entrance.in();
            return null;
        })).at(5, () -> outside(away, 45, 0, -10)).at(110, () -> t.shot("day-far"))
                .at(111, () -> outside(away, 26, 14, -20)).at(135, () -> t.shot("day-near"))
                .at(136, () -> outside(away, 14, 0, -8)).at(155, () -> t.shot("gate"))
                .at(156, () -> {
                    t.server(p -> {
                        p.serverLevel().setDayTime(18000);
                        return null;
                    });
                    outside(away, 45, -20, -12);
                }).at(180, () -> t.shot("night-far"))
                .at(181, () -> outside(away, 24, -8, -20)).at(205, () -> t.shot("night-near")).at(206, this::end);
    }

    private Side gate = Side.NORTH;

    private void outside(int away, double far, double aside, float pitch) {
        Side right = gate.turn(1);
        double dx = gate.dx * far + right.dx * aside;
        double dz = gate.dz * far + right.dz * aside;
        t.pitch = pitch;
        t.server(p -> {
            p.teleportTo(p.serverLevel(), Math.floor(t.x - away) + 0.5 + dx, t.y, Math.floor(t.z) + 0.5 + dz,
                    (float) Math.toDegrees(Math.atan2(dx, -dz)), pitch);
            return null;
        });
    }

    /** More of the same kinds, drawn from other seeds, one beside the other. */
    private Scene others(String name, int place, int each, RoomKind... kinds) {
        List<Room> drawn = new ArrayList<>();
        for (int i = 0; i < kinds.length; i++) {
            for (int n = 0; n < each; n++) {
                Set<Side> exits = kinds[i].straight() || kinds[i] == RoomKind.STAIRS ? Set.of(Side.SOUTH) : Set.of();
                drawn.add(new Room(kinds[i], false, i * 2, n * 3, Side.NORTH, exits, kinds[i] == RoomKind.STAIRS ? Room.DROP : 0,
                        100 + 37 * n));
            }
        }
        Scene scene = scene(name).at(0, () -> {
            aside = origin.offset(-20 * place, 100, 400);
            t.mc.options.renderDistance().set(5);
            t.server(p -> {
                p.teleportTo(p.serverLevel(), aside.getX(), aside.getY() + 50, aside.getZ(), 0, 0);
                p.setNoGravity(true);
                RoomBuilder.buildAll(p.serverLevel(), drawn, aside, NOBODY);
                return null;
            });
            t.player().setNoGravity(true); // Or they fall on their side until all of it is built, and it counts.
        });
        int tick = 60;
        for (Room room : drawn) {
            scene.at(tick, () -> {
                BlockPos home = origin;
                origin = aside;
                stand(room, 0, 0, -8, 0, 8);
                origin = home;
            }).at(tick + 36, () -> t.shot(room.kind().name().toLowerCase() + room.cz() / 3));
            tick += 38;
        }
        return scene.at(tick, this::end);
    }

    private static final RoomBuilder.Dressing NOBODY = new RoomBuilder.Dressing() {
        @Override
        public void trap(ServerLevelAccessor level, BlockPos pos, TrapPlan plan, @Nullable Arena arena) {
        }

        @Override
        public void stele(ServerLevelAccessor level, BlockPos pos, Direction facing, String text) {
        }
    };
    private BlockPos aside;
    /** Everything that has hurt the player since the fire began to warn. The server writes it. */
    private final List<String> burns = new CopyOnWriteArrayList<>();
    private int count;

    private BlockState state(BlockPos pos) {
        return t.server(p -> p.serverLevel().getBlockState(pos));
    }

    private int count(BoundingBox box, Predicate<BlockState> what) {
        return t.server(p -> (int) BlockPos.betweenClosedStream(box).filter(b -> what.test(p.serverLevel().getBlockState(b))).count());
    }

    private BoundingBox around(Room room) {
        Rooms.Box b = Rooms.box(room);
        return new BoundingBox(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())
                .moved(origin.getX(), origin.getY(), origin.getZ());
    }

    private Options keys() {
        return t.mc.options;
    }

    private FoundryDoorEntity door() {
        BlockPos heart = heart();
        return t.server(p -> (FoundryDoorEntity) p.serverLevel().getBlockEntity(heart));
    }

    private BlockPos heart() {
        int[] at = Rooms.doorHeart(find(RoomKind.HALL));
        return origin.offset(at[0], at[1], at[2]);
    }

    // Who lives there.

    /** What the rooms ask of the parts that place enemies and stones. */
    private Scene dwellers() {
        return scene("foundry-dwellers").at(0, () -> {
            Set<String> known = Set.of("cinderling", "slag_sentinel", "lantern_wraith", "stalker", "gorm");
            t.check("somebody waits in most rooms", traps.size() >= 7, traps.size());
            t.check("all of them are known", traps.stream().flatMap(trap -> trap.plan().groups().stream())
                    .allMatch(g -> known.contains(g.kind().replace("doomforge:", "")) && g.count() > 0), "");
            t.check("they have room to come out", t.server(p -> traps.stream().allMatch(trap ->
                    p.serverLevel().getBlockState(trap.pos()).isAir() && p.serverLevel().getBlockState(trap.pos().above()).isAir()
                            && p.serverLevel().getBlockState(trap.pos().below()).isSolid())), "");
            List<Trap> halls = traps.stream().filter(trap -> trap.arena() != null).toList();
            t.check("one guardian", halls.size() == 1 && halls.get(0).plan().groups().get(0).kind().equals("doomforge:gorm"), halls.size());
            Arena arena = halls.get(0).arena();
            t.check("the trap is where he stands", arena.trap().equals(halls.get(0).pos()) && arena.centre().equals(arena.trap()), arena);
            t.check("his hall is wide enough", arena.radius() >= 14, arena.radius());
            t.check("six pillars stand", arena.pillars().size() == 6 && t.server(p -> arena.pillars().stream()
                    .allMatch(foot -> p.serverLevel().getBlockState(foot).isSolid()
                            && p.serverLevel().getBlockState(foot.above(9)).isSolid())), arena.pillars());
            BlockPos out = arena.entrance();
            t.check("the entrance is a place to stand, outside", state(out).isAir() && state(out.above()).isAir()
                    && state(out.below()).isSolid() && !around(find(RoomKind.HALL)).isInside(out), out);
            t.check("three stones tell the story", stones.stream().map(Stone::text).sorted().toList()
                    .equals(List.of("foundry_1", "foundry_2", "foundry_3")), stones);
            t.check("each looks at whoever reads it", stones.stream().allMatch(stone ->
                    state(stone.pos().relative(stone.facing())).isAir()), "");
            t.check("the forge is cold", state(BlockPos.containing(at(find(RoomKind.CHAPEL), 0, 1, 0))).is(ProgressRegistry.FORGE.get()), "");
        }).at(1, this::end);
    }

    // Fire.

    private long clock() {
        return t.server(p -> p.serverLevel().getGameTime());
    }

    /** The first line of fire of the corridor, in the middle of the way. */
    private void onFire(double back) {
        stand(find(RoomKind.JETS), 0, 0, -3 - back, 0, 10);
    }

    private int beat(Room room) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at(room, -5, -1, -3)), BlockPos.containing(at(room, 5, 1, -3)))) {
            BlockState state = state(pos.immutable());
            boolean mine = state.is(FoundryBlocks.FIRE_JET.get()) && (state.getValue(FireJetBlock.FACING)
                    != Direction.UP || pos.immutable().equals(BlockPos.containing(at(room, 0, -1, -3))));
            if (mine) {
                return state.getValue(FireJetBlock.BEAT);
            }
        }
        throw new IllegalStateException("no fire");
    }

    /** Nothing hurts a player in his first 60 ticks in a world. */
    private static final int READY = 70;
    private int waited;
    private int beat;

    /** Does that once the fire of the first line is so many ticks into its warning. */
    private Scene onWarning(Scene scene, int into, Runnable then) {
        return scene.at(READY, () -> {
            waited = 0;
            beat = beat(find(RoomKind.JETS));
        }).during(READY + 1, READY + 1 + 2 * JetCycle.PERIOD, () -> {
            long phase = Math.floorMod(clock() - (long) beat * JetCycle.PERIOD / JetCycle.BEATS, (long) JetCycle.PERIOD);
            // The two clocks do not step together: one tick alone may be missed.
            boolean now = phase >= into && phase < into + 3;
            if (waited == 0 && now) {
                then.run();
            }
            waited += waited > 0 || now ? 1 : 0;
        });
    }

    private Scene jets() {
        Scene scene = onWarning(scene("foundry-jets").at(0, () -> onFire(0)), 2, () -> t.server(p -> {
            p.setHealth(20); // The bursts before this one have burnt too.
            burns.clear();
            return null;
        }));
        for (int tick = READY + 2; tick <= READY + 1 + 2 * JetCycle.PERIOD; tick++) {
            scene.at(tick, () -> {
                if (waited == 0) {
                    return;
                }
                if (waited == 10) {
                    t.shot("warning");
                }
                if (waited == JetCycle.WARNING - 6) {
                    t.check("the warning does no harm", t.health(t.player()) == 20, t.health(t.player()));
                }
                if (waited == JetCycle.WARNING + 4) {
                    t.shot("burst");
                }
                if (waited == JetCycle.WARNING + JetCycle.BURST + 2) {
                    List<String> once = List.of("doomforge.fire_jet " + FoundryConfig.jetDamage());
                    t.check("one burst hurts once", burns.equals(once), burns);
                    t.check("and leaves nobody burning", !t.server(p -> p.isOnFire()), "");
                }
            });
        }
        return scene.at(READY + 3 + 2 * JetCycle.PERIOD, () -> {
            t.check("the round came", waited > JetCycle.WARNING + JetCycle.BURST, waited);
            end();
        });
    }

    /** Through the fire while it burns, with a dash and nothing else. */
    private Scene jetsDash() {
        Scene scene = onWarning(scene("foundry-jets-dash").at(0, () -> onFire(2.4)), JetCycle.WARNING + 4, () -> {
            t.server(p -> {
                p.setHealth(20);
                return null;
            });
            t.press(keys().keyUp);
            t.tap(MobilityKeys.DASH);
        });
        return scene.during(READY + 2, READY + 1 + 2 * JetCycle.PERIOD, () -> {
            if (waited == 3) {
                t.shot("through");
            }
            if (waited == 9) {
                t.release(keys().keyUp);
                Vec3 line = at(find(RoomKind.JETS), 0, 0, -3);
                Side to = find(RoomKind.JETS).ahead();
                double past = (t.player().getX() - line.x) * to.dx + (t.player().getZ() - line.z) * to.dz;
                t.check("the dash got to the other side", past > 0.5, past);
                t.check("without a burn", t.health(t.player()) == 20, t.health(t.player()));
            }
        }).at(READY + 2 + 2 * JetCycle.PERIOD, () -> {
            t.check("the round came", waited > 9, waited);
            end();
        });
    }

    // The hole.

    private List<Vec3> leaps = List.of();
    private int next;

    /** From edge to edge running and jumping, as anybody could: no double jump, no dash. */
    private Scene pit() {
        return scene("foundry-pit").at(0, () -> {
            stand(find(RoomKind.PIT), 0, 0, -8, 0, 20);
            t.knowOnly();
            leaps = Rooms.leaps(find(RoomKind.PIT)).stream()
                    .map(at -> Vec3.atBottomCenterOf(origin.offset(at[0], at[1], at[2]))).toList();
            next = 0;
        }).during(30, 330, () -> {
            if (next >= leaps.size()) {
                t.release(keys().keyUp);
                return;
            }
            Vec3 goal = leaps.get(next);
            var player = t.player();
            double dx = goal.x - player.getX();
            double dz = goal.z - player.getZ();
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            player.setYRot(yaw);
            player.setXRot(25);
            t.press(keys().keyUp);
            KeyHold.sprint(t, true);
            Vec3 ahead = player.position().add(new Vec3(dx, 0, dz).normalize().scale(0.45));
            boolean edge = player.level().getBlockState(BlockPos.containing(ahead.x, player.getY() - 0.5, ahead.z)).isAir();
            if (player.onGround() && Math.hypot(dx, dz) < 1.1 && Math.abs(player.getY() - goal.y) < 0.6) {
                next++;
                count = 0;
                if (next % 2 == 1) {
                    t.shot("pad" + next);
                }
            } else if (player.onGround() && edge) {
                t.tap(keys().keyJump);
            }
        }).at(331, () -> {
            KeyHold.sprint(t, false);
            t.release(keys().keyUp);
            t.check("it is crossed with plain jumps", next >= leaps.size(), next + " of " + leaps.size() + " at " + t.player().position());
            end();
        });
    }

    /** The key that runs is held, not pressed again every tick. */
    private static final class KeyHold {
        static void sprint(Playtest t, boolean down) {
            KeyMapping.set(t.mc.options.keySprint.getKey(), down);
        }
    }

    // The door and what opens it.

    /** With the best pickaxe of all and with powder. */
    private Scene shell() {
        return scene("foundry-shell").at(0, () -> {
            t.give(0, new ItemStack(Items.NETHERITE_PICKAXE));
            stand(find(RoomKind.VESTIBULE), 0, 0, 8.2, 0, 5);
            count = count(around(find(RoomKind.HALL)), s -> s.is(FoundryBlocks.PLATE.get()) && s.getValue(PlateBlock.SEALED));
            t.check("the hall has a skin", count > 3000, count);
        }).at(20, () -> t.shot("closed")).during(22, 80, () -> t.press(keys().keyAttack)).at(81, () -> {
            t.release(keys().keyAttack);
            t.check("the door does not break", door() != null && count(around(find(RoomKind.HALL)),
                    s -> s.getBlock() instanceof FoundryDoorBlock) == 30, "");
            t.shot("struck");
            t.server(p -> {
                p.setInvulnerable(true);
                Vec3 at = at(find(RoomKind.VESTIBULE), 0, 1, 9);
                p.serverLevel().explode(null, at.x, at.y, at.z, 6, Level.ExplosionInteraction.TNT);
                Vec3 in = at(find(RoomKind.HALL), 0, 1, -5);
                p.serverLevel().explode(null, in.x, in.y, in.z, 8, Level.ExplosionInteraction.TNT);
                p.setInvulnerable(false);
                return null;
            });
        }).at(84, () -> {
            int left = count(around(find(RoomKind.HALL)), s -> s.is(FoundryBlocks.PLATE.get()) && s.getValue(PlateBlock.SEALED));
            t.check("powder does nothing to it", left == count, left + " of " + count);
            t.check("nor to the door", count(around(find(RoomKind.HALL)), s -> s.getBlock() instanceof FoundryDoorBlock) == 30, "");
            t.server(p -> {
                RoomBuilder.buildAll(p.serverLevel(), rooms, origin, NOBODY);
                return null;
            });
            end();
        });
    }

    private List<Room> fires() {
        return rooms.stream().filter(r -> r.kind() == RoomKind.CRUCIBLE).toList();
    }

    private BlockPos crucible(int index) {
        return BlockPos.containing(at(fires().get(index), 0, 1, 0));
    }

    private int cold(int index) {
        return count(around(fires().get(index)), s -> s.is(FoundryBlocks.LAMP.get()) && !s.getValue(LampBlock.LIT));
    }

    /** Both fires, with the hands, and what the door does after each. */
    private Scene crucibles() {
        return drawn(scene("foundry-crucibles")).at(0, () -> stand(fires().get(0), 0, 0, -8, 0, 5)).until(24, "it is drawn", 800, t::loaded)
                .at(24, () -> t.shot("cold"))
                .at(25, () -> stand(fires().get(0), 0, 0, -2.7, 0, 5)).at(33, () -> t.shot("near")).at(34, () -> {
                    t.check("all its lamps are out", cold(0) > 20, cold(0));
                    t.press(keys().keyUse);
                }).at(35, () -> t.release(keys().keyUse)).at(38, () -> t.shot("lit")).at(45, () -> stand(fires().get(0), 0, 0, -8, 0, 0))
                .at(70, () -> {
                    t.shot("burning");
                    t.check("it burns", state(crucible(0)).getValue(CrucibleBlock.LIT), "");
                    t.check("every lamp woke", cold(0) == 0, cold(0));
                    t.check("one is missing", door().missing() == 1 && !door().isOpen(), door().missing());
                    stand(find(RoomKind.VESTIBULE), 0, 0, 4, 0, -5);
                }).at(93, () -> t.mc.options.hideGui = true) // What is told of it on the screen covers the seal.
                .at(95, () -> t.shot("one-seal")).at(96, () -> t.mc.options.hideGui = false).at(96, () -> stand(find(RoomKind.VESTIBULE), 0, 0, 8, 0, 0))
                .at(102, () -> t.press(keys().keyUse)).at(103, () -> t.release(keys().keyUse)).at(108, () -> {
                    t.shot("touched");
                    t.check("one seal does not open it", !door().isOpen(), "");
                    String again = t.server(p -> {
                        CompoundTag tag = door(p.serverLevel().getBlockEntity(heart())).saveWithFullMetadata(p.registryAccess());
                        return ((FoundryDoorEntity) BlockEntity.loadStatic(heart(), p.serverLevel().getBlockState(heart()), tag,
                                p.registryAccess())).missing() + "";
                    });
                    t.check("what it knows is saved", again.equals("1"), again);
                    stand(fires().get(1), 0, 0, -2.7, 0, 5);
                }).at(130, () -> t.press(keys().keyUse)).at(131, () -> t.release(keys().keyUse)).at(133, () -> {
                    t.check("the second one opens it", door().isOpen(), "");
                    stand(find(RoomKind.VESTIBULE), 0, 0, 2, 0, -5);
                }).at(152, () -> t.shot("whole")).at(190, () -> t.shot("rising")).at(210, () -> t.shot("higher"))
                .at(245, () -> {
                    t.shot("open");
                    t.check("the way is free", count(around(find(RoomKind.HALL)), s -> s.getBlock() instanceof FoundryDoorBlock) == 1, "");
                    t.press(keys().keyUp);
                }).at(300, () -> {
                    t.release(keys().keyUp);
                    t.check("one walks in", around(find(RoomKind.HALL)).isInside(t.player().blockPosition()), t.player().position());
                    t.shot("in");
                }).at(303, this::end);
    }

    private static FoundryDoorEntity door(BlockEntity entity) {
        return (FoundryDoorEntity) entity;
    }

    /** Somebody got in by other means and touches the closed door. */
    private Scene inside() {
        return scene("foundry-inside").at(0, () -> {
            t.server(p -> {
                // Without its memory.
                p.serverLevel().setBlockAndUpdate(heart(), Blocks.AIR.defaultBlockState());
                RoomBuilder.buildAll(p.serverLevel(), rooms, origin, NOBODY);
                return null;
            });
            stand(find(RoomKind.HALL), 0, 0, -8.4, 180, 5);
        }).at(24, () -> {
            t.shot("closed");
            t.check("closed again", !door().isOpen(), "");
            t.press(keys().keyUse);
        }).at(25, () -> t.release(keys().keyUse)).at(28, () -> {
            t.check("it opens from inside", door().isOpen(), "");
            end();
        });
    }

    /** The guardian is of another part: here his death is told by the command. */
    private Scene release() {
        return scene("foundry-release").at(0, () -> {
            stand(find(RoomKind.HALL), 0, 0, -4, 0, 0);
            t.server(p -> {
                p.serverLevel().setBlockAndUpdate(heart(), Blocks.AIR.defaultBlockState());
                RoomBuilder.buildAll(p.serverLevel(), rooms, origin, NOBODY);
                p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack().withLevel(p.serverLevel())
                        .withPosition(at(find(RoomKind.HALL), 0, 1, 7)), "doomforge debug foundry release");
                return null;
            });
        // A piece on each tick of the server, which may be slower than this clock.
        }).until(60, "its walls give in", 200, () -> t.mc.player.tickCount % 10 == 0 && 0 == count(around(find(RoomKind.HALL)),
                s -> s.is(FoundryBlocks.PLATE.get()) && s.getValue(PlateBlock.SEALED))).at(60, () -> {
            t.check("and the door is open", door().isOpen(), "");
            end();
        });
    }

    // What is worth the trip.

    private Scene loot() {
        return scene("foundry-loot").at(0, () -> {
            for (String name : List.of("stores", "armoury", "treasure")) {
                Map<String, Integer> found = t.server(p -> {
                    LootTable table = p.server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                            ResourceLocation.fromNamespaceAndPath("doomforge", "chests/foundry_" + name)));
                    Map<String, Integer> all = new TreeMap<>();
                    for (int i = 0; i < 200; i++) {
                        List<ItemStack> chest = table.getRandomItems(new LootParams.Builder(p.serverLevel())
                                .withParameter(LootContextParams.ORIGIN, p.position()).create(LootContextParamSets.CHEST));
                        for (ItemStack stack : chest) {
                            String what = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()
                                    + (stack.has(ProgressRegistry.TEMPER.get()) ? " as " + stack.getHoverName().getString() : "");
                            all.merge(what, stack.getCount(), Integer::sum);
                        }
                    }
                    return all;
                });
                t.check(name + " has vesperite", found.keySet().stream().anyMatch(k -> k.contains("vesperite")), found);
            }
            t.check("the chests are bound", t.server(p -> BlockPos.betweenClosedStream(around(find(RoomKind.TREASURE)))
                    .filter(b -> p.serverLevel().getBlockState(b).is(Blocks.CHEST))
                    .allMatch(b -> p.serverLevel().getBlockEntity(b) instanceof ChestBlockEntity c
                            && c.getLootTable() != null)), "");
            end();
        }).at(1, () -> { });
    }
}
