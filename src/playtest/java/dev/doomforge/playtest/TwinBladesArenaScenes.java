package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormRun;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.combat.net.CriticalPayload;
import dev.doomforge.combat.server.ServerCombat;
import dev.doomforge.combat.server.ServerForms;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.progress.core.Ability;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The forms of the twin blades branch together with the new core: what neither shows alone. */
final class TwinBladesArenaScenes {
    /** No press of the player gets this far. */
    private static final int FORGED = 9000;

    private final Playtest t;
    private final Options keys;
    private final TwinBladesScenes forms;
    private final List<String> mine = new ArrayList<>();
    private final List<String> served = new ArrayList<>();
    private long mineAt;
    private long servedAt;
    private Mob foe;
    /** What the server does at the end of each of its ticks: the scene sees some of them two at a time. */
    private volatile Consumer<ServerPlayer> eachTick;
    /** How far into its form the player was when they last saw it go on: any news after that is of this tick. */
    private long heard;

    TwinBladesArenaScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
        forms = new TwinBladesScenes(t);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            Consumer<ServerPlayer> job = eachTick;
            if (job != null && !e.getServer().getPlayerList().getPlayers().isEmpty()) {
                job.accept(e.getServer().getPlayerList().getPlayers().getFirst());
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            FormRun mine = eachTick == null || t.player() == null ? null : CombatAttachments.data(t.player()).form;
            if (mine != null && mine.active()) {
                heard = AnimClock.ticks() - mine.startedAt();
            }
        });
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        for (boolean core : new boolean[] {false, true}) {
            all.addAll(List.of(jumpInCrossing(core), refusedNearTheEnd(core)));
        }
        for (int late : new int[] {0, 2, 6}) {
            all.addAll(List.of(formThenCritical(late), oneStorm(late), parryCounterCritical(late)));
        }
        all.addAll(List.of(counterAfterRefused(), bouncedAsItIsCut()));
        return Scene.tagged("core", "c0", all);
    }

    private static Ability[] known(Ability... more) {
        Ability[] all = Arrays.copyOf(TwinBladesScenes.ALL, TwinBladesScenes.ALL.length + more.length);
        System.arraycopy(more, 0, all, TwinBladesScenes.ALL.length, more.length);
        return all;
    }

    /** Over a gap, the counter carries the player: a press of the jump is not one off an edge, nor a second one in the air. */
    private Scene jumpInCrossing(boolean core) {
        boolean[] jumped = new boolean[2];
        int[] spent = new int[2];
        boolean[] air = new boolean[1];
        return forms.scene("join-jump-in-crossing", core, known(Ability.DOUBLE_JUMP)).at(-10, () -> {
            Arrays.fill(jumped, false);
            Arrays.fill(spent, 0);
            air[0] = false;
            forms.on(p -> {
                BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
                fill(p, feet.offset(-1, 0, -1), feet.offset(1, 2, 0), Blocks.STONE);
                fill(p, feet.offset(-1, 0, 4), feet.offset(1, 2, 7), Blocks.STONE);
            });
            foe = forms.husk(4, 0);
            forms.on(p -> {
                foe.moveTo(t.x, t.y + 3, t.z + 4, 180, 0);
                foe.setHealth(foe.getMaxHealth());
                p.teleportTo(t.x, t.y + 3, t.z);
            });
        }).at(-9, () -> t.film(new Vec3(t.x + 7, t.y + 6, t.z + 3), new Vec3(t.x, t.y + 3.5, t.z + 3))).at(-2, () -> t.press(keys.keyUse))
                .at(0, () -> forms.on(p -> {
                    p.invulnerableTime = 0;
                    foe.doHurtTarget(p);
                })).at(5, () -> {
                    t.holdLook = false;
                    t.tap(keys.keyAttack);
                }).at(7, () -> {
                    t.check("the counter begins", forms.form() == Form.COUNTER_EDGE && forms.serverActive(), forms.form());
                    t.tap(keys.keyJump);
                }).at(9, () -> t.tap(keys.keyJump)).during(6, 20, () -> {
                    air[0] |= forms.form() != null && !t.player().onGround();
                    seen(t.player(), jumped, spent, 0);
                    forms.on(p -> seen(p, jumped, spent, 1));
                }).shots(t, 6, 7, 8, 9, 10, 11, 12, 14, 16, 18).at(21, () -> {
                    t.check("there was a gap", air[0], "");
                    t.check("nobody jumped", !jumped[0] && !jumped[1], jumped[0] + " here, " + jumped[1] + " there");
                    t.check("nor spent the jump in the air", spent[0] == 0 && spent[1] == 0, spent[0] + " here, " + spent[1] + " there");
                    t.check("behind the enemy", t.player().getZ() > foe.getZ() + 0.8, t.player().position().subtract(foe.position()));
                    forms.lost("the cut lands", foe, 1.8F);
                    t.release(keys.keyUse);
                    BlockPos feet = BlockPos.containing(t.x, t.y, t.z); // Further than what is put in order between scenes.
                    forms.on(p -> fill(p, feet.offset(-1, 0, -1), feet.offset(1, 2, 7), Blocks.AIR));
                });
    }

    private static void fill(ServerPlayer player, BlockPos from, BlockPos to, Block block) {
        BlockPos.betweenClosed(from, to).forEach(b -> player.level().setBlockAndUpdate(b, block.defaultBlockState()));
    }

    private static void seen(Player player, boolean[] jumped, int[] spent, int side) {
        jumped[side] |= CombatAttachments.data(player).feet.jumping();
        spent[side] = Math.max(spent[side], MobilityAttachments.state(player).airJumpsUsed());
    }

    /** What only a client that lies asks for: a critical that is worth nothing, in the last ticks of a form. */
    private Scene refusedNearTheEnd(boolean core) {
        int[] left = new int[1];
        return forms.scene("join-refused-near-the-end", core, TwinBladesScenes.ALL).at(-10, () -> {
            foe = forms.husk(2, 0);
            left[0] = -1;
        }).at(0, () -> t.press(keys.keyUse)).at(4, () -> t.tap(keys.keyAttack)).during(5, 24, () -> forms.on(p -> {
            CombatData data = CombatAttachments.data(p);
            long now = p.level().getGameTime();
            if (left[0] < 0 && data.form.active() && data.form.left(now) <= 2) {
                left[0] = (int) data.form.left(now);
                ServerCombat.onCritical(p, new CriticalPayload(FORGED, 0, CriticalPayload.NOBODY, 0));
                t.check("the form goes on", data.form.active() && data.form.left(now) == left[0], data.form.active());
            }
        })).at(25, () -> {
            t.check("it was asked for", left[0] > 0, left[0]);
            forms.lost("the two blades, and nothing else", foe, 1.6F);
            t.release(keys.keyUse);
        });
    }

    /** The new core with a slow connection, writing down what each side plays. */
    private Scene late(String name, int late, int last) {
        return forms.scene("join-" + name + (late > 0 ? "-late-" + late : ""), true, TwinBladesScenes.ALL).tags("red").at(-10, () -> {
            foe = forms.husk(2, 0);
            mine.clear();
            served.clear();
            mineAt = servedAt = Long.MIN_VALUE;
        }).at(-9, () -> t.orbit(130, 12, 5)).at(-3, () -> Lag.set(t, late)).during(0, last, () -> {
            mineAt = write(t.player(), mine, mineAt);
            forms.on(p -> servedAt = write(p, served, servedAt));
        }).at(last, () -> {
            Lag.set(t, 0);
            ArenaSettings.newCore(false);
        });
    }

    private static long write(Player player, List<String> played, long last) {
        CombatData data = CombatAttachments.data(player);
        long at = data.form.active() ? data.form.startedAt() : data.combo.active() ? data.combo.hitStart() : last;
        if (at != last) {
            played.add(data.form.active() ? data.form.form().name() : data.combo.move().name());
        }
        return at;
    }

    private void played(String... strikes) {
        t.check("what the player sees", mine.equals(List.of(strikes)), mine);
        t.check("and the server plays", served.equals(List.of(strikes)), served);
    }

    /** Somebody open, and the guard up: first the form, and then the critical that they were open for. */
    private Scene formThenCritical(int late) {
        return late("form-then-critical", late, 60).at(0, () -> {
            forms.on(p -> {
                Stagger.apply(foe, 80);
                Stagger.open(foe);
            });
            t.press(keys.keyUse);
        }).at(12, () -> t.tap(keys.keyAttack)).at(16, () -> t.release(keys.keyUse)).at(20, () -> t.tap(keys.keyAttack))
                .shots(t, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 32, 36).at(59, () ->
                        played(Form.STEEL_CROSS.name(), Move.CRITICAL.name()));
    }

    /** A parry, the counter as soon as the player knows of it, and the critical on whoever the parry left open. */
    private Scene parryCounterCritical(int late) {
        boolean[] did = new boolean[3];
        return late("parry-counter-critical", late, 70).at(-10, () -> Arrays.fill(did, false)).at(0, () -> t.press(keys.keyUse)).during(1, 40, () -> {
            forms.on(p -> {
                if (!did[0] && CombatAttachments.data(p).guard.held()) {
                    did[0] = true;
                    p.invulnerableTime = 0;
                    foe.doHurtTarget(p);
                }
            });
            CombatData data = CombatAttachments.data(t.player());
            if (!did[1] && data.defendedBy == foe.getId()) {
                did[1] = true;
                t.holdLook = false; // The counter turns to the enemy by itself.
                t.tap(keys.keyAttack);
            } else if (did[1] && !did[2] && data.form.active() && data.form.form() == Form.COUNTER_EDGE
                    && data.form.left(AnimClock.ticks()) <= 3) {
                did[2] = true;
                t.release(keys.keyUse);
                t.tap(keys.keyAttack);
            }
        }).shots(t, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 34).at(69, () ->
                played(Form.COUNTER_EDGE.name(), Move.CRITICAL.name()));
    }

    /**
     * The streak is gone and the player does not know yet, so they see a storm that never begins on the server. Once it is
     * taken back they cover themselves, parry, and click before they hear of the parry: the counter comes out.
     */
    private Scene counterAfterRefused() {
        int[] step = new int[1];
        boolean[] struck = new boolean[1];
        boolean[] lowered = new boolean[1];
        return late("counter-after-refused", 2, 50).at(-10, () -> {
            step[0] = 0;
            struck[0] = lowered[0] = false;
        }).at(-9, forms::charge).at(-5, () -> t.press(keys.keyUse)).at(0, () -> {
            forms.on(p -> CombatAttachments.data(p).streak.lose());
            t.tap(keys.keyAttack);
        }).at(2, () -> t.release(keys.keyUse)).during(1, 40, () -> {
            if (step[0] == 0 && forms.form() == Form.EDGE_STORM) {
                step[0] = 1;
            } else if (step[0] == 1 && forms.form() == null) {
                step[0] = 2;
                t.holdLook = false; // The counter turns to the enemy by itself.
                t.press(keys.keyUse);
            } else if (step[0] == 2) {
                step[0] = 3;
                t.tap(keys.keyAttack);
            }
            forms.on(p -> {
                boolean held = CombatAttachments.data(p).guard.held();
                lowered[0] |= !held;
                if (lowered[0] && held && !struck[0]) { // The new press, and not the one of the storm.
                    struck[0] = true;
                    p.invulnerableTime = 0;
                    foe.doHurtTarget(p);
                }
            });
        }).shots(t, 1, 3, 5, 7, 9, 11, 12, 13, 14, 15, 16, 17, 18, 20, 22, 26).at(49, () -> {
            t.check("a storm that only the player saw, and the counter", mine.equals(List.of(Form.EDGE_STORM.name(), Form.COUNTER_EDGE.name())), mine);
            t.check("the blow was parried", t.server(p -> CombatAttachments.data(p).guard.lastParry()) != Parry.NONE, "");
            t.check("which is all that the server plays", served.equals(List.of(Form.COUNTER_EDGE.name())), served);
            t.release(keys.keyUse);
        });
    }

    /**
     * The server hears that the player has cut the form a moment before its own blow, as when the connection falters: the
     * blow lands at once, on a guard. Both sides wait for the end of that form and for what the guard adds. The player
     * owes no more than {@link CombatData#FORM_DEBT_TICKS} of a form from when they hear of it.
     */
    private Scene bouncedAsItIsCut() {
        long[] began = new long[2];
        long[] free = new long[2];
        Sparring[] guarded = new Sparring[1];
        int contact = FormSpec.of(Form.STEEL_CROSS).contacts().getFirst().tick();
        return forms.scene("join-bounced-as-it-is-cut", true, TwinBladesScenes.ALL).at(-10, () -> {
            Arrays.fill(began, -1);
            Arrays.fill(free, -1);
            guarded[0] = t.server(p -> {
                Sparring mob = new Sparring(p.serverLevel());
                mob.setNoAi(true);
                mob.setPersistenceRequired();
                mob.answer = BlowResult.BLOCKED;
                mob.moveTo(t.x, t.y, t.z + 2, 180, 0);
                mob.setYHeadRot(180);
                p.serverLevel().addFreshEntity(mob);
                return mob;
            });
            heard = -1;
            int before = contact - 1;
            eachTick = p -> {
                CombatData there = CombatAttachments.data(p);
                long now = p.level().getGameTime();
                if (began[1] < 0 && there.form.active() && now - there.form.startedAt() == before) {
                    began[1] = there.form.startedAt();
                    ServerForms.cutShort(p);
                    free[1] = freeFrom(there.combo, now) - began[1];
                }
            };
        }).at(-9, () -> t.orbit(130, 12, 5)).at(0, () -> t.press(keys.keyUse)).at(4, () -> t.tap(keys.keyAttack)).during(4, 30, () -> {
            CombatData data = CombatAttachments.data(t.player());
            if (data.form.active()) {
                began[0] = data.form.startedAt();
            } else if (began[0] >= 0 && free[0] < 0) {
                free[0] = freeFrom(data.combo, AnimClock.ticks()) - began[0];
            }
        }).shots(t, 5, 7, 8, 9, 10, 11, 12, 14, 16, 20).at(31, () -> {
            forms.on(p -> eachTick = null);
            int form = FormSpec.of(Form.STEEL_CROSS).duration();
            int waits = form + GuardConfig.guard().bounceTicks();
            long mine = Math.min(form, heard + CombatData.FORM_DEBT_TICKS) + GuardConfig.guard().bounceTicks();
            t.check("the guard was asked once", guarded[0].asked.equals(List.of("FORM LIGHT 0")), guarded[0].asked);
            t.check("the server waits for the form and the guard", free[1] == waits, free[1] + " of " + waits);
            t.check("and the player the same, since they heard", heard >= contact - 2 && free[0] == mine, free[0] + " of " + mine + ", heard on " + heard);
            t.release(keys.keyUse);
        });
    }

    private static long freeFrom(ComboState combo, long now) {
        long at = now;
        while (combo.owes(at)) {
            at++;
        }
        return at;
    }

    /** A dash cuts the storm that took the streak. Until the server says so it still looks full, and it is not. */
    private Scene oneStorm(int late) {
        double[] away = new double[1];
        Mob[] next = new Mob[1];
        return late("one-storm", late, 60).at(-8, () -> {
            forms.charge();
            next[0] = forms.husk(7, 0); // The dash goes past the first one, and ends in front of this one.
        }).at(0, () -> t.press(keys.keyUse)).at(8, () -> t.tap(keys.keyAttack)).at(11, () -> {
                    t.press(keys.keyUp);
                    t.tap(MobilityKeys.DASH);
                }).at(12, () -> t.release(keys.keyUp)).at(14, () -> t.tap(keys.keyAttack))
                .at(17, () -> away[0] = next[0].getZ() - t.player().getZ())
                .shots(t, 8, 10, 12, 14, 16, 18, 20, 22, 24, 28, 32).at(59, () -> {
                    t.check("somebody within reach of a second one", away[0] > 0.5 && away[0] < 3.2, away[0]);
                    t.check("one storm for the player", mine.stream().filter(Form.EDGE_STORM.name()::equals).count() == 1, mine);
                    t.check("the same as the server", mine.equals(served), served);
                    t.release(keys.keyUse);
                });
    }
}
