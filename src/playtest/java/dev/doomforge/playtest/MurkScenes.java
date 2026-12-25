package dev.doomforge.playtest;

import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.MurkBlocks;
import dev.doomforge.murk.MurkDwellers;
import dev.doomforge.murk.MurkHeartBlock;
import dev.doomforge.murk.MurkHeartEntity;
import dev.doomforge.murk.MurkSpawns.Dweller;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.murk.core.Blotch;
import dev.doomforge.murk.core.HeartRite;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The fog, its lantern and its heart. The test world is flat and low, so the fog is put there by hand. */
final class MurkScenes {
    /** The fog of these scenes: blocks under the ground and over it. */
    private static final double UNDER = 24;
    private static final double OVER = 20;
    private static final int OUTSIDE = 58;

    private final Playtest t;
    private float health;
    private float breath;
    private int count;

    MurkScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return List.of(field(), edge(), inside(), night(), climb(), lantern(), breath(), death(), heart(),
                heartLeftAlone(), dwellers(), golden());
    }

    private Scene scene(String name) {
        return new Scene(name).at(-12, () -> see(4));
    }

    /** Leaves the world as other scenes expect it. */
    private void end() {
        see(4);
        t.server(p -> {
            MurkWorld.reset(p.server);
            p.removeData(MurkAttachments.BREATH);
            p.syncData(MurkAttachments.BREATH);
            return null;
        });
    }

    private void see(int chunks) {
        t.mc.options.renderDistance().set(chunks);
    }

    /** A blotch whose middle is this far ahead. */
    private void fog(double ahead, double radius) {
        t.server(p -> {
            MurkWorld.reset(p.server);
            MurkWorld.force(p.server, new Blotch(t.x, t.z + ahead, radius, t.y - UNDER, t.y + OVER));
            return null;
        });
    }

    private void breathe(float ticks) {
        t.server(p -> {
            MurkAttachments.breath(p).set(ticks);
            p.syncData(MurkAttachments.BREATH);
            return null;
        });
    }

    private float left() {
        return t.server(p -> MurkAttachments.breath(p).left());
    }

    private void time(long ticks) {
        t.server(p -> {
            p.serverLevel().setDayTime(ticks);
            return null;
        });
    }

    private void move(double ahead, double up) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + up, t.z + ahead, 0, 0);
            return null;
        });
    }

    private BlockPos at(int left, int up, int ahead) {
        return BlockPos.containing(t.x + left, t.y + up, t.z + ahead);
    }

    private void put(BlockPos pos, BlockState state) {
        t.server(p -> p.serverLevel().setBlockAndUpdate(pos, state));
    }

    private double thickness(double ahead, double up) {
        return t.server(p -> Murk.at(p.serverLevel(), t.x, t.y + up, t.z + ahead));
    }

    /** The world's own fog: far away, the same on both sides, and written to disk. */
    private Scene field() {
        return scene("murk-field").at(0, () -> t.server(p -> {
            MurkWorld.reset(p.server);
            Murk.clear(p.serverLevel(), new BlockPos(3000, 64, 3000), 160, Murk.Clearing.HEART);
            Murk.clear(p.serverLevel(), new BlockPos(-900, 64, 400), 24, Murk.Clearing.LANTERN);
            Murk.restore(p.serverLevel(), new BlockPos(3000, 64, 3000));
            return null;
        })).at(5, () -> {
            double[] server = t.server(p -> sample(p.serverLevel()));
            double[] client = sample(t.mc.level);
            int in = 0;
            int different = 0;
            for (int i = 0; i < server.length; i++) {
                in += server[i] >= Murk.INSIDE ? 1 : 0;
                different += server[i] == client[i] ? 0 : 1;
            }
            double share = (double) in / server.length;
            t.check("about a quarter of the map is under it", share > 0.17 && share < 0.33, share);
            t.check("the client works out the same", different == 0, different + " different");
            t.check("none here", t.server(p -> Murk.over(p.level(), p.getX(), p.getZ())) == 0, "");
            t.check("what a heart cleared stays clear", t.server(p -> Murk.at(p.level(), 3000, 64, 3000)) == 0, "");
            String saved = t.server(MurkScenes::saveAndLoad);
            t.check("it is saved and read back", saved.equals("true"), saved);
        }).at(6, this::end);
    }

    private static double[] sample(net.minecraft.world.level.Level level) {
        double[] found = new double[120 * 120];
        for (int i = 0; i < found.length; i++) {
            found[i] = Murk.veil(level, (i % 120 - 60) * 83.7, 64, (i / 120 - 60) * 83.7);
        }
        return found;
    }

    private static String saveAndLoad(ServerPlayer p) {
        try {
            Class<?> type = Class.forName("dev.doomforge.murk.MurkData");
            var data = MurkWorld.class.getDeclaredMethod("data", ServerLevel.class);
            data.setAccessible(true);
            var save = type.getMethod("save", CompoundTag.class, HolderLookup.Provider.class);
            save.setAccessible(true);
            var load = type.getDeclaredMethod("load", CompoundTag.class, BlockPos.class);
            load.setAccessible(true);
            Object first = save.invoke(data.invoke(null, p.serverLevel()), new CompoundTag(), p.registryAccess());
            Object again = save.invoke(load.invoke(null, first, new BlockPos(9, 9, 9)), new CompoundTag(),
                    p.registryAccess());
            load.invoke(null, new CompoundTag(), BlockPos.ZERO);
            return String.valueOf(first.equals(again) && ((CompoundTag) first).getList("lasting", 11).size() == 1);
        } catch (ReflectiveOperationException e) {
            return e.toString();
        }
    }

    /** Seen before it is entered; and walking in takes two seconds to close. */
    private Scene edge() {
        return scene("murk-edge").at(-11, () -> {
            see(10);
            fog(OUTSIDE, 34);
            t.pitch = 0;
        }).at(60, () -> t.shot("a-from-outside")).at(61, () -> {
            t.check("outside there is none", thickness(0, 1.6) == 0, thickness(0, 1.6));
            move(0, 34);
            t.server(p -> {
                p.setNoGravity(true);
                return null;
            });
            t.pitch = 25;
        }).at(80, () -> t.shot("b-from-above")).at(81, () -> {
            move(14, 0);
            t.pitch = 0;
        }).at(100, () -> t.shot("c-at-its-foot")).at(101, () -> move(24, 0)).at(150, () -> t.shot("d-in-the-edge"))
                .at(151, () -> move(32, 0)).at(200, () -> t.shot("e-inside")).at(201, () -> {
                    t.server(p -> {
                        p.setNoGravity(false);
                        return null;
                    });
                    time(13500);
                    move(0, 0);
                }).at(240, () -> t.shot("f-outside-at-night")).at(241, this::end);
    }

    /** A blow has to be read inside: shapes at several distances. */
    private Scene inside() {
        return scene("murk-inside").at(-11, () -> {
            see(10);
            move(0, 0);
            t.pitch = 3;
            t.spawn(EntityType.HUSK, 5, 2, false);
            t.spawn(EntityType.HUSK, 12, 3, false);
            t.spawn(EntityType.HUSK, 20, 0, false);
            t.spawn(EntityType.HUSK, 30, -7, false);
        }).at(0, () -> fog(0, 80)).at(2, () -> t.shot("t02")).at(14, () -> t.shot("t14")).at(26, () -> t.shot("t26"))
                .at(60, () -> t.shot("t60")).at(61, () -> {
                    breath = left();
                    t.check("inside it is thick", thickness(0, 1.6) > 0.95, thickness(0, 1.6));
                    t.check("it takes the breath", breath < 5960 && breath > 5900, breath);
                    float shown = MurkAttachments.breath(t.player()).left();
                    t.check("the bar shows the same", Math.abs(shown - breath) < 5, shown + " " + breath);
                    t.pitch = -60;
                }).at(75, () -> t.shot("sky")).at(76, () -> t.orbit(150, 12, 5)).at(100, () -> t.shot("third-person"))
                .at(101, this::end);
    }

    private Scene night() {
        return scene("murk-night").at(-11, () -> {
            see(10);
            time(18000);
            fog(0, 80);
            t.pitch = 3;
            t.spawn(EntityType.HUSK, 5, 2, false);
            t.spawn(EntityType.HUSK, 12, 3, false);
            t.spawn(EntityType.HUSK, 20, 0, false);
        }).at(60, () -> t.shot("ahead")).at(61, () -> t.pitch = -60).at(70, () -> t.shot("sky")).at(71, this::end);
    }

    /** Going up is a way out. */
    private Scene climb() {
        return scene("murk-climb").at(-11, () -> {
            see(10);
            fog(0, 60);
            t.pitch = 20;
        }).at(50, () -> {
            breath = left();
            for (int i = 0; i < 24; i++) {
                put(at(0, i, 0), Blocks.STONE.defaultBlockState());
            }
            move(0, 24);
        }).at(95, () -> {
            t.shot("over-it");
            t.check("over it there is none", thickness(0, 25.6) == 0, thickness(0, 25.6));
            t.check("up there the breath comes back", left() > breath, left() + " from " + breath);
        }).at(96, () -> {
            for (int i = 0; i < 24; i++) {
                put(at(0, i, 0), Blocks.AIR.defaultBlockState());
            }
            end();
        });
    }

    /** Placed by hand, as a player does; then broken. */
    private Scene lantern() {
        BlockPos[] pos = new BlockPos[1];
        return scene("murk-lantern").at(-11, () -> {
            see(10);
            fog(0, 80);
            t.pitch = 38;
            t.give(0, MurkBlocks.WARD_LANTERN_ITEM.toStack());
        }).at(45, () -> t.shot("a-before")).at(46, () -> t.tap(t.mc.options.keyUse)).at(49, () -> {
            pos[0] = at(0, 0, 2);
            BlockState there = t.server(p -> p.serverLevel().getBlockState(pos[0]));
            t.check("the lantern is there", there.is(MurkBlocks.WARD_LANTERN), there);
            t.shot("b-just-lit");
        }).at(50, () -> t.pitch = 8).at(96, () -> {
            t.shot("c-clear");
            t.check("around it there is none", thickness(0, 1.6) == 0, thickness(0, 1.6));
            t.check("further away there is", thickness(40, 1.6) > 0.9, thickness(40, 1.6));
        }).at(97, () -> {
            t.orbit(20, 20, 3.2F);
        }).at(100, () -> t.shot("d-close")).at(101, () -> {
            put(pos[0], Blocks.AIR.defaultBlockState());
            put(at(0, 3, 2), Blocks.STONE.defaultBlockState());
            put(at(0, 2, 2), MurkBlocks.WARD_LANTERN.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }).at(104, () -> {
            t.view(net.minecraft.client.CameraType.FIRST_PERSON);
            t.pitch = -20;
        }).at(108, () -> t.shot("e-hanging")).at(109, () -> put(at(0, 3, 2), Blocks.AIR.defaultBlockState()))
                .at(112, () -> {
                    boolean gone = t.server(p -> p.serverLevel().getBlockState(at(0, 2, 2)).isAir());
                    t.check("without it the fog comes back", gone && thickness(0, 1.6) > 0.9,
                            gone + " " + thickness(0, 1.6));
                }).at(113, this::end);
    }

    /** The last seconds, and what comes after them. */
    private Scene breath() {
        return scene("murk-breath").at(-11, () -> {
            fog(0, 80);
            breathe(700);
            // Well fed, half of the damage would be healed at once.
            t.server(p -> {
                p.getFoodData().setFoodLevel(10);
                return null;
            });
        }).at(40, () -> t.shot("a-a-tenth-left")).at(41, () -> {
            health = t.player().getHealth();
            breathe(20);
        }).at(55, () -> t.shot("b-almost-none")).at(62, () -> t.check("nothing hurts until it runs out",
                t.server(p -> p.getHealth()) == health, health)).at(84, () -> t.shot("c-choking")).at(124, () -> {
            float now = t.server(p -> p.getHealth());
            t.check("then 2 of damage every second", health - now == 6 || health - now == 8, health - now);
            t.server(p -> {
                MurkWorld.reset(p.server);
                return null;
            });
            health = now;
        }).at(170, () -> {
            t.shot("d-recovering");
            t.check("outside it comes back in half a minute", Math.abs(left() - 460) < 40, left());
            t.check("and it stops hurting", t.server(p -> p.getHealth()) >= health, "");
        }).at(171, this::end);
    }

    private Scene death() {
        return scene("murk-death").at(-11, () -> {
            fog(0, 80);
            breathe(5);
            t.server(p -> {
                p.setHealth(1);
                return null;
            });
        }).at(50, () -> {
            t.check("it kills", t.player().isDeadOrDying(), t.player().getHealth());
            t.player().respawn();
        }).at(70, () -> {
            t.check("a new life starts with all its breath", left() > 5900, left());
            t.check("and still sees the fog", Murk.at(t.mc.level, t.x, t.y + 1.6, t.z) > 0.9, "");
        }).at(71, () -> {
            t.mc.setScreen(null);
            end();
        });
    }

    private MurkHeartEntity heartAt(ServerPlayer p) {
        return (MurkHeartEntity) p.serverLevel().getBlockEntity(at(0, 0, 3));
    }

    private void killWave() {
        t.server(p -> {
            MurkHeartEntity heart = heartAt(p);
            count = heart.mobs().size();
            for (var id : heart.mobs()) {
                if (p.serverLevel().getEntity(id) instanceof Mob mob) {
                    mob.hurt(p.damageSources().genericKill(), 1000);
                }
            }
            return null;
        });
    }

    private HeartRite.Phase phase() {
        return t.server(p -> heartAt(p).phase());
    }

    private void safe(boolean yes) {
        t.server(p -> {
            p.setInvulnerable(yes);
            return null;
        });
    }

    private Scene heart() {
        BlockPos[] pos = new BlockPos[1];
        return scene("murk-heart").at(-11, () -> {
            see(10);
            pos[0] = at(0, 0, 3);
            t.server(p -> {
                MurkWorld.reset(p.server);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.serverLevel().setBlockAndUpdate(pos[0], MurkBlocks.MURK_HEART.get().defaultBlockState());
                return null;
            });
            t.pitch = 22;
        }).at(0, () -> t.shot("a-sealed")).at(1, () -> {
            fog(0, 80);
            safe(true);
            t.server(p -> {
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                return null;
            });
        }).during(2, 12, () -> {
            t.press(t.mc.options.keyAttack);
        }).at(12, () -> t.shot("b-rising")).at(13, () -> {
            t.release(t.mc.options.keyAttack);
            t.check("sealed, it does not break", t.server(p -> p.serverLevel().getBlockState(pos[0]))
                    .is(MurkBlocks.MURK_HEART), "");
            t.check("somebody near wakes it", phase() == HeartRite.Phase.RISING, phase());
            t.pitch = 5;
        }).at(25, () -> t.shot("c-they-come")).at(48, () -> {
            t.check("the first wave is out", phase() == HeartRite.Phase.FIGHT, phase());
            t.shot("d-first-wave");
        }).at(50, () -> {
            killWave();
            t.check("three of them", count == 3, count);
        }).at(60, () -> t.check("then comes the second", phase() == HeartRite.Phase.RISING, phase())).at(96, () -> {
            killWave();
            t.check("four of them", count == 4, count);
            t.pitch = 30;
        }).at(108, () -> {
            t.check("and it opens", phase() == HeartRite.Phase.OPEN, phase());
            t.shot("e-open");
        }).at(125, () -> t.shot("f-open")).during(126, 260, () -> {
            if (t.server(p -> p.serverLevel().getBlockState(pos[0]).is(MurkBlocks.MURK_HEART))) {
                t.press(t.mc.options.keyAttack);
            } else {
                t.release(t.mc.options.keyAttack);
            }
        }).at(262, () -> {
            t.release(t.mc.options.keyAttack);
            safe(false);
            boolean broken = t.server(p -> p.serverLevel().getBlockState(pos[0]).isAir());
            t.check("now it breaks", broken, broken);
            t.check("and the fog is gone", thickness(0, 1.6) == 0 && thickness(60, 1.6) == 0, thickness(60, 1.6));
            int ingots = t.server(p -> p.getInventory().countItem(dev.doomforge.gear.GearItems.VESPERITE_INGOT.get())
                    + p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(8)).stream()
                            .filter(i -> i.getItem().is(dev.doomforge.gear.GearItems.VESPERITE_INGOT))
                            .mapToInt(i -> i.getItem().getCount()).sum());
            t.check("it leaves vesperite", ingots >= 3 && ingots <= 5, ingots);
            t.shot("g-clear");
        }).at(263, () -> {
            for (MurkHeartBlock.Look look : MurkHeartBlock.Look.values()) {
                put(at(2 - 2 * look.ordinal(), 0, 3), MurkBlocks.MURK_HEART.get().defaultBlockState()
                        .setValue(MurkHeartBlock.LOOK, look));
            }
            t.pitch = 26;
        }).at(266, () -> t.shot("h-the-three")).at(267, () -> {
            for (int i = -2; i <= 2; i += 2) {
                put(at(i, 0, 3), Blocks.AIR.defaultBlockState());
            }
            end();
        });
    }

    private void difficulty(Difficulty difficulty) {
        t.server(p -> {
            p.server.setDifficulty(difficulty, true);
            return null;
        });
    }

    /** Running away is allowed: everything goes back to how it was. */
    private Scene heartLeftAlone() {
        return scene("murk-heart-left").at(-11, () -> {
            safe(true);
            put(at(0, 0, 3), MurkBlocks.MURK_HEART.get().defaultBlockState());
        }).at(45, () -> {
            t.check("it woke up", phase() == HeartRite.Phase.FIGHT, phase());
            move(-45, 0);
        }).at(265, () -> {
            t.check("alone, it sleeps again", phase() == HeartRite.Phase.SEALED, phase());
            int left = t.server(p -> p.serverLevel().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(90)).size());
            t.check("and its mobs are gone", left == 0, left);
        }).at(266, () -> {
            put(at(0, 0, 3), Blocks.AIR.defaultBlockState());
            put(at(0, 0, 3), MurkBlocks.MURK_HEART.get().defaultBlockState());
            move(0, 0);
        }).at(320, () -> {
            t.check("it wakes up again", phase() == HeartRite.Phase.FIGHT, phase());
            difficulty(Difficulty.PEACEFUL);
        }).at(350, () -> {
            t.check("peace does not win the fight", phase() == HeartRite.Phase.FIGHT, phase());
        }).at(550, () -> {
            t.check("it puts the heart to sleep", phase() == HeartRite.Phase.SEALED, phase());
            difficulty(Difficulty.NORMAL);
            put(at(0, 0, 3), Blocks.AIR.defaultBlockState());
            safe(false);
            end();
        });
    }

    /** The mobs of the fog are another part of the mod: husks take their place. */
    private Scene dwellers() {
        List<Dweller> husks = List.of(new Dweller(EntityType.HUSK, 1, 3, 4));
        return scene("murk-dwellers").at(-11, () -> {
            see(8);
            safe(true);
            fog(0, 90);
        }).at(40, () -> {
            count = t.server(p -> {
                int came = 0;
                for (int i = 0; i < 30; i++) {
                    came += MurkDwellers.populate(p, husks);
                }
                return came;
            });
            t.check("eight near a player and no more", count == MurkConfig.dwellersPerPlayer(), count);
            double nearest = t.server(p -> p.serverLevel().getEntitiesOfClass(Husk.class,
                    p.getBoundingBox().inflate(90)).stream().mapToDouble(p::distanceTo).min().orElse(0));
            t.check("none comes out in sight", nearest >= 20, String.format(Locale.ROOT, "%.1f", nearest));
            t.server(p -> {
                p.serverLevel().getEntitiesOfClass(Husk.class, p.getBoundingBox().inflate(90)).forEach(Entity::discard);
                Murk.clear(p.serverLevel(), p.blockPosition(), 70, Murk.Clearing.FORGE);
                return null;
            });
            count = t.server(p -> MurkDwellers.populate(p, husks));
            t.check("none where it is clear", count == 0, count);
            safe(false);
        }).at(41, this::end);
    }

    /** After the ending. */
    private Scene golden() {
        return scene("murk-golden").at(-11, () -> {
            see(10);
            fog(0, 60);
            t.pitch = 0;
            t.spawn(EntityType.HUSK, 12, 3, false);
        }).at(45, () -> t.server(p -> {
            Murk.turnGolden(p.server);
            return null;
        })).at(60, () -> t.shot("a-turning")).at(110, () -> {
            t.shot("b-golden");
            breath = left();
            t.check("both sides know", Murk.golden(t.mc.level) && t.server(p -> Murk.golden(p.level())), "");
            t.check("it does no harm", thickness(0, 1.6) == 0 && breath > 5990, breath);
        }).at(111, () -> {
            fog(OUTSIDE, 34);
            t.server(p -> {
                Murk.turnGolden(p.server);
                return null;
            });
        }).at(165, () -> t.shot("c-from-outside")).at(166, () -> {
            fog(0, 60);
            t.server(p -> {
                Murk.turnGolden(p.server);
                return null;
            });
            time(18000);
        }).at(215, () -> t.shot("d-at-night")).at(216, this::end);
    }
}
