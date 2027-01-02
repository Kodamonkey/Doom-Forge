package dev.doomforge.playtest;

import com.mojang.serialization.Dynamic;
import dev.doomforge.foe.Alertness;
import dev.doomforge.foe.Blindness;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.core.Awareness.State;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.murk.HeldBreath;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.murk.client.ClientBreath;
import dev.doomforge.murk.core.Blotch;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.ruin.Fires;
import dev.doomforge.ruin.RuinRegistry;
import dev.doomforge.ruin.foundry.FoundryBlocks;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Gift;
import dev.doomforge.sorcery.client.SorceryKeys;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The gift of the breath: what a blow does to fires and to eyes, what holding it takes from the feet, and what it costs. */
final class BreathScenes {
    private static final float FULL = 6000;
    private static final float A_QUARTER = 1500;
    /** What comes back while the news of a blow travels, and a little more. */
    private static final float A_MOMENT = 120;

    private final Playtest t;
    private Mob foe;
    private Mob other;
    private Vec3 from;
    private long began;
    private float before;
    private double heard;
    private final List<String> seen = new ArrayList<>();

    BreathScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(flames(), bounds(), oldFires(), magic(true), magic(false).tags("c0"), held(), cut(), paused(), steps(), fog(),
                notLearnt("gift"), notLearnt("saga").tags("c0"), ashInAFight(), ashAndGone(), ashOnTheCalm(), ashBeforeTheShout(), hardOnes(),
                creeper(), ashToday()));
        all.add(pair().tags("pair", "red"));
        return Scene.tagged("sombra", "c1", all);
    }

    // ---- What the scenes share

    private Scene scene(String name, Stealth stealth) {
        return new Scene(name).at(-11, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.stealth(stealth);
            seen.clear();
            change(p -> {
                Gifts.lend(p, List.of(Gift.BREATH));
                MurkWorld.reset(p.server);
            });
            breathe(FULL);
        });
    }

    private void change(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    private void breathe(float ticks) {
        change(p -> {
            MurkAttachments.breath(p).letGo();
            MurkAttachments.breath(p).set(ticks);
            p.syncData(MurkAttachments.BREATH);
        });
    }

    private float left() {
        return t.server(p -> MurkAttachments.breath(p).left());
    }

    private boolean holds() {
        return t.server(HeldBreath::holds);
    }

    private BlockPos at(int left, int up, int ahead) {
        return BlockPos.containing(t.x + left, t.y + up, t.z + ahead);
    }

    private void put(int left, int up, int ahead, BlockState state) {
        change(p -> p.serverLevel().setBlockAndUpdate(at(left, up, ahead), state));
    }

    private BlockState block(int left, int up, int ahead) {
        return t.server(p -> p.serverLevel().getBlockState(at(left, up, ahead)));
    }

    private boolean lit(int left, int up, int ahead) {
        return block(left, up, ahead).getValue(Fires.LIT);
    }

    private static BlockState brazier() {
        return RuinRegistry.BRAZIER.get().defaultBlockState();
    }

    private static BlockState forge(boolean lit) {
        return ProgressRegistry.FORGE.get().defaultBlockState().setValue(ForgeBlock.LIT, lit);
    }

    private void place(double left, double up, double ahead) {
        change(p -> p.teleportTo(p.serverLevel(), t.x + left, t.y + up, t.z + ahead, 0, 0));
    }

    /** Its back to the starting point, or looking there. It does not stroll. */
    private <T extends Mob> T mob(EntityType<T> type, double ahead, boolean faces) {
        return t.server(p -> {
            T mob = type.create(p.serverLevel());
            float yaw = faces ? 180 : 0;
            mob.setPersistenceRequired();
            mob.moveTo(t.x, t.y, t.z + ahead, yaw, 0);
            mob.setYHeadRot(yaw);
            mob.setYBodyRot(yaw);
            mob.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal || goal instanceof RandomLookAroundGoal);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    private State state(Mob mob) {
        return t.server(p -> Alertness.state(mob, p));
    }

    private double knows(Mob mob) {
        return t.server(p -> Alertness.suspicion(mob, p));
    }

    private boolean blind(Mob mob) {
        return t.server(p -> Blindness.active(mob));
    }

    private Object hunts(Mob mob) {
        return t.server(p -> mob.getTarget() == p);
    }

    private boolean strikes(Mob mob) {
        return t.server(p -> FoeMove.of(mob) != null);
    }

    private void blow() {
        t.tap(ClientBreath.KEY);
    }

    // ---- Fires

    private Scene flames() {
        return scene("breath-flames", Stealth.OFF).at(-10, () -> {
            put(0, 0, 3, brazier());
            put(1, 0, 3, FoundryBlocks.LAMP.get().defaultBlockState());
            put(-1, 0, 3, brazier().setValue(Fires.PLACED, true));
            put(1, 1, 3, forge(true));
            put(-1, 1, 3, forge(false));
            put(0, 0, 2, Blocks.CAMPFIRE.defaultBlockState());
        }).at(-1, () -> t.shot("before")).at(0, () -> {
            before = left();
            blow();
        }).at(3, () -> t.shot("puff")).at(7, () -> {
            t.check("a blow takes a quarter", before == FULL && Math.abs(left() - FULL + A_QUARTER) <= A_MOMENT, before + " " + left());
            t.check("the brazier goes out, and gives no light", !lit(0, 0, 3) && block(0, 0, 3).getLightEmission() == 0, block(0, 0, 3));
            t.check("so does the lamp", !lit(1, 0, 3), block(1, 0, 3));
            t.check("the one that somebody put there does not", lit(-1, 0, 3), block(-1, 0, 3));
            t.check("nor does a forge", block(1, 1, 3).equals(forge(true)), block(1, 1, 3));
            t.check("nor is a cold one lit", block(-1, 1, 3).equals(forge(false)), block(-1, 1, 3));
            t.check("nor does Minecraft's own fire go out", block(0, 0, 2).getValue(CampfireBlock.LIT), block(0, 0, 2));
            t.check("both will come back", t.server(p -> p.serverLevel().getBlockTicks().hasScheduledTick(at(0, 0, 3), RuinRegistry.BRAZIER.get())
                    && p.serverLevel().getBlockTicks().hasScheduledTick(at(1, 0, 3), FoundryBlocks.LAMP.get())), "");
            t.shot("after");
        }).at(20, () -> t.shot("later")).at(22, () -> {
            change(p -> {
                for (BlockPos pos : List.of(at(0, 0, 3), at(1, 0, 3))) {
                    p.serverLevel().getBlockState(pos).tick(p.serverLevel(), pos, p.getRandom());
                }
            });
            t.check("and they do", lit(0, 0, 3) && lit(1, 0, 3), "");
        }).at(24, () -> t.shot("back")).at(26, () -> {
            change(p -> p.serverLevel().destroyBlock(at(-1, 0, 3), false));
            t.give(0, new ItemStack(RuinRegistry.BRAZIER.get()));
            t.pitch = 30;
        }).at(30, () -> {
            change(p -> p.serverLevel().setBlockAndUpdate(at(0, 0, 2), Blocks.AIR.defaultBlockState()));
            t.tap(t.mc.options.keyUse);
        }).at(34, () -> t.check("whoever puts one down marks it as theirs", block(0, 0, 2).is(RuinRegistry.BRAZIER.get())
                && block(0, 0, 2).getValue(Fires.PLACED), block(0, 0, 2)));
    }

    /** Four blocks, ahead, and nothing in between. */
    private Scene bounds() {
        return scene("breath-reach", Stealth.OFF).at(-10, () -> {
            put(-2, 1, 3, brazier());
            put(0, 1, 5, brazier());
            put(0, 1, -2, brazier());
            put(2, 1, 3, brazier());
            put(2, 1, 2, Blocks.GLASS.defaultBlockState());
            put(1, 1, 2, Blocks.GLASS.defaultBlockState());
        }).at(0, this::blow).at(3, () -> t.shot("puff")).at(6, () -> {
            t.check("to one side, it reaches", !lit(-2, 1, 3), "");
            t.check("five blocks away it does not", lit(0, 1, 5), "");
            t.check("nor behind", lit(0, 1, -2), "");
            t.check("nor through glass", lit(2, 1, 3), "");
        });
    }

    /** As a world saved before this wrote them down. */
    private Scene oldFires() {
        return scene("breath-old-fires", Stealth.OFF).at(0, () -> {
            BlockState brazier = saved("{Name:\"doomforge:brazier\"}");
            t.check("a brazier of before is lit, and of nobody", brazier.equals(brazier()) && brazier.getValue(Fires.LIT)
                    && !brazier.getValue(Fires.PLACED), brazier);
            BlockState lamp = saved("{Name:\"doomforge:foundry_lamp\",Properties:{lit:\"true\"}}");
            t.check("so is a lamp", lamp.getValue(Fires.LIT) && !lamp.getValue(Fires.PLACED), lamp);
            BlockState cold = saved("{Name:\"doomforge:foundry_lamp\",Properties:{lit:\"false\"}}");
            t.check("and a cold one is cold", !cold.getValue(Fires.LIT) && !cold.getValue(Fires.PLACED), cold);
        });
    }

    private static BlockState saved(String text) {
        try {
            CompoundTag tag = TagParser.parseTag(text);
            return BlockState.CODEC.parse(new Dynamic<>(NbtOps.INSTANCE, tag)).getOrThrow();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Repulsion and Discharge: with the saga or the shadow they put flames out; without either, as always. */
    private Scene magic(boolean on) {
        return new Scene(on ? "breath-spells" : "breath-spells-off").at(-11, () -> ArenaSettings.stealth(on ? Stealth.ALL : Stealth.OFF)).at(-10, () -> {
            put(1, 0, 4, brazier()); // Not in front of the far one.
            put(3, 0, -2, brazier());
            put(-3, 0, 1, brazier().setValue(Fires.PLACED, true));
            put(0, 0, 6, brazier());
        }).at(-1, () -> t.shot("before")).at(0, () -> t.tap(SorceryKeys.REPULSION)).at(8, () -> {
            t.check(on ? "a repulsion puts out those around" : "a repulsion does nothing to them", lit(1, 0, 4) != on && lit(3, 0, -2) != on,
                    lit(1, 0, 4) + " " + lit(3, 0, -2));
            t.check("not somebody's own", lit(-3, 0, 1), "");
            t.check("nor one further than five blocks", lit(0, 0, 6), "");
            t.shot("repulsion");
        }).at(30, () -> t.shot("hands-down")).at(32, () -> {
            change(p -> p.serverLevel().destroyBlock(at(1, 0, 4), false));
            t.pitch = 11;
        }).at(40, () -> t.press(SorceryKeys.BOLT)).at(42, () -> t.release(SorceryKeys.BOLT)).at(60, () -> {
            t.check(on ? "a discharge puts out the one it hits" : "nor does a discharge", lit(0, 0, 6) != on, lit(0, 0, 6));
            t.shot("discharge");
        });
    }

    // ---- What holding it costs

    private Scene held() {
        return scene("breath-held", Stealth.OFF).at(0, () -> t.press(ClientBreath.KEY)).at(3, () -> t.check("not yet", !holds(), ""))
                .until(8, "it is held", 10, this::holds).at(8, () -> {
                    began = t.server(p -> p.level().getGameTime());
                    before = left();
                    t.check("a held key blows nothing", before > FULL - A_MOMENT, before);
                }).at(60, () -> t.shot("half")).until(100, "it ends by itself", 260, () -> !holds()).at(100, () -> {
                    long took = t.server(p -> p.level().getGameTime()) - began;
                    t.check("after twelve seconds", Math.abs(took - 240 * before / FULL) <= 3, took);
                    t.check("with nothing left", left() < 60, left());
                    before = t.health(t.player());
                }).at(104, () -> t.shot("empty")).at(106, () -> t.release(ClientBreath.KEY)).at(110, () -> {
                    before = left();
                    blow();
                }).at(113, () -> {
                    t.check("and then there is nothing to blow", left() > before, before + " " + left());
                    t.shot("refused");
                    began = t.server(p -> p.level().getGameTime());
                    before = left();
                }).at(153, () -> t.check("it comes back whole in half a minute", Math.abs((left() - before) / (t.server(p -> p.level().getGameTime()) - began)
                        - FULL / 600) < 0.5, left() - before)).at(154, () -> t.check("nobody was hurt", t.health(t.player()) == 20, ""));
    }

    /** What makes them let go. The key is still down: it takes another press. */
    private Scene cut() {
        Scene scene = scene("breath-cut", Stealth.OFF).at(-10, () -> t.give(0, new ItemStack(Items.IRON_SWORD)));
        int at = 0;
        for (Object[] each : new Object[][] {
                {"a dash", (Runnable) () -> t.tap(MobilityKeys.DASH)},
                {"a strike", (Runnable) () -> t.tap(t.mc.options.keyAttack)},
                {"a wound", (Runnable) () -> change(p -> p.hurt(p.damageSources().generic(), 1))},
                {"a blow", (Runnable) () -> {
                    t.release(ClientBreath.KEY);
                    blow();
                }},
                {"a screen", (Runnable) () -> t.mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(t.player()))}}) {
            scene.at(at, () -> {
                breathe(FULL);
                t.press(ClientBreath.KEY);
            }).at(at + 10, () -> {
                seen.add(each[0] + ": " + holds());
                ((Runnable) each[1]).run();
            }).at(at + 20, () -> {
                boolean now = holds();
                t.check(each[0] + " ends it, and it does not begin again by itself", seen.getLast().endsWith("true") && !now, seen.getLast() + " " + now);
                t.mc.setScreen(null);
                t.release(ClientBreath.KEY);
            });
            at += 40;
        }
        return scene;
    }

    /** The world stands still under the menu, and the key comes up there: once back, nobody holds anything. */
    private Scene paused() {
        return scene("breath-paused", Stealth.OFF).at(0, () -> t.press(ClientBreath.KEY)).at(10, () -> {
            t.check("it is held", holds(), "");
            // As the keyboard does it, once the ticks of a frame are over: the next tick already finds the world still.
            NeoForge.EVENT_BUS.addListener(new Consumer<RenderFrameEvent.Post>() {
                @Override
                public void accept(RenderFrameEvent.Post event) {
                    NeoForge.EVENT_BUS.unregister(this);
                    t.mc.pauseGame(false);
                }
            });
        }).at(14, () -> t.check("the world stands still", t.mc.isPaused(), "")).at(20, () -> {
            t.release(ClientBreath.KEY);
            t.mc.setScreen(null);
        }).at(30, () -> {
            t.check("and they hold it no more", !t.mc.isPaused() && !holds(), holds());
            t.check("and it comes back", left() > FULL - 200, left());
        });
    }

    /** Main risk of the gift: the air that gets them out of the fog. */
    private Scene fog() {
        return scene("breath-fog", Stealth.OFF).at(-10, () -> change(p -> MurkWorld.force(p.server, new Blotch(t.x, t.z, 30, t.y - 6, t.y + 12))))
                .at(0, () -> {
                    breathe(1600);
                    t.press(ClientBreath.KEY);
                }).until(8, "it is held", 10, this::holds).at(12, () -> t.shot("held")).until(14, "it ends by itself", 60, () -> !holds()).at(14, () -> {
                    before = left();
                    t.check("with the last minute untouched", before <= 1200 && before > 1190, before);
                }).at(16, () -> {
                    t.release(ClientBreath.KEY);
                    blow();
                }).at(20, () -> t.shot("refused")).at(24, () -> {
                    t.check("it cannot be blown away either", before - left() < 14 && left() > 1180, before + " " + left());
                    breathe(2650);
                }).at(27, this::blow).at(32, () -> {
                    t.check("not even when only part of it is of that minute", left() > 2600, left());
                    breathe(2800);
                }).at(36, this::blow).at(41, () -> {
                    t.check("what is left over is", left() < 1300 && left() > 1200, left());
                    t.check("the fog is still there", t.server(p -> Murk.inside(p.level(), p.getEyePosition())), "");
                    t.check("and nobody was hurt", t.health(t.player()) == 20, t.health(t.player()));
                    change(p -> MurkWorld.reset(p.server));
                }).at(50, () -> breathe(FULL));
    }

    private Scene notLearnt(String what) {
        return scene("breath-without-" + what, Stealth.OFF).at(-10, () -> {
            if (what.equals("gift")) {
                change(Gifts::giveBack);
            } else {
                ArenaSettings.saga(false);
            }
            put(0, 0, 3, brazier());
        }).at(0, this::blow).at(6, () -> t.press(ClientBreath.KEY)).at(20, () -> {
            t.check("the key does nothing", lit(0, 0, 3) && !holds() && left() == FULL, lit(0, 0, 3) + " " + left());
            t.shot("nothing");
        });
    }

    // ---- What is heard

    /** The same walk, run and falls behind the same back, twice: with the breath held and without. */
    private Scene steps() {
        Scene scene = scene("breath-steps", Stealth.ALL);
        leg(scene, 0, true);
        leg(scene, 140, false);
        return scene;
    }

    private void leg(Scene scene, int at, boolean held) {
        String how = held ? "held: " : "not held: ";
        scene.during(at + 1, at + 127, this::listen).at(at, () -> {
            heard = 0;
            place(0, 0, -34);
            foe = still(-27.5, 2.5);
            hold(held);
        }).at(at + 8, () -> t.press(t.mc.options.keyUp)).at(at + 24, () -> t.release(t.mc.options.keyUp)).at(at + 27, () -> {
            quiet(how + "walking", held, 1);
            change(p -> foe.discard());
            t.release(ClientBreath.KEY);
            place(0, 0, -44);
            foe = still(-24, 2.5);
        }).at(at + 30, () -> {
            breathe(FULL);
            t.press(t.mc.options.keyUp);
            t.press(t.mc.options.keySprint); // The key of the dash too: it is held once they run.
        }).at(at + 39, () -> hold(held)).at(at + 48, () -> {
            t.check(how + "they run", t.player().isSprinting() && holds() == held, t.player().isSprinting() + " " + holds());
            t.tap(t.mc.options.keyJump);
        }).at(at + 64, () -> {
            t.release(t.mc.options.keyUp);
            t.release(t.mc.options.keySprint);
        }).at(at + 68, () -> {
            t.check(how + "still behind it", t.player().getZ() - t.z < -24.5 && t.player().getZ() - t.z > -32, t.player().getZ() - t.z);
            quiet(how + "running and jumping", held, 1);
            change(p -> foe.discard());
            place(0, 4.2, -26);
            foe = still(-24, 2.5);
        }).at(at + 88, () -> {
            quiet(how + "coming down from four blocks", held, 30);
            t.check(how + "it hurt, and that ends it", t.health(t.player()) < 20 && !holds(), t.health(t.player()));
            t.release(ClientBreath.KEY);
        }).at(at + 92, () -> {
            breathe(FULL);
            change(p -> {
                foe.discard();
                p.setHealth(20);
            });
            heard = 0;
            place(0, 9.2, -26);
            foe = still(-24, 2.5);
            hold(held);
        }).at(at + 128, () -> {
            quiet(how + "coming down from nine", false, 30);
            t.release(ClientBreath.KEY);
            change(p -> {
                foe.discard();
                p.setHealth(20);
            });
        });
    }

    private void hold(boolean held) {
        if (held) {
            t.press(ClientBreath.KEY);
        }
    }

    /** What it knew when it first knew something: whoever hears turns round, and then it sees. */
    private void listen() {
        if (heard == 0) {
            heard = knows(foe);
        }
    }

    /** Never more than what is only heard: if it saw them, the scene is wrong. */
    private void quiet(String what, boolean held, double atLeast) {
        double knows = heard;
        heard = 0;
        t.check(what + (held ? " is not heard" : " is heard"), held ? knows == 0 : knows >= atLeast && knows <= Awareness.HEARD_AT_MOST, knows);
    }

    /** Its back to whoever comes from behind the starting point; it neither walks nor turns. */
    private Mob still(double ahead, double left) {
        return t.server(p -> {
            Mob mob = EntityType.HUSK.create(p.serverLevel());
            mob.setPersistenceRequired();
            mob.moveTo(t.x + left, t.y, t.z + ahead, 0, 0);
            mob.setYHeadRot(0);
            mob.setYBodyRot(0);
            mob.goalSelector.removeAllGoals(goal -> true);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    // ---- Eyes

    /** It stands where it is, begins nothing, and goes on if they are still before it. */
    private Scene ashInAFight() {
        return scene("breath-ash-fight", Stealth.ALL).at(-6, () -> foe = mob(EntityType.HUSK, 3.6, true)).at(0, () -> {
            change(p -> Alertness.reveal(foe, p));
            blow();
        }).at(4, () -> {
            from = foe.position();
            t.check("it is blind, and still in the fight", blind(foe) && state(foe) == State.FIGHT, state(foe));
            t.shot("blind");
        }).during(5, 28, () -> {
            if (strikes(foe)) {
                seen.add("strikes");
            }
        }).at(12, () -> t.film(new Vec3(t.x + 2.6, t.y + 1.7, t.z + 1.4), new Vec3(t.x, t.y + 1.2, t.z + 3.2))).at(16, () -> t.shot("side")).at(18, () -> t.view(CameraType.FIRST_PERSON)).at(28, () -> {
            t.check("it does not come any nearer", foe.position().distanceTo(from) < 0.35, foe.position().distanceTo(from));
            t.check("and begins no blow", seen.isEmpty(), seen.size());
        }).at(36, () -> t.check("they are still before its eyes: it goes on", !blind(foe) && state(foe) == State.FIGHT && hunts(foe).equals(true), state(foe)))
                .until(38, "and it strikes", 80, () -> strikes(foe)).at(38, () -> t.shot("strikes"));
    }

    private Scene ashAndGone() {
        return scene("breath-ash-gone", Stealth.ALL).at(-6, () -> foe = mob(EntityType.HUSK, 3.6, true)).at(0, () -> {
            change(p -> Alertness.reveal(foe, p));
            blow();
        }).at(8, () -> place(0, 0, 8)).at(26, () -> t.check("until then it fights", state(foe) == State.FIGHT, state(foe))).at(36, () -> {
            t.check("they are behind it now: it has lost them", state(foe) == State.SEARCH && hunts(foe).equals(false), state(foe));
            t.shot("searches");
        });
    }

    private Scene ashOnTheCalm() {
        return scene("breath-ash-calm", Stealth.ALL).at(-6, () -> foe = mob(EntityType.HUSK, 3.6, false)).at(0, () -> {
            t.check("it knows nothing", state(foe) == State.CALM, state(foe));
            blow();
        }).at(4, () -> {
            t.check("now it is at sixty", knows(foe) == Awareness.GOES_TO_LOOK && state(foe) == State.DOUBT, knows(foe) + " " + state(foe));
            t.check("the brow over it says so", dev.doomforge.foe.client.SenseCues.step(foe) > 0, "");
            from = foe.position();
            place(5, 0, -8);
        }).at(28, () -> t.check("and stays there while it is blind", foe.position().distanceTo(from) < 0.35, foe.position().distanceTo(from)))
                .until(30, "then it goes to where that came from", 60, () -> foe.position().distanceTo(from) > 1.2);
    }

    private Scene ashBeforeTheShout() {
        return scene("breath-ash-shout", Stealth.ALL).at(-6, () -> {
            foe = mob(EntityType.HUSK, 3.6, false);
            other = mob(EntityType.HUSK, 13, false);
        }).at(0, () -> change(p -> Alertness.suspect(foe, p, Awareness.FULL))).at(3, () -> {
            seen.add(state(foe) + "");
            blow();
        }).at(24, () -> {
            t.check("it was about to shout, and does not", seen.getFirst().equals("STARTLED") && state(foe) == State.DOUBT, seen + " " + state(foe));
            t.check("so nobody else hears of it", knows(other) == 0, knows(other));
        });
    }

    private Scene hardOnes() {
        return scene("breath-ash-hard", Stealth.ALL).at(-6, () -> foe = mob(RivalEntities.RUNE_KNIGHT.get(), 3.6, false)).at(0, this::blow)
                .at(4, () -> {
                    t.check("a knight only blinks: it is told nothing", !blind(foe) && state(foe) == State.CALM, state(foe));
                    t.shot("knight");
                });
    }

    private Scene creeper() {
        return scene("breath-ash-creeper", Stealth.OFF).at(-6, () -> {
            foe = mob(EntityType.CREEPER, 2.6, true);
            change(p -> foe.setTarget(p));
        }).until(0, "it swells", 60, () -> t.server(p -> ((Creeper) foe).getSwellDir() > 0)).at(0, this::blow).at(6, () -> {
            t.check("it forgets to go off", foe.isAlive() && t.server(p -> ((Creeper) foe).getSwellDir() < 0), "");
            t.shot("creeper");
        }).at(24, () -> t.check("as long as it is blind", foe.isAlive() && t.server(p -> ((Creeper) foe).getSwellDir() < 0), "")).at(26, () -> change(p -> foe.discard()));
    }

    /** With the shadow off everybody sees as in Minecraft; ash is ash all the same. */
    private Scene ashToday() {
        return scene("breath-ash-today", Stealth.OFF).at(-6, () -> {
            foe = mob(EntityType.ZOMBIE, 3.6, true);
            change(p -> foe.setTarget(p));
        }).at(-1, () -> change(p -> p.serverLevel().setDayTime(18000))).at(0, this::blow).at(4, () -> from = foe.position()).during(5, 28, () -> {
            if (strikes(foe)) {
                seen.add("strikes");
            }
        }).at(28, () -> t.check("it stands still and does not strike", foe.position().distanceTo(from) < 0.35 && seen.isEmpty(),
                foe.position().distanceTo(from) + " " + seen.size())).until(30, "then it goes on", 80, () -> strikes(foe))
                .at(30, () -> t.check("against the same player", hunts(foe).equals(true), ""));
    }

    // ---- Two players

    /** The other blows and walks in silence; this one sees it. */
    private Scene pair() {
        return scene("pair-breath", Stealth.ALL).at(-10, () -> t.other().play(o -> {
            ArenaSettings.saga(true);
            ArenaSettings.stealth(Stealth.ALL);
        })).at(-9, () -> {
            t.other().server(p -> {
                Gifts.lend(p, List.of(Gift.BREATH));
                p.serverLevel().setBlock(BlockPos.containing(t.x + Other.LEFT, t.y, t.z + 3), brazier(), Block.UPDATE_ALL);
                return null;
            });
            foe = still(9, Other.LEFT + 1.5);
            t.film(new Vec3(t.x + Other.LEFT + 6, t.y + 2.4, t.z + 1.5), new Vec3(t.x + Other.LEFT, t.y + 1, t.z + 3.5));
        }).at(-3, () -> t.delay(3)).at(-1, () -> {
            other = still(2.6, Other.LEFT - 1);
            change(p -> Alertness.suspect(other, p, 10));
        }).at(0, () -> t.other().play(o -> o.tap(ClientBreath.KEY))).shots(t, 5, 7, 9, 12, 16, 30, 45, 58).at(14, () -> {
            double knows = t.other().server(p -> Alertness.suspicion(other, p));
            t.check("whoever is blinded looks for the one who blew", blind(other) && knows == Awareness.GOES_TO_LOOK, knows);
            t.check("and suspects their friend no more than before", knows(other) <= 10, knows(other));
            change(p -> other.discard());
        }).at(20, () -> {
            t.check("the fire goes out for both", !t.mc.level.getBlockState(BlockPos.containing(t.x + Other.LEFT, t.y, t.z + 3)).getValue(Fires.LIT), "");
            t.other().server(p -> {
                p.serverLevel().destroyBlock(BlockPos.containing(t.x + Other.LEFT, t.y, t.z + 3), false);
                return null;
            });
            t.other().play(o -> o.press(ClientBreath.KEY));
        }).at(36, () -> {
            t.check("held in spite of the delay", t.other().server(HeldBreath::holds), "");
            t.other().play(o -> o.press(o.mc.options.keyUp));
        }).at(62, () -> {
            t.check("and their steps are not heard", t.other().server(p -> Alertness.suspicion(foe, p)) == 0 && t.other().server(p -> p.getZ()) > t.z + 3,
                    t.other().server(p -> Alertness.suspicion(foe, p) + " " + (p.getZ() - t.z)));
            t.other().play(o -> {
                o.release(o.mc.options.keyUp);
                o.release(ClientBreath.KEY);
            });
        }).at(70, () -> {
            t.delay(0);
            t.check("until they let go", !t.other().server(HeldBreath::holds), "");
        }).at(72, () -> t.other().play(o -> ArenaSettings.standard()));
    }
}
