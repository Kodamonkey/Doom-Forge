package dev.doomforge.playtest;

import dev.doomforge.path.PathGuide;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.rival.Arena;
import dev.doomforge.ruin.EmberTrapEntity;
import dev.doomforge.ruin.EmberTraps;
import dev.doomforge.ruin.RuinPiece;
import dev.doomforge.ruin.RuinRegistry;
import dev.doomforge.ruin.RuinStructure;
import dev.doomforge.ruin.RuinSurvey;
import dev.doomforge.ruin.StoneKnightBlock;
import dev.doomforge.ruin.Steles;
import dev.doomforge.ruin.client.SteleScreen;
import dev.doomforge.ruin.core.Cell;
import dev.doomforge.ruin.core.Canvas;
import dev.doomforge.ruin.core.Mark;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.RuinPlan;
import dev.doomforge.ruin.core.Spot;
import dev.doomforge.ruin.core.TrapClock.Phase;
import dev.doomforge.ruin.core.TrapPlan;
import dev.doomforge.ruin.foundry.FoundryBlocks;
import dev.doomforge.ruin.foundry.FoundryDoorBlock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Structures and the blocks that wake them. */
final class RuinScenes {
    private static final String NOBODY = "doomforge:not_in_the_game";
    private final Playtest t;

    RuinScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(blocks(), reading(), wakes(), sleeps(), guardian(), drowned()));
        for (RuinKind kind : List.of(RuinKind.FALLEN_FORGE, RuinKind.FALLEN_BASTION, RuinKind.VEILED_TOWER)) {
            all.add(built(kind));
        }
        all.add(survey());
        for (RuinKind kind : RuinKind.values()) {
            for (int i = 0; i < 2; i++) {
                all.add(land(kind, i));
            }
        }
        all.add(guided());
        all.add(neighbours());
        all.add(foundries());
        return Scene.tagged("mundo", "c0", all);
    }

    /** Where the ground does not come up to a ruin, and what is there. */
    private final List<String> stepped = new java.util.ArrayList<>();

    // ---- What the scenes share

    private BlockPos at(int left, int up, int ahead) {
        return BlockPos.containing(t.x + left, t.y + up, t.z + ahead);
    }

    private void change(Consumer<ServerLevel> change) {
        t.server(p -> {
            change.accept(p.serverLevel());
            return null;
        });
    }

    private void trap(BlockPos pos, TrapPlan plan, Arena arena) {
        change(level -> EmberTraps.place(level, pos, plan, arena));
    }

    private Phase phase(BlockPos pos) {
        return t.server(p -> p.serverLevel().getBlockEntity(pos) instanceof EmberTrapEntity trap ? trap.phase() : null);
    }

    private List<Monster> awake(BlockPos pos) {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(Monster.class, new AABB(pos).inflate(16), LivingEntity::isAlive));
    }

    private void move(double left, double ahead) {
        t.server(p -> {
            p.teleportTo(t.x + left, t.y, t.z + ahead);
            return null;
        });
    }

    private static Vec3 middle(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos);
    }

    // ---- Blocks

    private Scene blocks() {
        return new Scene("ruin-blocks").at(-11, () -> change(level -> {
            level.setBlockAndUpdate(at(4, 0, 4), RuinRegistry.DARK_IRON.get().defaultBlockState());
            level.setBlockAndUpdate(at(4, 1, 4), RuinRegistry.EMBER_RUNES.get().defaultBlockState());
            level.setBlockAndUpdate(at(4, 2, 4), RuinRegistry.VEILED_RUNES.get().defaultBlockState());
            level.setBlockAndUpdate(at(-4, 0, 4), RuinRegistry.ASH_BLOCK.get().defaultBlockState());
            for (int y = 1; y < 3; y++) {
                level.setBlockAndUpdate(at(-4, y, 4), RuinRegistry.ASH_ROOT.get().defaultBlockState());
            }
            level.setBlockAndUpdate(at(-3, 2, 4), RuinRegistry.ASH_ROOT.get().defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            Steles.place(level, at(2, 0, 4), Direction.NORTH, "forge_1");
            level.setBlockAndUpdate(at(-1, 0, 3), RuinRegistry.BRAZIER.get().defaultBlockState());
            for (int i = 0; i < 2; i++) {
                BlockState knight = RuinRegistry.STONE_KNIGHT.get().defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, i == 0 ? Direction.NORTH : Direction.EAST)
                        .setValue(StoneKnightBlock.BROKEN, i == 1);
                level.setBlock(at(-2 * i, 0, 4), knight, 18);
                level.setBlock(at(-2 * i, 1, 4), knight.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 18);
            }
            BlockState veil = RuinRegistry.ASH_VEIL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
            for (int x = -4; x <= 4; x++) {
                for (int y = 0; y < 5; y++) {
                    level.setBlockAndUpdate(at(x, y, 6), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
                for (int y = x % 3 == 0 ? 2 : 3; y < 5; y++) {
                    level.setBlockAndUpdate(at(x, y, 5), veil);
                }
            }
            EmberTraps.place(level, at(3, 0, 2), TrapPlan.of(1), null);
            EmberTraps.place(level, at(-3, -1, 2), TrapPlan.of(1), null);
        })).at(0, () -> t.watch(new Vec3(t.x, t.y + 2.2, t.z - 2.6), new Vec3(t.x, t.y + 1, t.z + 4))).shots(t, 10)
                .at(12, () -> t.watch(new Vec3(t.x + 1.3, t.y + 1.7, t.z + 1.9), new Vec3(t.x + 1.3, t.y + 1, t.z + 4))).shots(t, 20)
                .at(22, () -> t.watch(new Vec3(t.x - 0.4, t.y + 1.9, t.z + 2.2), new Vec3(t.x - 1.4, t.y + 1, t.z + 4))).shots(t, 30)
                .at(32, () -> t.watch(new Vec3(t.x - 2.4, t.y + 2, t.z + 7 - 5.6), new Vec3(t.x - 3.2, t.y, t.z + 3.2))).shots(t, 40)
                .at(42, () -> {
                    change(level -> level.setDayTime(18000));
                    t.watch(new Vec3(t.x, t.y + 2.2, t.z - 2.6), new Vec3(t.x, t.y + 1, t.z + 4));
                }).shots(t, 60)
                .at(62, () -> t.watch(new Vec3(t.x + 2.6, t.y + 1.8, t.z + 0.3), new Vec3(t.x + 2.6, t.y, t.z + 3.4))).shots(t, 70)
                .at(72, () -> t.check("nobody holds an ember trap", RuinRegistry.EMBER_TRAP.get().asItem() == net.minecraft.world.item.Items.AIR, ""));
    }

    private Scene reading() {
        return new Scene("ruin-stele").at(-11, () -> {
            t.pitch = 8;
            change(level -> Steles.place(level, at(0, 0, 2), Direction.NORTH, "forge_3"));
        }).shots(t, 0).at(2, () -> t.tap(t.mc.options.keyUse)).at(6, () ->
                t.check("a click opens its words", t.mc.screen instanceof SteleScreen
                        && t.mc.screen.getTitle().getString().contains("ember"), t.mc.screen == null ? null : t.mc.screen.getTitle().getString()))
                .shots(t, 10, 22, 70).until(72, "its picture", 200, () -> t.takenAt("t70") >= 0)
                .at(72, () -> t.mc.getWindow().setWindowed(1280, 720)) // Minecraft gives a smaller one no size 3.
                .at(76, () -> t.interfaceScale(3)).at(80, () -> t.shot("large")).until(82, "the large one", 200, () -> t.takenAt("large") >= 0)
                .at(82, () -> t.mc.getWindow().setWindowed(854, 480)).at(86, () -> t.interfaceScale(1)).at(90, () -> t.shot("small"))
                .until(92, "the small one", 200, () -> t.takenAt("small") >= 0).at(92, () -> t.interfaceScale(2)).at(94, () -> t.mc.screen.keyPressed(87, 0, 0))
                .at(98, () -> {
                    t.check("any key goes back to the world", t.mc.screen == null, t.mc.screen);
                    int most = 0;
                    for (String text : Steles.TEXTS) {
                        String key = "stele.doomforge." + text;
                        String words = net.minecraft.network.chat.Component.translatable(key).getString();
                        most = Math.max(most, words.equals(key) ? 99 : t.mc.font.split(net.minecraft.network.chat.Component.literal(words), 188).size());
                    }
                    t.check("every stele has words, and they fit", most <= 9, most + " lines");
                });
    }

    // ---- What sleeps in the embers

    private Scene wakes() {
        BlockPos[] trap = new BlockPos[1];
        return new Scene("ruin-trap-wakes").at(-11, () -> {
            trap[0] = at(0, 0, 8);
            trap(trap[0], TrapPlan.of(7, new TrapPlan.Group("minecraft:husk", 2), new TrapPlan.Group(NOBODY, 3),
                    new TrapPlan.Group("minecraft:skeleton", 1)), null);
        }).shots(t, 20).at(21, () -> t.check("too far away it waits", phase(trap[0]) == Phase.ARMED, phase(trap[0])))
                .at(22, () -> move(0, 2)).at(30, () -> {
                    t.check("close by it smokes", phase(trap[0]) == Phase.RISING, phase(trap[0]));
                    t.check("and nobody is out yet", awake(trap[0]).isEmpty(), awake(trap[0]).size());
                }).shots(t, 32, 40).at(56, () -> {
                    List<Monster> out = awake(trap[0]);
                    double nearest = out.stream().mapToDouble(m -> m.distanceTo(t.player())).min().orElse(0);
                    t.check("then all who exist come out", out.size() == 3, out.size());
                    t.check("not on top of anybody", nearest > 2, nearest);
                    t.check("they come for whoever woke them", out.stream().allMatch(m -> m.getTarget() != null), "");
                    t.check("and they do not vanish", out.stream().allMatch(Monster::isPersistenceRequired), "");
                    t.check("it is spent", phase(trap[0]) == Phase.SPENT, phase(trap[0]));
                }).shots(t, 57).at(60, () -> change(level -> awake(trap[0]).forEach(Entity::discard)))
                .at(110, () -> t.check("only once", awake(trap[0]).isEmpty(), awake(trap[0]).size())).shots(t, 112);
    }

    private Scene sleeps() {
        BlockPos[] trap = new BlockPos[1];
        TrapPlan plan = TrapPlan.of(8, new TrapPlan.Group("minecraft:husk", 1));
        return new Scene("ruin-trap-sleeps").at(-11, () -> {
            trap[0] = at(0, 0, 4);
            trap(trap[0], TrapPlan.of(8, new TrapPlan.Group(NOBODY, 2)), null);
        }).at(20, () -> {
            t.check("with nobody it knows, it waits for them to exist", phase(trap[0]) == Phase.ARMED, phase(trap[0]));
            t.server(p -> p.setGameMode(GameType.CREATIVE));
            trap(trap[0], plan, null);
        }).at(40, () -> {
            t.check("not for somebody who only looks around", phase(trap[0]) == Phase.ARMED, phase(trap[0]));
            t.server(p -> {
                p.getServer().setDifficulty(Difficulty.PEACEFUL, true);
                return p.setGameMode(GameType.SURVIVAL);
            });
        }).at(60, () -> {
            t.check("not in Peaceful", phase(trap[0]) == Phase.ARMED, phase(trap[0]));
            change(level -> {
                for (int x = -4; x <= 4; x++) {
                    for (int y = 0; y < 4; y++) {
                        level.setBlockAndUpdate(at(x, y, 2), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
                level.getServer().setDifficulty(Difficulty.NORMAL, true);
            });
        }).at(80, () -> {
            t.check("not through a wall", phase(trap[0]) == Phase.ARMED, phase(trap[0]));
            t.check("nothing kept in it is lost with the world", t.server(p -> {
                BlockEntity old = p.serverLevel().getBlockEntity(trap[0]);
                CompoundTag saved = old.saveWithFullMetadata(p.registryAccess());
                BlockEntity again = BlockEntity.loadStatic(trap[0], old.getBlockState(), saved, p.registryAccess());
                saved.putString("phase", "not a phase");
                saved.putString("plan", "not a plan");
                BlockEntity bad = BlockEntity.loadStatic(trap[0], old.getBlockState(), saved, p.registryAccess());
                return again.saveWithFullMetadata(p.registryAccess()).equals(old.saveWithFullMetadata(p.registryAccess()))
                        && bad instanceof EmberTrapEntity b && b.phase() == Phase.ARMED;
            }), "");
            change(level -> level.setBlockAndUpdate(at(0, 1, 2), Blocks.AIR.defaultBlockState()));
        }).at(92, () -> t.check("but it does through a hole", phase(trap[0]) == Phase.RISING, phase(trap[0])));
    }

    /** Neither water nor lava washes away what sleeps there, nor what is left of the great door. */
    private Scene drowned() {
        BlockPos[] trap = new BlockPos[3];
        return new Scene("ruin-trap-drowned").at(-11, () -> {
            for (int i = 0; i < 3; i++) {
                trap[i] = at(i * 9 - 9, 0, 6);
            }
            for (int i = 0; i < 2; i++) {
                trap(trap[i], TrapPlan.of(1, new TrapPlan.Group("minecraft:husk", 1)), null);
            }
            change(level -> {
                level.setBlockAndUpdate(trap[2], FoundryBlocks.DOOR_HEART.get().defaultBlockState().setValue(FoundryDoorBlock.OPEN, true));
                level.setBlockAndUpdate(trap[0].above(), Blocks.WATER.defaultBlockState());
                level.setBlockAndUpdate(trap[1].west(), Blocks.LAVA.defaultBlockState());
                level.setBlockAndUpdate(trap[2].above(), Blocks.WATER.defaultBlockState());
            });
        }).at(40, () -> t.watch(new Vec3(t.x, t.y + 6, t.z - 3), new Vec3(t.x, t.y, t.z + 6))).shots(t, 45).at(50, () -> {
            for (int i = 0; i < 3; i++) {
                BlockPos pos = trap[i];
                Object there = t.server(p -> p.serverLevel().getBlockEntity(pos));
                t.check(i < 2 ? "the trap is still there" : "the door still knows its hall", there != null, there);
            }
            t.check("somebody still walks through the heap", t.server(p -> p.serverLevel().getBlockState(trap[0])
                    .getCollisionShape(p.serverLevel(), trap[0]).isEmpty()), "");
            change(level -> {
                for (BlockPos pos : BlockPos.betweenClosed(at(-20, 0, -4), at(20, 3, 16))) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            });
        });
    }

    private Scene guardian() {
        BlockPos[] trap = new BlockPos[1];
        StandIn[] who = new StandIn[2];
        Runnable far = () -> move(0, -45);
        Runnable near = () -> move(0, 0);
        return new Scene("ruin-trap-guardian").at(-11, () -> {
            trap[0] = at(0, -1, 9);
            trap(trap[0], TrapPlan.of(10, new TrapPlan.Group("doomforge_playtest:stand_in", 1)),
                    new Arena(trap[0], at(0, 0, 9), 8, at(0, 0, 0), List.of()));
        }).at(40, () -> {
            who[0] = out(trap[0]);
            t.check("the guardian comes out", who[0] != null, who[0]);
            t.check("in the middle of its arena", who[0] != null && who[0].arena != null && who[0].arena.trap().equals(trap[0]), "");
            t.check("the trap waits for it", phase(trap[0]) == Phase.OUT, phase(trap[0]));
        }).shots(t, 41).at(42, () -> change(level -> who[0].discard())).at(170, () ->
                t.check("lost, it does not come back in front of anybody", phase(trap[0]) == Phase.OUT, phase(trap[0])))
                .at(171, far).at(310, () -> t.check("once they leave the trap is ready again", phase(trap[0]) == Phase.ARMED, phase(trap[0])))
                .at(311, near).at(360, () -> {
                    who[1] = out(trap[0]);
                    t.check("and it is there again", who[1] != null && who[1] != who[0], who[1]);
                    t.check("only one", awake(trap[0]).size() == 1, awake(trap[0]).size());
                }).at(362, () -> change(level -> who[1].kill())).at(385, () ->
                        t.check("dead, it is over", phase(trap[0]) == Phase.SPENT, phase(trap[0])))
                .at(386, far).at(520, near).at(560, () ->
                        t.check("for ever", awake(trap[0]).isEmpty() && phase(trap[0]) == Phase.SPENT, phase(trap[0])));
    }

    private StandIn out(BlockPos trap) {
        return awake(trap).stream().filter(StandIn.class::isInstance).map(StandIn.class::cast).findFirst().orElse(null);
    }

    // ---- The ruins, on the flat world

    /** Where the way in of the ruin in the pictures is. */
    private Direction front;

    private Scene built(RuinKind kind) {
        String name = kind.name().toLowerCase(Locale.ROOT).replace('_', '-');
        BlockPos[] middle = new BlockPos[1];
        int away = 60;
        Scene scene = new Scene("ruin-built-" + name).at(-11, () -> {
            t.renderDistance(8);
            front = null;
            middle[0] = at(0, 0, away + 60 * kind.ordinal());
            t.travel(middle[0].getX(), t.y + 30, middle[0].getZ(), GameType.SPECTATOR);
        }).until(-6, "the land is there", 400, t::loaded).at(-5, () -> change(level -> {
            for (Monster m : level.getEntitiesOfClass(Monster.class, new AABB(middle[0]).inflate(60))) {
                m.discard();
            }
            put(level, new RuinPiece(kind, 11 + kind.ordinal(), 0, middle[0]));
        })).at(4, () -> { });
        pictures(scene, 5, kind, middle);
        return scene;
    }

    static void put(ServerLevel level, RuinPiece piece) {
        BoundingBox box = piece.getBoundingBox();
        ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4))
                .forEach(chunk -> piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                        level.random, new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                                chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ()), chunk, piece.at(new Spot(0, 0, 0))));
    }

    /** From above, from the way in, from inside, and at night. */
    private void pictures(Scene scene, int from, RuinKind kind, BlockPos[] middle) {
        double r = kind.reach();
        double up = kind == RuinKind.VEILED_TOWER ? 20 : 4;
        double[][] eyes = switch (kind) {
            case FALLEN_FORGE -> new double[][] {{18, 14, 20}, {-20, 9, -14}, {3, 1.7, 13}, {-2, 1.7, 4}};
            case FALLEN_BASTION -> new double[][] {{30, 24, 34}, {-38, 13, -20}, {2, 1.7, 30}, {7, 2.5, 11}};
            case VEILED_TOWER -> new double[][] {{34, 30, 34}, {-30, 8, 32}, {2, 1.7, 21}, {9, 38, 10}};
            case HEART_HOLLOW -> new double[][] {{18, 13, 20}, {-22, 6, 16}, {2, 1.7, 15}, {4, -1, 7}};
        };
        double[][] targets = switch (kind) {
            case FALLEN_FORGE -> new double[][] {{0, 2, 0}, {0, 3, 0}, {0, 2, 0}, {0, 1.5, -5}};
            case FALLEN_BASTION -> new double[][] {{0, 2, 0}, {0, 4, 0}, {0, 4, 14}, {-4, 2, -8}};
            case VEILED_TOWER -> new double[][] {{0, up, 0}, {0, 16, 0}, {0, 8, 0}, {-4, 34, -5}};
            case HEART_HOLLOW -> new double[][] {{0, 1, 0}, {0, 2, 0}, {0, 0, 0}, {0, -2, 0}};
        };
        int tick = from;
        for (int i = 0; i < eyes.length; i++) {
            int shot = i;
            scene.at(tick, () -> look(middle[0], eyes[shot], targets[shot])).until(tick + 3, "it is drawn", 400, t::loaded);
            tick += 14;
            scene.shots(t, tick - 1);
        }
        for (int i : new int[] {1, 3}) {
            scene.at(tick, () -> {
                change(level -> level.setDayTime(18000));
                look(middle[0], eyes[i], targets[i]);
            }).until(tick + 3, "it is drawn", 400, t::loaded);
            tick += 24;
            scene.shots(t, tick - 1);
        }
        if (kind == RuinKind.VEILED_TOWER || kind == RuinKind.FALLEN_BASTION) {
            // Inside, by day: up the shaft, and from its foot.
            double[][] in = kind == RuinKind.VEILED_TOWER ? new double[][] {{0, 1.7, 3, -3, 8, -4}, {0, 14, 0, 4, 9, 4}, {2, 24, 2, -3, 10, -3}}
                    : new double[][] {{0, 1.7, 12, 0, 1.5, 0}, {-r + 6, 12, 0, 0, 0, 0}};
            for (double[] v : in) {
                scene.at(tick, () -> {
                    change(level -> level.setDayTime(6000));
                    look(middle[0], v, new double[] {v[3], v[4], v[5]});
                }).until(tick + 3, "it is drawn", 400, t::loaded);
                tick += 20;
                scene.shots(t, tick - 1);
            }
        }
    }

    /** The eye and what it looks at are given as if the way in were to the south. */
    private void look(BlockPos middle, double[] eye, double[] at) {
        t.watch(clear(middle(middle).add(turned(eye)), eye[1]), middle(middle).add(turned(at)));
    }

    /** Above the trees, if the camera would stand among their leaves. The views from the ground stay on it. */
    private Vec3 clear(Vec3 eye, double height) {
        if (height < 5) {
            return eye;
        }
        return t.server(p -> {
            Vec3 at = eye;
            for (int i = 0; i < 12 && BlockPos.betweenClosedStream(AABB.ofSize(at, 5, 5, 5))
                    .anyMatch(b -> !p.serverLevel().getBlockState(b).isAir()); i++) {
                at = at.add(0, 2, 0);
            }
            return at;
        });
    }

    private Vec3 turned(double[] v) {
        return front == null ? new Vec3(v[0], v[1], v[2]) : new Vec3(v[0] * front.getStepZ() + v[2] * front.getStepX(), v[1],
                v[2] * front.getStepZ() - v[0] * front.getStepX());
    }

    /** The side of the way in, where the first stele is. */
    private static Direction way(RuinPlan plan) {
        Mark stele = plan.marks(Mark.Kind.STELE).getFirst();
        return Direction.getNearest(stele.x(), 0, stele.z());
    }

    // ---- In real landscapes: -Pterrain=<seed>

    private Scene survey() {
        return new Scene("ruin-survey").inTerrain().at(0, () -> {
            int seeds = 300;
            List<RuinSurvey.Found> found = t.server(p -> RuinSurvey.of(p.getServer(), seeds));
            t.check("three kinds of ruin everywhere", found.size() == 3, found.size());
            for (RuinSurvey.Found f : found) {
                boolean ok = f.kind() == RuinKind.FALLEN_FORGE ? f.worst() <= 750 && f.share(700) >= 0.99 : f.share(2000) >= 0.95;
                t.check("over " + seeds + " worlds they are near enough", ok, f);
            }
        });
    }

    /** The nearest ones, however far, that were really built there. */
    static List<RuinPiece> nearest(ServerLevel level, RuinKind kind, BlockPos from, int wanted) {
        List<RuinPiece> found = new ArrayList<>();
        for (StructureSet set : level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET)) {
            Holder<Structure> structure = set.structures().getFirst().structure();
            if (!(structure.value() instanceof RuinStructure ruin) || ruin.kind() != kind
                    || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) {
                continue;
            }
            List<ChunkPos> places = new ArrayList<>();
            for (int i = -12; i <= 12; i++) {
                for (int j = -12; j <= 12; j++) {
                    places.add(spread.getPotentialStructureChunk(level.getSeed(), (from.getX() >> 4) + i * spread.spacing(),
                            (from.getZ() >> 4) + j * spread.spacing()));
                }
            }
            places.sort(Comparator.comparingDouble(c -> c.getMiddleBlockPosition(0).distSqr(from.atY(0))));
            for (ChunkPos place : places) {
                ChunkAccess chunk = level.getChunk(place.x, place.z, ChunkStatus.STRUCTURE_STARTS);
                StructureStart start = level.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), ruin, chunk);
                if (start != null && start.isValid()) {
                    found.add((RuinPiece) start.getPieces().getFirst());
                    if (found.size() == wanted) {
                        return found;
                    }
                }
            }
        }
        return found;
    }

    private Scene land(RuinKind kind, int which) {
        String name = kind.name().toLowerCase(Locale.ROOT).replace('_', '-');
        BlockPos[] middle = new BlockPos[1];
        RuinPiece[] piece = new RuinPiece[1];
        Scene scene = new Scene("ruin-land-" + name + "-" + which).inTerrain().at(-11, () -> {
            List<RuinPiece> found = t.server(p -> nearest(p.serverLevel(), kind, p.serverLevel().getSharedSpawnPos(), which + 1));
            front = null;
            t.check("there is one", found.size() > which, found.size());
            piece[0] = found.get(which);
            middle[0] = piece[0].at(new Spot(0, 0, 0));
            t.travel(middle[0].getX(), middle[0].getY() + 40, middle[0].getZ(), GameType.SPECTATOR);
        }).until(-6, "the land is there", 2400, t::loaded).at(0, () -> {
            t.check("where", true, middle[0].toShortString() + " in " + t.server(p -> p.serverLevel().getBiome(middle[0]).getRegisteredName()));
            front = way(piece[0].plan());
            standing(piece[0].plan(), middle[0]);
        });
        pictures(scene, 5, kind, middle);
        return scene;
    }

    /** What a picture may hide: what it stands on, water in it, and steps in the ground at its edge. */
    private void standing(RuinPlan plan, BlockPos middle) {
        int[] bad = t.server(p -> {
            ServerLevel level = p.serverLevel();
            Canvas c = plan.canvas();
            int hanging = 0;
            int wet = 0;
            stepped.clear();
            int steps = 0;
            int edge = 0;
            for (int x = -c.reach(); x <= c.reach(); x++) {
                for (int z = -c.reach(); z <= c.reach(); z++) {
                    for (int y = c.low(); y <= c.high(); y++) {
                        wet += c.floored(x, z) && y == 0 || c.get(x, y, z) != Cell.NOTHING
                                ? level.getFluidState(middle.offset(x, y, z)).isEmpty() ? 0 : 1 : 0;
                    }
                    if (!c.floored(x, z)) {
                        continue;
                    }
                    BlockPos floor = middle.offset(x, -1, z);
                    for (int y = -2; y >= -6; y--) {
                        hanging += level.getBlockState(middle.offset(x, y, z)).getCollisionShape(level, floor).isEmpty() ? 1 : 0;
                    }
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        int ox = x + side.getStepX();
                        int oz = z + side.getStepZ();
                        boolean drawn = java.util.stream.IntStream.rangeClosed(-3, 4).anyMatch(y -> c.mat(ox, y, oz).solid());
                        if (!c.floored(ox, oz) && !drawn) {
                            BlockPos out = floor.relative(side);
                            boolean high = level.getBlockState(out.above(4)).isCollisionShapeFullBlock(level, out)
                                    && !level.getBlockState(out.above(4)).is(net.minecraft.tags.BlockTags.LOGS)
                                    && !level.getBlockState(out.above(4)).is(net.minecraft.tags.BlockTags.LEAVES)
                                    && !(level.getBlockState(out.above(4)).getBlock() instanceof net.minecraft.world.level.block.HugeMushroomBlock);
                            boolean low = level.getBlockState(out.below(3)).isAir();
                            steps += high || low ? 1 : 0;
                            if (high || low) {
                                stepped.add((ox + " " + oz + " ") + (high ? level.getBlockState(out.above(4)).getBlock() : "low"));
                            }
                            edge++;
                        }
                    }
                }
            }
            return new int[] {hanging, wet, steps, edge};
        });
        t.check("nothing under its floor is empty", bad[0] == 0, bad[0]);
        t.check("no water or lava in it", bad[1] == 0, bad[1]);
        // A cave of Minecraft may open right beside it, as next to the second tower of seed 42: 13 of 96, down to 15 blocks.
        t.check("the ground comes up to its edge", bad[2] * 7 <= bad[3],
                bad[2] + " of " + bad[3] + " places with a step of more than three blocks " + stepped);
        for (Mark mark : plan.marks()) {
            BlockPos at = middle.offset(mark.x(), mark.y(), mark.z());
            boolean there = t.server(p -> {
                BlockState state = p.serverLevel().getBlockState(at);
                return switch (mark.kind()) {
                    case FORGE -> state.is(ProgressRegistry.FORGE.get()) && !state.getValue(ForgeBlock.LIT);
                    case HEART -> state.is(dev.doomforge.murk.MurkBlocks.MURK_HEART.get());
                    case CHEST -> p.serverLevel().getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest
                            && chest.getLootTable() != null;
                    case STELE -> p.serverLevel().getBlockEntity(at) instanceof dev.doomforge.ruin.SteleEntity stele && stele.text().equals(mark.text());
                    case KNIGHT, BROKEN_KNIGHT -> state.is(RuinRegistry.STONE_KNIGHT.get());
                    case TRAP -> p.serverLevel().getBlockEntity(at) instanceof EmberTrapEntity;
                };
            });
            if (!there) {
                t.check("everything is in its place", false, mark);
            }
        }
    }

    /** The first hour of a new world: the ember says where, there it is, and lit it points to the next one. */
    private Scene guided() {
        BlockPos[] told = new BlockPos[2];
        BlockPos[] forge = new BlockPos[1];
        return new Scene("ruin-guided").inTerrain().at(-10, () -> t.give(0, new ItemStack(ProgressRegistry.GUIDE_EMBER.get())))
                .until(-9, "the land is there", 1200, t::loaded).at(0, () -> t.tap(t.mc.options.keyUse))
                .until(4, "the ember answers", 600, () -> t.server(p -> ProgressAttachments.of(p).lastSpark().isPresent())).at(4, () -> {
                    told[0] = t.server(p -> ProgressAttachments.of(p).lastSpark().map(GlobalPos::pos).orElse(null));
                    double far = told[0] == null ? -1 : Math.hypot(told[0].getX() - t.x, told[0].getZ() - t.z);
                    t.check("the ember knows of a forge", told[0] != null, told[0]);
                    t.check("and it is near", far >= 0 && far <= 750, far);
                }).shots(t, 14).at(20, () -> {
                    RuinPiece piece = t.server(p -> nearest(p.serverLevel(), RuinKind.FALLEN_FORGE, told[0], 1)).getFirst();
                    Mark mark = piece.plan().marks(Mark.Kind.FORGE).getFirst();
                    forge[0] = piece.at(new Spot(mark.x(), mark.y(), mark.z()));
                    double off = Math.max(Math.abs(forge[0].getX() - told[0].getX()), Math.abs(forge[0].getZ() - told[0].getZ()));
                    t.check("it is where it said", off <= 48, off);
                    // From where the spark lets go of them: does the smoke do the rest?
                    Vec3 way = middle(forge[0]).subtract(t.x, 0, t.z).multiply(1, 0, 1).normalize();
                    Vec3 eye = middle(forge[0]).subtract(way.scale(110)).add(0, 26, 0);
                    t.watch(eye, middle(forge[0]).add(0, 14, 0));
                }).until(24, "the land is there", 2400, t::loaded).shots(t, 120).at(121, () -> {
                    int side = t.server(p -> stand(p.serverLevel(), forge[0]));
                    Direction to = Direction.from2DDataValue(side);
                    BlockPos from = forge[0].relative(to, 2);
                    t.view(net.minecraft.client.CameraType.FIRST_PERSON);
                    t.server(p -> {
                        p.setGameMode(GameType.SURVIVAL);
                        p.teleportTo(p.serverLevel(), from.getX() + 0.5, from.getY(), from.getZ() + 0.5, to.getOpposite().toYRot(), 30);
                        return null;
                    });
                }).shots(t, 132).at(134, () -> t.tap(t.mc.options.keyUse)).at(138, () ->
                        t.check("lit by hand", t.server(p -> ForgeBlock.isLit(p.serverLevel().getBlockState(forge[0]))), forge[0]))
                .shots(t, 146).at(150, () -> {
                    t.mc.setScreen(null);
                    told[1] = t.server(p -> Progress.guide().next(p).target() == null ? null : Progress.guide().next(p).target().pos());
                    t.check("then it points to another", told[1] != null && !told[1].equals(told[0]), told[1]);
                });
    }

    /** A lit forge near an unlit one, as two ruins that moved towards each other. */
    private Scene neighbours() {
        return new Scene("ruin-guide-neighbours").inTerrain().at(0, () -> {
            BlockPos told = t.server(p -> new PathGuide().next(p).target()).pos();
            RuinPiece piece = t.server(p -> nearest(p.serverLevel(), RuinKind.FALLEN_FORGE, told, 1)).getFirst();
            BoundingBox box = piece.getBoundingBox();
            BlockPos outside = told.getX() + 60 > box.maxX() ? told.offset(60, 0, 0) : told.offset(-60, 0, 0);
            Mark mark = piece.plan().marks(Mark.Kind.FORGE).getFirst();
            BlockPos inside = piece.at(new Spot(mark.x(), mark.y(), mark.z()));
            for (BlockPos lit : List.of(outside, inside)) {
                BlockPos now = t.server(p -> {
                    ProgressAttachments.of(p).addForge(GlobalPos.of(p.level().dimension(), lit));
                    return new PathGuide().next(p).target();
                }).pos();
                boolean same = now.equals(told);
                t.check(lit == outside ? "the fire next to it is another one" : "its own fire is not", same == (lit == outside),
                        told + " " + lit + " " + now);
            }
        });
    }

    /** A foundry and a village never want the same ground. */
    private Scene foundries() {
        return new Scene("ruin-foundry-yields").inTerrain().at(0, () -> {
            int[] found = t.server(p -> {
                ServerLevel level = p.serverLevel();
                var sets = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
                StructureSet foundries = sets.get(ResourceLocation.parse("doomforge:sunken_foundry"));
                StructureSet villages = sets.get(ResourceLocation.parse("minecraft:villages"));
                int near = 0;
                int both = 0;
                for (ChunkPos place : places(level, foundries, BlockPos.ZERO, 40)) {
                    List<ChunkPos> next = places(level, villages, place.getWorldPosition(), 1).stream()
                            .filter(v -> v.getChessboardDistance(place) <= 6 && isThere(level, villages, v)).toList();
                    if (!next.isEmpty()) {
                        near++;
                        both += isThere(level, foundries, place) ? 1 : 0;
                    }
                }
                return new int[] {near, both};
            });
            t.check("some of its places are next to a village", found[0] > 5, found[0]);
            t.check("and there it is not built", found[1] == 0, found[1] + " of " + found[0]);
        });
    }

    private static List<ChunkPos> places(ServerLevel level, StructureSet set, BlockPos from, int cells) {
        RandomSpreadStructurePlacement spread = (RandomSpreadStructurePlacement) set.placement();
        List<ChunkPos> places = new ArrayList<>();
        for (int i = -cells; i <= cells; i++) {
            for (int j = -cells; j <= cells; j++) {
                places.add(spread.getPotentialStructureChunk(level.getSeed(), (from.getX() >> 4) + i * spread.spacing(),
                        (from.getZ() >> 4) + j * spread.spacing()));
            }
        }
        return places;
    }

    /** Whether any of that set finds its place there, without making any land. */
    private static boolean isThere(ServerLevel level, StructureSet set, ChunkPos chunk) {
        var source = level.getChunkSource();
        return set.structures().stream().map(e -> e.structure().value()).anyMatch(s -> s.findValidGenerationPoint(
                new Structure.GenerationContext(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(),
                        source.randomState(), level.getStructureManager(), level.getSeed(), chunk, level, s.biomes()::contains)).isPresent());
    }

    /** A side of the forge with room to stand two blocks away. */
    static int stand(ServerLevel level, BlockPos forge) {
        return Arrays.stream(new int[] {0, 1, 2, 3}).filter(i -> {
            BlockPos one = forge.relative(Direction.from2DDataValue(i));
            BlockPos two = one.relative(Direction.from2DDataValue(i));
            return level.isEmptyBlock(one) && level.isEmptyBlock(one.above()) && level.isEmptyBlock(two.above());
        }).findFirst().orElse(0);
    }
}
