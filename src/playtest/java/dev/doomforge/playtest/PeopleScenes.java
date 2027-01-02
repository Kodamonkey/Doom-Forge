package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.folk.Folk;
import dev.doomforge.folk.FolkEntities;
import dev.doomforge.folk.Neighbour;
import dev.doomforge.folk.core.Gesture;
import dev.doomforge.folk.core.Who;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.story.StoryRunner;
import dev.doomforge.story.client.StoryLines;
import dev.doomforge.story.net.LinePayload;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.StreamSupport;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/** Zarza and Yesca: what they do with their day, and that they are never in the way. */
final class PeopleScenes {
    /** Ticks after settling somebody in which their body is already there. */
    private static final int BORN = 14;
    private static final int CORRIDOR = 9;
    private static final long DAY = 24000;

    private final Playtest t;
    private final Options keys;
    private Mob foe;
    private Vec3 stood;
    private double empty;
    private boolean guarded;
    private boolean talked;
    private final Map<Who, GlobalPos> homes = new EnumMap<>(Who.class);

    PeopleScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(stepsBack(false), stepsBack(true), tapOrGuard(), tapAfterKept(), corridor(), aside(), lost(), relog(),
                far(), otherWorld(), pit(), off(), alert(), dawn(), night(), portrait(), forge(), road(), door(), nudge(), twoPlayers(),
                talkFromFar()));
        for (Gesture[] some : new Gesture[][] {{Gesture.SIT, Gesture.GIVE_HAND, Gesture.TURN_BACK}, {Gesture.EAT, Gesture.LOOK_FAR, Gesture.WARY}}) {
            all.add(stage(some));
        }
        return Scene.tagged("gente", "c1", all);
    }

    // ---- What they share

    /** They live this far ahead and to the left, looking at the player unless another way is told. */
    private void settle(Who who, int ahead, int left, float facing) {
        ArenaSettings.saga(true);
        t.server(p -> {
            GlobalPos at = GlobalPos.of(p.serverLevel().dimension(), BlockPos.containing(t.x + left, t.y, t.z + ahead));
            t.check(who + " settles", Folk.settle(p.server, who, at, facing), "");
            return null;
        });
    }

    private Neighbour body(Who who) {
        return t.server(p -> Folk.body(who).orElse(null));
    }

    private Vec3 at(Who who) {
        return t.server(p -> Folk.body(who).map(Neighbour::position).orElse(Vec3.ZERO));
    }

    private double apart(Who who) {
        return t.server(p -> Folk.body(who).map(b -> (double) b.distanceTo(p)).orElse(-1.0));
    }

    private Gesture does(Who who) {
        return t.server(p -> Folk.body(who).map(Neighbour::gesture).orElse(null));
    }

    private static long bodies(ServerPlayer p, Who who) {
        return StreamSupport.stream(p.serverLevel().getAllEntities().spliterator(), false)
                .filter(e -> e instanceof Neighbour n && n.who() == who && !n.isRemoved()).count();
    }

    private void oneEach(String when) {
        for (Who who : Who.values()) {
            long there = t.server(p -> bodies(p, who));
            t.check(when + " there is one " + who, there == 1, there);
        }
    }

    private String says() {
        LinePayload line = StoryLines.shown();
        return line == null ? "" : line.name().getString();
    }

    private boolean guards() {
        return t.server(p -> CombatAttachments.data(p).guard.stance());
    }

    private void go(double x, double z) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x + x, t.y, t.z + z, 0, 10);
            return null;
        });
    }

    private void put(int ahead, int left, Block block) {
        t.server(p -> p.serverLevel().setBlockAndUpdate(BlockPos.containing(t.x + left, t.y, t.z + ahead), block.defaultBlockState()));
    }

    // ---- The guard

    private Scene stepsBack(boolean newCore) {
        return new Scene(newCore ? "zarza-steps-back-new" : "zarza-steps-back").at(-12, () -> {
            ArenaSettings.newCore(newCore);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            settle(Who.ZARZA, 4, 0, 180);
            settle(Who.YESCA, 4, 2, 180);
        }).at(0, () -> {
            t.check("she is four blocks away", Math.abs(apart(Who.ZARZA) - 4) < 0.1, apart(Who.ZARZA));
            stood = at(Who.YESCA);
            t.press(keys.keyUse);
        }).at(5, () -> t.check("the guard goes up", guards(), "")).shots(t, 7, 12).at(30, () -> {
            t.check("she goes back two steps", Math.abs(apart(Who.ZARZA) - 6) < 0.3, apart(Who.ZARZA));
            t.check("without turning round", t.server(p -> Math.abs(Mth.wrapDegrees(Folk.body(Who.ZARZA).get().getYRot() - 180)) < 8),
                    t.server(p -> Folk.body(Who.ZARZA).get().getYRot()));
            t.check("Yesca does not", at(Who.YESCA).distanceTo(stood) < 0.05, at(Who.YESCA));
            t.release(keys.keyUse);
        }).shots(t, 31).at(110, () -> {
            t.check("then she comes back", Math.abs(apart(Who.ZARZA) - 4) < 0.4, apart(Who.ZARZA));
            t.press(keys.keyUse);
        }).at(140, () -> {
            t.check("not every time", guards() && Math.abs(apart(Who.ZARZA) - 4) < 0.4, apart(Who.ZARZA));
            t.release(keys.keyUse);
        }).at(215, () -> t.press(keys.keyUse)).at(245, () -> {
            t.check("but once every two hundred ticks", Math.abs(apart(Who.ZARZA) - 6) < 0.3, apart(Who.ZARZA));
            t.release(keys.keyUse);
        });
    }

    /** A sword in the hand and her under the crosshair: the same button does both. */
    private Scene tapOrGuard() {
        return new Scene("people-tap-or-guard").at(-12, () -> {
            ArenaSettings.newCore(true);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            settle(Who.YESCA, 2, 0, 180);
        }).at(-2, () -> t.server(p -> {
            // Whatever she said as the player came is not what is asked here.
            StoryRunner.reset();
            return null;
        })).at(0, () -> {
            guarded = false;
            t.press(keys.keyUse);
        }).at(2, () -> t.release(keys.keyUse)).during(0, 12, () -> guarded |= guards()).at(12, () -> {
            t.check("a tap talks", says().equals("Yesca"), says());
            t.check("and does not guard", !guarded, "");
        }).shots(t, 13).at(30, () -> t.server(p -> {
            StoryRunner.reset();
            return null;
        })).at(90, () -> t.press(keys.keyUse)).at(93, () -> t.check("not at once", !guards(), "")).at(100, () -> {
            t.check("holding it guards", guards(), "");
            t.check("and does not talk", says().isEmpty(), says());
            t.release(keys.keyUse);
        }).shots(t, 99).at(108, () -> t.check("and lets go", !guards(), ""));
    }

    /** A guard that the landing of a plunge was holding back is forgotten by whoever turns to talk. */
    private Scene tapAfterKept() {
        int[] step = new int[1];
        int[] down = new int[1];
        return new Scene("people-tap-after-kept").at(-12, () -> {
            ArenaSettings.newCore(true);
            step[0] = 0;
            guarded = false;
            talked = false;
            t.give(0, new ItemStack(Items.IRON_SWORD));
            settle(Who.YESCA, 2, 0, 180);
        }).at(-6, () -> {
            t.server(p -> {
                StoryRunner.reset();
                p.teleportTo(p.serverLevel(), t.x, t.y + 14, t.z, 120, 80);
                return null;
            });
            look(120, 80);
        }).during(-4, 60, () -> {
            down[0]++;
            if (step[0] == 0 && t.player().getDeltaMovement().y < -0.4) {
                step[0] = 1;
                t.tap(keys.keyAttack);
            } else if (step[0] == 1 && MobilityAttachments.stance(t.player()) == Stance.PLUNGE_LANDING) {
                step[0] = 2;
                down[0] = 0;
                t.press(keys.keyUse);
            } else if (step[0] == 2 && down[0] == 1) {
                t.release(keys.keyUse);
                look(0, 10);
            } else if (step[0] == 2 && down[0] == 2) {
                t.check("the first press waits", !guards(), "");
                t.server(p -> {
                    StoryRunner.reset(); // What she said on seeing the player come down is not the answer.
                    return null;
                });
                t.press(keys.keyUse);
            } else if (step[0] == 2 && down[0] == 3) {
                t.release(keys.keyUse);
            }
            talked |= step[0] == 2 && down[0] > 4 && says().equals("Yesca");
            guarded |= guards();
        }).shots(t, 20, 30).at(60, () -> {
            t.check("it plunges", step[0] == 2, step[0]);
            t.check("it talks", talked, says());
            t.check("and nothing goes up afterwards", !guarded, "");
        });
    }

    private void look(float yaw, float pitch) {
        t.pitch = pitch;
        t.player().setYRot(yaw);
        t.player().setXRot(pitch);
    }

    // ---- In the way

    private void walls(boolean there) {
        t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            for (int side = -1; side <= 1; side += 2) {
                BlockPos.betweenClosed(feet.offset(side, 0, -1), feet.offset(side, 1, CORRIDOR)).forEach(b ->
                        p.serverLevel().setBlockAndUpdate(b, (there ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState()));
            }
            return null;
        });
    }

    private Scene run(Scene scene, int from) {
        return scene.at(from, () -> t.press(keys.keyUp)).at(from + 4, () -> t.tap(MobilityKeys.DASH));
    }

    /** Five who think, and not only bodies: they let the player by, and then they leave. */
    private Scene corridor() {
        List<Neighbour> five = new ArrayList<>();
        Scene scene = new Scene("people-corridor").at(-10, () -> {
            ArenaSettings.saga(true);
            walls(true);
        });
        return run(run(scene, 0), 104).at(24, () -> {
            empty = t.player().getZ() - t.z;
            t.check("the way is long enough", empty > 5, empty);
            t.release(keys.keyUp);
        }).at(94, () -> {
            five.clear();
            for (int i = 0; i < 5; i++) {
                five.add(t.spawn(FolkEntities.TYPES.get(i % 2 == 0 ? Who.ZARZA : Who.YESCA).get(), 1.5 + i * 1.5, 0, true));
            }
            go(0, 0);
        }).shots(t, 103, 105, 106, 107, 108, 109, 110).at(128, () -> {
            double full = t.player().getZ() - t.z;
            t.check("five people do not slow a dash down", Math.abs(full - empty) < 0.05, full + " and empty " + empty);
            t.release(keys.keyUp);
        }).at(129, () -> t.film(new Vec3(t.x - 5, t.y + 8, t.z + 4), new Vec3(t.x, t.y, t.z + 4))).shots(t, 131, 180).at(250, () -> {
            List<Double> inside = t.server(p -> five.stream().filter(f -> Math.abs(f.getX() - t.x) < 0.9).map(f -> f.getZ() - t.z)
                    .filter(z -> z > -1 && z < CORRIDOR + 0.5).toList());
            t.check("and nobody stays in the passage", inside.isEmpty(), inside);
            boolean together = t.server(p -> five.stream().anyMatch(a -> five.stream().anyMatch(b -> a != b && a.distanceTo(b) < 0.5)));
            t.check("nor in somebody else", !together, "");
            List<Double> mouth = t.server(p -> five.stream().filter(f -> Math.abs(f.getX() - t.x) < 0.6).map(f -> f.getZ() - t.z).toList());
            t.check("nor where whoever comes out will be", mouth.isEmpty(), mouth);
        }).shots(t, 251).at(252, () -> {
            t.server(p -> {
                five.forEach(Entity::discard);
                return null;
            });
            walls(false);
        });
    }

    /** A room one block wide, whose door is three blocks ahead. */
    private void closet(boolean there, boolean open) {
        t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 1, 3)).forEach(b -> {
                boolean wall = b.getX() != feet.getX() || b.getZ() == feet.getZ() - 1;
                p.serverLevel().setBlockAndUpdate(b, (there && wall ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
            });
            if (there) {
                BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.OPEN, open);
                BlockPos at = feet.offset(0, 0, 3);
                p.serverLevel().setBlock(at, door, Block.UPDATE_CLIENTS);
                p.serverLevel().setBlock(at.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
            }
            return null;
        });
    }

    /** They go through a door that is open and not through one that is shut. */
    private Scene door() {
        Neighbour[] her = new Neighbour[1];
        return new Scene("people-door").at(-10, () -> {
            ArenaSettings.saga(true);
            closet(true, false);
            her[0] = t.spawn(FolkEntities.TYPES.get(Who.ZARZA).get(), 1, 0, true);
        }).at(-9, () -> t.film(new Vec3(t.x - 4, t.y + 6, t.z + 1), new Vec3(t.x, t.y, t.z + 3))).shots(t, 0).at(60, () -> {
            Vec3 at = t.server(p -> her[0].position());
            t.check("a shut door keeps her in", Math.abs(at.x - t.x) < 0.3 && at.z - t.z < 2.6, at.subtract(t.x, t.y, t.z));
            closet(true, true);
        }).shots(t, 70).at(180, () -> {
            Vec3 at = t.server(p -> her[0].position());
            t.check("she goes out by the open one", at.z - t.z > 3.4 || Math.abs(at.x - t.x) > 1.4, at.subtract(t.x, t.y, t.z));
            t.check("and does not stay before it", Math.abs(at.x - t.x) > 0.6, at.subtract(t.x, t.y, t.z));
        }).shots(t, 181).at(182, () -> {
            t.server(p -> {
                her[0].discard();
                return null;
            });
            closet(false, false);
        });
    }

    private Scene aside() {
        return new Scene("people-step-aside").at(-12, () -> {
            settle(Who.ZARZA, 1, 0, 180);
            settle(Who.YESCA, 4, 3, 180);
        }).at(0, () -> {
            stood = at(Who.ZARZA);
            t.server(p -> {
                StoryRunner.reset();
                return null;
            });
            t.film(new Vec3(t.x - 4, t.y + 5, t.z - 3), new Vec3(t.x, t.y, t.z + 1));
        }).shots(t, 1).until(2, "she steps aside", 80, () -> apart(Who.ZARZA) >= 1.9).at(20, () -> {
            t.check("she leaves the room", apart(Who.ZARZA) >= 1.9 && apart(Who.ZARZA) < 4, apart(Who.ZARZA));
            Vec3 now = at(Who.ZARZA);
            t.check("to a side, not further ahead", Math.abs(now.x - t.x) > 0.9, now.subtract(t.x, t.y, t.z));
        }).shots(t, 21).at(60, () -> {
            t.check("and waits while her place is taken", at(Who.ZARZA).distanceTo(stood) > 0.9, at(Who.ZARZA));
            go(0, -4);
        }).at(130, () -> t.check("then she comes back", at(Who.ZARZA).distanceTo(stood) < 0.9, at(Who.ZARZA))).shots(t, 131);
    }

    // ---- Nobody is lost

    private Scene lost() {
        return new Scene("people-lost").at(-12, () -> {
            settle(Who.ZARZA, 4, 1, 180);
            settle(Who.YESCA, 4, -1, 180);
        }).at(0, () -> {
            oneEach("at first");
            t.server(p -> {
                p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), "kill @e[type=!player]");
                return null;
            });
        }).at(3, () -> t.check("/kill takes their bodies", body(Who.ZARZA) == null && body(Who.YESCA) == null, "")).shots(t, 5).at(70, () -> {
            oneEach("after /kill");
            t.server(p -> {
                Neighbour zarza = Folk.body(Who.ZARZA).get();
                zarza.setPos(zarza.getX(), p.serverLevel().getMinBuildHeight() - 70, zarza.getZ());
                Folk.body(Who.YESCA).get().discard();
                return null;
            });
        }).at(140, () -> oneEach("after the void")).shots(t, 141).at(142, () -> t.server(p -> {
            t.check("she lives there until she leaves", Folk.leave(p.server, Who.ZARZA) && Folk.home(p.server, Who.ZARZA).isEmpty(), "");
            p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 180, 0);
            return null;
        })).at(165, () -> t.check("and goes once nobody looks", body(Who.ZARZA) == null && body(Who.YESCA) != null, ""));
    }

    private boolean inside() {
        return t.mc.player != null && t.mc.level != null && t.server(p -> p.isAlive());
    }

    private Scene relog() {
        return new Scene("people-relog").at(-12, () -> {
            ArenaSettings.sagaForGood(true);
            settle(Who.ZARZA, 4, 1, 180);
            settle(Who.YESCA, 4, -1, 135);
        }).at(0, () -> {
            oneEach("before leaving");
            homes.clear();
            for (Who who : Who.values()) {
                homes.put(who, t.server(p -> Folk.home(p.server, who)).orElseThrow());
            }
        }).at(4, t::leaveAndComeBack).until(6, "inside again", 1200, this::inside).at(40, () -> {
            for (Who who : Who.values()) {
                Optional<GlobalPos> now = t.server(p -> Folk.home(p.server, who));
                t.check(who + " still lives there", now.equals(Optional.of(homes.get(who))), now);
                t.check("and is there", at(who).distanceTo(Vec3.atBottomCenterOf(homes.get(who).pos())) < 0.6, at(who));
            }
            oneEach("after opening the world again");
        }).shots(t, 41).at(43, () -> {
            t.server(p -> {
                Folk.reset(p.server);
                return null;
            });
            ArenaSettings.sagaForGood(false);
        }).at(62, () -> { });
    }

    private Scene far() {
        return new Scene("people-far").at(-12, () -> {
            settle(Who.ZARZA, 4, 1, 180);
            settle(Who.YESCA, 4, -1, 180);
        }).at(0, () -> {
            oneEach("near");
            go(0, -70);
        }).at(20, () -> t.check("with nobody near they have no body", body(Who.ZARZA) == null && body(Who.YESCA) == null, "")).at(21, () ->
                go(0, 0)).until(22, "they are there again", 100, () -> body(Who.ZARZA) != null && body(Who.YESCA) != null).at(24, () ->
                        oneEach("back")).shots(t, 26);
    }

    /** Minecraft makes another body for whoever goes to another dimension, and that one would be nobody's. */
    private Scene otherWorld() {
        Neighbour[] before = new Neighbour[1];
        return new Scene("people-other-world").at(-12, () -> settle(Who.ZARZA, 4, 0, 180)).at(0, () -> {
            before[0] = body(Who.ZARZA);
            t.server(p -> {
                p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(),
                        "execute in minecraft:the_nether run tp @e[type=doomforge:zarza] 0 100 0");
                return null;
            });
        }).at(5, () -> t.check("nothing takes her to another world", before[0] != null && body(Who.ZARZA) == before[0], body(Who.ZARZA)));
    }

    private void floor(int left, int ahead, int from, int to, Block block) {
        t.server(p -> {
            for (int down = from; down <= to; down++) {
                p.serverLevel().setBlockAndUpdate(BlockPos.containing(t.x + left, t.y - down, t.z + ahead), block.defaultBlockState());
            }
            return null;
        });
    }

    /** Under the floor of her place she is not in it. */
    private Scene pit() {
        return new Scene("people-pit").at(-12, () -> settle(Who.YESCA, 4, 0, 180)).at(0, () -> floor(0, 4, 1, 3, Blocks.AIR)).at(16, () -> {
            t.check("she falls", t.y - at(Who.YESCA).y > 2, at(Who.YESCA));
            floor(0, 4, 1, 1, Blocks.GRASS_BLOCK);
        }).at(140, () -> {
            t.check("and is not left under the ground", Math.abs(at(Who.YESCA).y - t.y) < 0.1, at(Who.YESCA));
            floor(0, 4, 2, 3, Blocks.DIRT);
        }).shots(t, 141);
    }

    /** The mod as it comes. */
    private Scene off() {
        return new Scene("people-off").at(0, () -> t.server(p -> {
            GlobalPos at = GlobalPos.of(p.serverLevel().dimension(), p.blockPosition().south(3));
            t.check("nobody settles", !Folk.settle(p.server, Who.ZARZA, at, 0) && Folk.home(p.server, Who.ZARZA).isEmpty(), "");
            t.check("nor takes a stage", !Folk.stage(p.serverLevel(), Who.YESCA, p.position().add(0, 0, 3), Gesture.SIT, 100), "");
            return null;
        })).at(20, () -> {
            t.check("nor appears", t.server(p -> bodies(p, Who.ZARZA) + bodies(p, Who.YESCA)) == 0, "");
            settle(Who.ZARZA, 3, 0, 180);
        }).at(20 + BORN, () -> {
            t.check("with the saga she does", body(Who.ZARZA) != null, "");
            ArenaSettings.saga(false);
        }).at(50, () -> t.check("and without it she goes", body(Who.ZARZA) == null, ""));
    }

    // ---- Their day

    private Scene alert() {
        return new Scene("people-alert").at(-12, () -> {
            settle(Who.ZARZA, 3, 2, 180);
            settle(Who.YESCA, 3, -1, 180);
        }).at(0, () -> t.server(p -> {
            StoryRunner.reset();
            return null;
        })).at(1, () -> foe = t.spawn(EntityType.HUSK, 9, -5, false)).at(14, () -> {
            t.check("both point", does(Who.ZARZA) == Gesture.POINT && does(Who.YESCA) == Gesture.POINT, does(Who.ZARZA) + " " + does(Who.YESCA));
            t.check("and one of them says so", !says().isEmpty(), says());
        }).shots(t, 16, 26).at(27, () -> t.film(new Vec3(t.x + 4, t.y + 3, t.z - 2), new Vec3(t.x - 1, t.y + 1, t.z + 5))).shots(t, 29).at(30, () ->
                t.server(p -> {
                    t.check("no monster can go for them", !foe.canAttack(Folk.body(Who.ZARZA).get()), "");
                    foe.discard();
                    return null;
                })).at(45, () -> t.check("then they go back to their work", does(Who.ZARZA) != Gesture.POINT && does(Who.YESCA) != Gesture.POINT,
                        does(Who.ZARZA) + " " + does(Who.YESCA)));
    }

    private void time(long at) {
        t.server(p -> {
            p.serverLevel().setDayTime(at);
            return null;
        });
    }

    private Scene dawn() {
        return new Scene("people-dawn").at(-12, () -> {
            settle(Who.ZARZA, 4, 0, 90);
            time(22000 + DAY);
        }).at(0, () -> {
            stood = at(Who.ZARZA);
            t.check("before dawn she sits", does(Who.ZARZA) == Gesture.SIT, does(Who.ZARZA));
            t.film(new Vec3(t.x - 1.5, t.y + 2.2, t.z - 0.5), new Vec3(t.x - 1.5, t.y + 0.9, t.z + 4));
        }).shots(t, 3).at(4, () -> time(2 * DAY + 300)).shots(t, 20, 34).at(100, () -> {
            double gone = at(Who.ZARZA).distanceTo(stood);
            t.check("she takes three steps", gone > 2.5 && gone < 3.4, gone);
        }).shots(t, 130, 160).at(330, () -> t.check("and comes back", at(Who.ZARZA).distanceTo(stood) < 0.9, at(Who.ZARZA).distanceTo(stood)))
                .shots(t, 331);
    }

    private Scene night() {
        return new Scene("people-night").at(-12, () -> {
            settle(Who.ZARZA, 3, 1, 200);
            settle(Who.YESCA, 3, -1, 160);
            put(2, 0, Blocks.CAMPFIRE);
            time(18000);
        }).at(10, () -> t.check("they sit", does(Who.ZARZA) == Gesture.SIT && does(Who.YESCA) == Gesture.SIT, "")).shots(t, 12)
                .at(13, () -> t.film(new Vec3(t.x + 3, t.y + 1.6, t.z + 0.5), new Vec3(t.x, t.y + 0.7, t.z + 3))).shots(t, 15);
    }

    /** Both, from every side. */
    private Scene portrait() {
        Scene scene = new Scene("people-portrait").at(-12, () -> {
            t.give(0, ItemStack.EMPTY);
            ArenaSettings.saga(true);
            t.server(p -> {
                Folk.stage(p.serverLevel(), Who.ZARZA, new Vec3(t.x + 1, t.y, t.z + 3), 180F, Gesture.STAND, 400);
                Folk.stage(p.serverLevel(), Who.YESCA, new Vec3(t.x - 1, t.y, t.z + 3), 180F, Gesture.STAND, 400);
                return null;
            });
        }).shots(t, 0);
        double[][] from = {{0, -2.6}, {2.2, -1.6}, {2.8, 0}, {2, 2}, {0, 2.8}};
        for (int i = 0; i < from.length; i++) {
            double[] f = from[i];
            scene.at(2 + 4 * i, () -> t.film(new Vec3(t.x + f[0], t.y + 1.7, t.z + 3 + f[1]), new Vec3(t.x, t.y + 1, t.z + 3))).shots(t, 5 + 4 * i);
        }
        return scene;
    }

    private Scene forge() {
        List<Integer> begun = new ArrayList<>();
        return new Scene("people-forge").at(-12, () -> {
            put(4, 0, Blocks.ANVIL);
            settle(Who.YESCA, 3, 0, 0);
        }).at(-4, () -> t.film(new Vec3(t.x + 2.4, t.y + 1.9, t.z + 2.7), new Vec3(t.x, t.y + 1, t.z + 3.4))).during(0, 700, () ->
                begun.add(does(Who.YESCA).ordinal())).shots(t, 0, 10, 14, 18, 22, 26, 30, 36).at(230, () -> { }).shots(t, 250, 262, 640, 650).at(700, () -> {
                    t.check("she hammers, looks and is smoked out", begun.contains(Gesture.HAMMER.ordinal()) && begun.contains(Gesture.INSPECT.ordinal())
                            && begun.contains(Gesture.SMOKE.ordinal()), "");
                });
    }

    private Scene road() {
        return new Scene("people-road").at(-12, () -> settle(Who.ZARZA, 3, 0, 180)).at(-2, () ->
                t.film(new Vec3(t.x + 2.3, t.y + 1.8, t.z + 1.2), new Vec3(t.x, t.y + 0.9, t.z + 3))).shots(t, 0, 12, 24, 36, 48, 70, 84, 100).at(50, () ->
                        t.check("she goes through her pack", does(Who.ZARZA) == Gesture.PACK, does(Who.ZARZA)));
    }

    private Scene stage(Gesture... gestures) {
        Scene scene = new Scene("people-stage-" + gestures[0].name().toLowerCase(Locale.ROOT).replace('_', '-')).at(-12, () -> {
            settle(Who.ZARZA, 4, 2, 180);
            settle(Who.YESCA, 4, -2, 180);
        });
        for (int i = 0; i < gestures.length; i++) {
            Gesture gesture = gestures[i];
            int from = 40 * i;
            scene.at(from, () -> t.server(p -> {
                t.check("they take the stage", Folk.stage(p.serverLevel(), Who.ZARZA, new Vec3(t.x + 0.9, t.y, t.z + 3), gesture, 39)
                        && Folk.stage(p.serverLevel(), Who.YESCA, new Vec3(t.x - 0.9, t.y, t.z + 3), gesture, 39), "");
                return null;
            })).at(from + 30, () -> t.check(gesture + " is what they do", does(Who.ZARZA) == gesture && does(Who.YESCA) == gesture,
                    does(Who.ZARZA) + " " + does(Who.YESCA))).shots(t, from + 33);
        }
        int end = 40 * gestures.length;
        return scene.at(end, () -> t.server(p -> {
            Folk.unstage(Who.ZARZA);
            Folk.unstage(Who.YESCA);
            return null;
        })).at(end + 60, () -> t.check("then each goes home", at(Who.ZARZA).distanceTo(new Vec3(t.x + 2, t.y, t.z + 4)) < 0.9
                && at(Who.YESCA).distanceTo(new Vec3(t.x - 2, t.y, t.z + 4)) < 0.9, at(Who.ZARZA) + " " + at(Who.YESCA)));
    }

    /** A scene that wants her half a step from where she is. */
    private Scene nudge() {
        double[] most = new double[1];
        return new Scene("people-stage-half-step").at(-12, () -> settle(Who.ZARZA, 4, 0, 180)).at(0, () -> {
            stood = at(Who.ZARZA);
            most[0] = 0;
            t.server(p -> Folk.stage(p.serverLevel(), Who.ZARZA, stood.add(0.45, 0, 0), 180F, Gesture.STAND, 100));
        }).during(0, 30, () -> {
            Vec3 now = at(Who.ZARZA);
            most[0] = Math.max(most[0], now.distanceTo(stood));
            stood = now;
        }).at(31, () -> {
            t.check("she gets there", Math.abs(at(Who.ZARZA).x - t.x - 0.45) < 0.15, at(Who.ZARZA).x - t.x);
            t.check("on her feet", most[0] < 0.3, most[0]);
        });
    }

    // ---- With somebody else

    /** The second player, to her left, looks at her. */
    private void secondBesideZarza(int ahead) {
        t.other().server(p -> {
            p.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
            p.teleportTo(p.serverLevel(), t.x + 3, t.y, t.z + ahead, 90, 5);
            return null;
        });
        t.other().play(o -> {
            ArenaSettings.newCore(true);
            o.holdLook = false;
            o.player().setYRot(90);
            o.player().setXRot(5);
        });
    }

    /** What counts is who guards, and not who is nearest. */
    private Scene twoPlayers() {
        return new Scene("pair-people-guard").tags("pair").at(-12, () -> {
            ArenaSettings.newCore(true);
            settle(Who.ZARZA, 2, 0, 180);
            settle(Who.YESCA, 5, -2, 180);
            secondBesideZarza(2);
            t.film(new Vec3(t.x + 1, t.y + 2.8, t.z - 3.5), new Vec3(t.x + 1, t.y + 1, t.z + 2));
        }).at(10, () -> t.server(p -> {
            StoryRunner.reset();
            stood = Folk.body(Who.ZARZA).get().position();
            return null;
        })).at(12, () -> t.other().play(o -> o.press(o.mc.options.keyUse))).shots(t, 24).at(40, () -> {
            Vec3 gone = at(Who.ZARZA).subtract(stood);
            t.check("she goes back from whoever guards", gone.x < -1.6 && Math.abs(gone.z) < 0.4, gone);
            t.other().play(o -> o.release(o.mc.options.keyUse));
        }).shots(t, 41).at(44, () -> { });
    }

    /** With delay, and the first player nearer to her. */
    private Scene talkFromFar() {
        return new Scene("pair-people-talk").tags("pair", "red").at(-12, () -> {
            ArenaSettings.newCore(true);
            settle(Who.ZARZA, 2, 0, 180);
            secondBesideZarza(2);
            t.delay(4);
        }).at(20, () -> t.server(p -> {
            StoryRunner.reset();
            return null;
        })).at(100, () -> {
            guarded = false;
            String aims = t.other().ask(o -> o.mc.crosshairPickEntity + " from " + o.player().position() + " " + o.player().getYRot());
            t.check("the crosshair is on her", aims.startsWith("Neighbour"), aims + ", she is at " + at(Who.ZARZA));
            t.other().play(o -> o.press(o.mc.options.keyUse));
        }).at(102, () -> t.other().play(o -> o.release(o.mc.options.keyUse))).during(100, 125, () ->
                guarded |= t.other().server(p -> CombatAttachments.data(p).guard.stance())).at(125, () -> {
            String heard = t.other().ask(o -> StoryLines.shown() == null ? "" : StoryLines.shown().name().getString());
            t.check("they hear her", heard.equals("Zarza"), heard);
            t.check("and do not guard", !guarded, "");
            float turned = t.server(p -> Mth.wrapDegrees(Folk.body(Who.ZARZA).get().getYHeadRot() + 90));
            t.check("she looks at whoever talks to her", Math.abs(turned) < 25, turned);
        }).at(98, () -> t.other().shot("t98")).at(124, () -> t.other().shot("hears")).at(156, () -> t.other().shot("gate")).shots(t, 125).at(130, () -> {
            put(4, 3, Blocks.OAK_FENCE_GATE);
            t.other().play(o -> {
                o.player().setYRot(0);
                o.player().setXRot(40);
            });
        }).at(145, () -> t.other().play(o -> o.press(o.mc.options.keyUse))).at(147, () -> t.other().play(o -> o.release(o.mc.options.keyUse)))
                .at(162, () -> {
                    boolean open = t.server(p -> p.serverLevel().getBlockState(BlockPos.containing(t.x + 3, t.y, t.z + 4))
                            .getOptionalValue(BlockStateProperties.OPEN).orElse(false));
                    t.check("a friend at hand does not keep them from opening a gate", open, "");
                    put(4, 3, Blocks.AIR);
                });
    }
}
