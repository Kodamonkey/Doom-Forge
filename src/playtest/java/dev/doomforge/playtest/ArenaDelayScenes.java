package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.StrikeOrder;
import dev.doomforge.combat.net.ComboPressPayload;
import dev.doomforge.combat.net.CriticalPayload;
import dev.doomforge.combat.net.GuardPayload;
import dev.doomforge.combat.net.ParryHeardPayload;
import dev.doomforge.combat.net.StrikeLandedPayload;
import dev.doomforge.combat.server.ServerCombat;
import dev.doomforge.combat.server.ServerGuard;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import dev.doomforge.stamina.Stamina;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.PacketDistributor;

/** The new core with a slow connection, and where its two sides could play a different strike. */
final class ArenaDelayScenes {
    private static final float HEALTH = 200;
    /** The two sides may disagree by this many ticks between two strikes. */
    private static final int AGREE = 2;

    private final Playtest t;
    private final Options keys;
    private final Played mine = new Played();
    private final Played served = new Played();
    private Sparring ahead;
    private Sparring beside;
    private boolean jumped;
    private int rolls;
    /** The least and the most that the clock of the server has been ahead of ours: a computer that stalls moves it. */
    private long behind;
    private long front;

    /** The strikes that one side has played, by its own clock. */
    private static final class Played {
        final List<Move> moves = new ArrayList<>();
        final List<Long> starts = new ArrayList<>();
        private long last;

        void clear() {
            moves.clear();
            starts.clear();
            last = Long.MIN_VALUE;
        }

        void write(Player player) {
            ComboState combo = CombatAttachments.data(player).combo;
            if (combo.active() && combo.hitStart() != last) {
                last = combo.hitStart();
                moves.add(combo.move());
                starts.add(last);
            }
        }

        List<Long> gaps() {
            return starts.stream().map(s -> s - starts.getFirst()).toList();
        }
    }

    ArenaDelayScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        for (int late : new int[] {0, 2, 5}) {
            all.addAll(List.of(onceForEach(late), keptTired(late), atTheClosedOne(late), offTheEdge(late), string(late)));
        }
        for (int late : new int[] {0, 1, 2, 6}) {
            all.add(heldAcrossParry(late));
        }
        all.addAll(List.of(boltThenAnother(0), boltThenAnother(2), brokenThenRoll(), falseEdge(), unpaidEdge(), edgeThenCritical(),
                cutOnContact("spell", 0, GearItems.VESPERITE_GREATSWORD.get(), () -> t.tap(SorceryKeys.AEGIS)),
                cutOnContact("wheel", 1, GearItems.VESPERITE_GREATSWORD.get(), () -> t.player().getInventory().selected = 1),
                cutOnContact("hotbar-key", 1, GearItems.VESPERITE_GREATSWORD.get(), () -> t.tap(keys.keyHotbarSlots[1])),
                cutOnContact("food", 1, Items.BREAD, () -> t.player().getInventory().selected = 1),
                cutOnContact("food-key", 1, Items.BREAD, () -> t.tap(keys.keyHotbarSlots[1])),
                falseLanding(),
                impatient(false), impatient(true), keptParries(), taken(5), bounced(5), corrected(0), corrected(1), corrected(2),
                correctedLater(0), correctedLater(1)));
        return Scene.tagged("red", "c1", all);
    }

    private Scene scene(String name, int late, int last) {
        return new Scene("arena-" + name + (late > 0 ? "-late-" + late : "")).at(-10, () -> {
            ArenaSettings.newCore(true);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.orbit(130, 12, 5);
            mine.clear();
            served.clear();
            ahead = null;
            beside = null;
            jumped = false;
            rolls = 0;
            behind = Long.MAX_VALUE;
            front = Long.MIN_VALUE;
        }).at(-3, () -> Lag.set(t, late)).during(0, last, () -> {
            mine.write(t.player());
            long apart = t.server(p -> {
                served.write(p);
                return p.level().getGameTime();
            }) - AnimClock.ticks();
            behind = Math.min(behind, apart);
            front = Math.max(front, apart);
        }).at(last, () -> {
            Lag.set(t, 0);
            ArenaSettings.newCore(false);
        });
    }

    /**
     * The same strikes at the same time. If the computer stalled for longer than the server forgives, nothing can be
     * said of this round, and the report says that instead: the connection is no longer the only thing that is late.
     */
    private void agree() {
        long stalled = front - behind;
        List<Long> here = mine.gaps();
        List<Long> there = served.gaps();
        boolean same = mine.moves.equals(served.moves);
        for (int i = 0; same && i < here.size(); i++) {
            same = Math.abs(here.get(i) - there.get(i)) <= AGREE;
        }
        boolean judged = stalled <= AGREE;
        t.check(judged ? "both sides play the same" : "NOT JUDGED, the computer stalled", !judged || same && !mine.moves.isEmpty(),
                mine.moves + " " + here + " here and " + served.moves + " " + there + " there, clocks " + stalled + " apart");
    }

    private Sparring sparring(double right, double front) {
        return t.server(p -> {
            Sparring mob = new Sparring(p.serverLevel());
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
            mob.setHealth(HEALTH);
            mob.moveTo(t.x - right, t.y, t.z + front, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    private void opens(Mob who) {
        t.server(p -> {
            Stagger.apply(who, 80);
            Stagger.open(who);
            return null;
        });
    }

    private boolean open(Mob who) {
        return t.server(p -> FoeMove.of(who) != null && FoeMove.of(who).open());
    }

    private Runnable click() {
        return () -> t.tap(keys.keyAttack);
    }

    /** Two clicks on somebody open: a critical, and then a strike like any other. */
    private Scene onceForEach(int late) {
        return scene("once", late, 50).at(-9, () -> ahead = sparring(0, 2)).at(0, () -> opens(ahead))
                .at(8, click()).at(16, click()).shots(t, 7, 9, 12, 14, 16, 20, 24, 28).at(48, () -> {
                    agree();
                    t.check("one critical for one opening", mine.moves.size() == 2 && mine.moves.getFirst() == Move.CRITICAL
                            && mine.moves.get(1) != Move.CRITICAL, mine.moves);
                    t.check("and it is closed", !open(ahead), "");
                    t.check("the critical has landed once", t.server(p -> ahead.asked.stream()
                            .filter(a -> a.startsWith("CRITICAL")).count()) == 1, ahead.asked);
                });
    }

    /** A click kept with a little less stamina than a critical costs: the server does not turn it into one. */
    private Scene keptTired(int late) {
        return scene("kept-tired", late, 45).at(-9, () -> ahead = sparring(0, 2)).at(0, click()).at(1, () -> t.server(p -> {
            Stamina.spend(p, Stamina.state(p).amount() - 3.8F);
            return null;
        })).at(1, () -> opens(ahead)).at(4, click()).at(43, () -> {
            agree();
            t.check("the kept click is a strike of the chain", mine.moves.equals(List.of(Move.CHAIN, Move.CHAIN)), mine.moves);
            t.check("and the opening is still there", open(ahead), "");
        });
    }

    /** The one they look at is closed, and the one beside is open. */
    private Scene atTheClosedOne(int late) {
        return scene("closed-one", late, 45).at(-9, () -> {
            t.orbit(90, 10, 5);
            ahead = sparring(0, 2);
            beside = sparring(1.4, 2);
        }).at(0, () -> opens(beside)).at(8, click()).shots(t, 7, 10, 12, 14).at(28, () -> {
            agree();
            t.check("a strike like any other", mine.moves.equals(List.of(Move.CHAIN)), mine.moves);
            t.check("which spends no opening of anybody else", open(beside), "");
        });
    }

    /** A dash off an edge, a jump two ticks after and a click: the jump is one for both. */
    private Scene offTheEdge(int late) {
        int[] clickedAt = {-1};
        return scene("edge-hit", late, 60).at(-10, () -> t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet, feet.above(2)).forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
            p.teleportTo(p.serverLevel(), t.x, t.y + 3, t.z, 0, 0);
            return null;
        })).at(0, () -> {
            clickedAt[0] = -1;
            t.press(keys.keyUp);
        }).at(1, () -> t.tap(MobilityKeys.DASH)).during(2, 30, () -> {
            if (clickedAt[0] > 0 && --clickedAt[0] == 0) {
                t.tap(keys.keyAttack);
            }
            if (!jumped && MobilityAttachments.state(t.player()).airTicks() == 2) {
                jumped = true;
                t.tap(keys.keyJump);
                clickedAt[0] = 2;
            }
        }).shots(t, 1, 3, 5, 6, 7, 8, 9, 10, 12, 14).at(31, () -> t.release(keys.keyUp)).at(58, () -> {
            t.check("it jumped just off the edge", jumped, jumped);
            agree();
        });
    }

    /** The beat, a dash that ends before somebody and its strike, an opening in the middle and clicks kept and not. */
    private Scene string(int late) {
        return scene("string", late, 80).at(-9, () -> ahead = sparring(0, 6.5)).at(0, click()).at(5, click())
                .at(18, () -> t.tap(MobilityKeys.DASH)).at(20, click()).at(24, () -> opens(ahead)).at(32, click())
                .at(40, click()).at(48, click()).shots(t, 19, 21, 23, 25, 31, 34, 36, 38, 42, 50).at(78, () -> {
                    agree();
                    t.check("with one critical", mine.moves.stream().filter(m -> m == Move.CRITICAL).count() == 1, mine.moves);
                });
    }

    /**
     * A slash that the guard cuts, a click that has to wait for it and a parry in between, which only the server sees. The
     * click comes out as soon as the player knows, on both sides, and as they know by then that the enemy is open it is a
     * critical. From too far away the news comes when the slash is over, and the click has come out as one more.
     */
    private Scene heldAcrossParry(int late) {
        boolean[] struck = new boolean[2];
        long[] knows = new long[1];
        int[] owed = new int[1];
        return scene("held-parry", late, 70).at(-9, () -> {
            t.give(0, new ItemStack(GearItems.VESPERITE_GREATSWORD.get())); // The one that has to wait the longest.
            ahead = sparring(0, 2);
            struck[0] = struck[1] = false;
            knows[0] = Long.MIN_VALUE;
        }).at(0, click()).at(2, () -> {
            owed[0] = CombatAttachments.data(t.player()).combo.hit().durationTicks();
            t.press(keys.keyUse);
        }).at(late > 2 ? 8 : 3, click()).at(9, () -> t.release(keys.keyUse)).during(2, 30, () -> {
            t.server(p -> {
                CombatData data = CombatAttachments.data(p);
                if (!struck[0] && data.guard.held() && !data.combo.active()) {
                    struck[0] = true;
                    p.invulnerableTime = 0;
                    struck[1] = ahead.doHurtTarget(p);
                }
                return null;
            });
            CombatData data = CombatAttachments.data(t.player());
            if (knows[0] == Long.MIN_VALUE && data.defendedBy == ahead.getId()) {
                knows[0] = data.defendedAt;
            }
        }).shots(t, 1, 3, 4, 5, 6, 7, 8, 10, 12, 14, 16, 18, 22).at(68, () -> {
            agree();
            t.check("the blow was parried", struck[0] && !struck[1] && ahead.parried == 1 && knows[0] > Long.MIN_VALUE, ahead.parried);
            long over = mine.starts.isEmpty() ? 0 : mine.starts.getFirst() + owed[0];
            t.check("a slash and what the click gives by then",
                    mine.moves.equals(List.of(Move.CHAIN, knows[0] < over ? Move.CRITICAL : Move.CHAIN)), mine.moves);
            t.check("which waits for nothing but the news", mine.starts.size() > 1 && mine.starts.get(1) - Math.min(knows[0], over) <= 1,
                    mine.starts + ", known at " + knows[0] + ", over at " + over);
        });
    }

    /** With a bolt waiting for the edge of a strike, the key of another held spell waits for the bolt. */
    private Scene boltThenAnother(int late) {
        return scene("bolt-then-farness", late, 30).at(-9, () -> ahead = sparring(0, 2)).at(0, () -> t.press(SorceryKeys.QUICK_1))
                .at(10, click()).at(11, () -> t.release(SorceryKeys.QUICK_1)).at(12, () -> t.press(SorceryKeys.FARNESS))
                .shots(t, 9, 11, 12, 13, 14, 15, 17, 20).at(22, () -> {
                    t.check("the bolt has left with the edge", t.server(p -> ahead.asked.stream().anyMatch(a -> a.contains("BOLT"))
                            && ahead.asked.stream().anyMatch(a -> a.contains("COMBO"))), ahead.asked);
                    t.check("and the other one is up", t.server(p -> SorceryAttachments.state(p).farnessUp()), "");
                    t.release(SorceryKeys.FARNESS);
                });
    }

    /** With the guard broken, the press of a roll is lost: it does not come when the arms are back. */
    private Scene brokenThenRoll() {
        int[] before = new int[1];
        return scene("broken-roll", 0, 80).at(-9, () -> ahead = sparring(0, 2)).at(0, () -> t.press(keys.keyUse)).at(20, () -> t.server(p -> {
            Stamina.spend(p, Stamina.state(p).amount() - 0.5F);
            p.invulnerableTime = 0;
            return ahead.doHurtTarget(p);
        })).at(22, () -> t.release(keys.keyUse)).at(23, () -> t.check("the guard is broken",
                CombatAttachments.data(t.player()).guard.broken(AnimClock.ticks()), "")).at(44, () -> t.server(p -> {
            Stamina.restore(p, 15);
            return null;
        })).at(48, this::fights).at(48, () -> t.press(keys.keyRight)).at(48, () -> t.tap(keys.keyShift)).at(54, () -> t.release(keys.keyRight))
                .during(24, 78, () -> rolls += t.player().getBbHeight() == 0.6F ? 1 : 0).at(62, () -> before[0] = rolls)
                .at(64, this::fights).at(64, () -> t.press(keys.keyRight)).at(64, () -> t.tap(keys.keyShift)).at(70, () -> t.release(keys.keyRight))
                .shots(t, 21, 24, 48, 50, 52, 54, 65, 67).at(79, () -> {
                    t.check("a roll pressed with the guard broken is lost", before[0] == 0, before[0]);
                    t.check("and one pressed later is not", rolls > 0, rolls);
                });
    }

    /** A client that says that its bolt leaves with an edge that is still far: it cuts the strike as any other. */
    private Scene falseEdge() {
        return scene("false-edge", 0, 40).at(-9, () -> ahead = sparring(0, 2)).at(0, () -> opens(ahead))
                .at(0, () -> t.press(SorceryKeys.QUICK_1)).at(12, click()).at(14, () -> {
                    t.check("the critical is on its way", t.server(ArenaDelayScenes::striking), "");
                    PacketDistributor.sendToServer(new SorceryRequestPayload(SorceryAction.CAST_ON_EDGE, Spell.BOLT, 10, 0, 0, 1));
                }).at(17, () -> t.check("the bolt cuts it", !t.server(ArenaDelayScenes::striking), ""))
                .at(17, () -> t.release(SorceryKeys.QUICK_1)).at(38, () -> t.check("which lands nothing",
                        t.server(p -> ahead.asked.stream().noneMatch(a -> a.startsWith("CRITICAL"))), ahead.asked));
    }

    private void press(int seq) {
        PacketDistributor.sendToServer(new ComboPressPayload(seq, new StrikeOrder(Move.CHAIN, 0, false), 1, AnimClock.ticks(), ComboState.NO_PRESS));
    }

    private void edge() {
        PacketDistributor.sendToServer(new SorceryRequestPayload(SorceryAction.CAST_ON_EDGE, Spell.BOLT, 0, 0, 0, 1));
    }

    /** A client that says that a bolt leaves with each of its strikes, with nothing to pay it: no contact comes sooner. */
    private Scene unpaidEdge() {
        long[] soonest = new long[1];
        Scene scene = scene("unpaid-edge", 0, 66).at(-9, () -> {
            ahead = sparring(0, 2);
            soonest[0] = Long.MAX_VALUE;
        }).during(-9, 66, () -> t.server(p -> {
            SorceryAttachments.state(p).setEssence(0);
            ComboState combo = CombatAttachments.data(p).combo;
            if (combo.landed()) {
                soonest[0] = Math.min(soonest[0], p.level().getGameTime() - combo.hitStart());
            }
            return null;
        }));
        for (int i = 0; i < 4; i++) {
            int seq = 1000 + i;
            scene.at(16 * i, () -> press(seq)).at(16 * i + 1, this::edge);
        }
        return scene.at(64, () -> {
            t.check("no contact before its tick", soonest[0] >= 3 && soonest[0] < 8, soonest[0]);
            t.check("and each strike lands", ahead.asked.stream().filter(a -> a.startsWith("COMBO")).count() == 4, ahead.asked);
        });
    }

    /**
     * The server hears of the click a tick late and of the rest in time, and as soon as the strike touches here the player
     * does something that cuts it: what they saw land hurts. The dash and the guard are in {@code measure-phrase-late}.
     *
     * @param after ticks since the contact
     * @param other what is in the next slot
     */
    private Scene cutOnContact(String how, int after, Item other, Runnable cut) {
        boolean[] done = new boolean[1];
        return scene("cut-late-by-" + how, 0, 40).at(-9, () -> {
            done[0] = false;
            ahead = sparring(0, 2);
            t.give(1, new ItemStack(other));
        }).at(0, () -> Lag.on(Lag.toServer(t), 1)).at(0, click()).at(2, () -> Lag.on(Lag.toServer(t), 0)).during(1, 12, () -> {
            ComboState combo = CombatAttachments.data(t.player()).combo;
            if (!done[0] && combo.active() && AnimClock.ticks() - combo.hitStart() >= combo.hit().impactTick() + after) {
                done[0] = true;
                cut.run();
            }
        }).shots(t, 1, 3, 4, 5, 6, 8, 12).at(15, () -> t.check("it was cut short", done[0] && !CombatAttachments.data(t.player()).combo.active(), done[0]))
                .at(30, () -> t.check("the strike that was seen to land hurts, once",
                        ahead.asked.size() == 1 && ahead.asked.getFirst().startsWith("COMBO"), ahead.asked))
                .at(39, () -> t.player().getInventory().selected = 0);
    }

    /** A client that says at once that each of its strikes has landed, and others that it never gave: none comes sooner. */
    private Scene falseLanding() {
        long[] soonest = new long[1];
        Scene scene = scene("false-landing", 0, 66).at(-9, () -> {
            ahead = sparring(0, 2);
            soonest[0] = Long.MAX_VALUE;
        }).during(-9, 66, () -> t.server(p -> {
            ComboState combo = CombatAttachments.data(p).combo;
            if (combo.landed()) {
                soonest[0] = Math.min(soonest[0], p.level().getGameTime() - combo.hitStart());
            }
            return null;
        }));
        for (int i = 0; i < 4; i++) {
            int seq = 1000 + 10 * i;
            scene.at(16 * i, () -> {
                press(seq);
                for (int said = seq - 1; said <= seq + 1; said++) {
                    PacketDistributor.sendToServer(new StrikeLandedPayload(said));
                }
            }).at(16 * i + 1, () -> PacketDistributor.sendToServer(new StrikeLandedPayload(seq + 1)));
        }
        return scene.at(64, () -> {
            t.check("no contact before its tick", soonest[0] >= 3 && soonest[0] < 8, soonest[0]);
            t.check("and each strike lands once", ahead.asked.size() == 4, ahead.asked);
        });
    }

    /** A bolt that leaves with the edge and a critical, heard of in the same tick, before the contact. */
    private Scene edgeThenCritical() {
        return scene("edge-critical", 0, 40).at(-9, () -> ahead = sparring(0, 2)).at(0, () -> opens(ahead)).at(8, () -> press(1000))
                .at(10, () -> {
                    edge();
                    PacketDistributor.sendToServer(new CriticalPayload(1001, 0, ahead.getId(),
                            t.server(p -> FoeMove.of(ahead).toldAt())));
                }).at(38, () -> {
                    List<String> blows = ahead.asked.stream().filter(a -> !a.startsWith("BOLT")).map(a -> a.split(" ")[0]).toList();
                    t.check("the slash lands as a slash and then the critical", blows.equals(List.of("COMBO", "CRITICAL")), ahead.asked);
                    t.check("which closes the opening", !open(ahead), "");
                });
    }

    /**
     * A client that asks for a critical after each contact only to have the strike stopped and begin the next one: with
     * nobody open, or taking back one that it had earned.
     */
    private Scene impatient(boolean earned) {
        int every = earned ? 5 : 4;
        Scene scene = scene(earned ? "taken-back-critical" : "refused-critical", 0, 50).at(-9, () -> ahead = sparring(0, 2));
        if (earned) {
            scene.at(-2, () -> opens(ahead));
        }
        for (int i = 0; i < 6; i++) {
            int seq = 1000 + 10 * i;
            scene.at(every * i, () -> press(seq)).at(every * i + 4, () -> {
                if (earned) {
                    PacketDistributor.sendToServer(new CriticalPayload(seq + 1, 0, ahead.getId(), t.server(p -> FoeMove.of(ahead).toldAt())));
                }
                PacketDistributor.sendToServer(new CriticalPayload(seq + 2, seq, CriticalPayload.NOBODY, 0));
            });
        }
        return scene.at(48, () -> {
            // What counts is what lands: one that is stopped before it does hurts nobody, and owes nothing.
            List<Long> landings = ahead.when.stream().map(w -> w - ahead.when.getFirst()).toList();
            boolean waits = landings.size() > 2;
            for (int i = 1; i < landings.size(); i++) {
                waits &= landings.get(i) - landings.get(i - 1) >= 7;
            }
            t.check("no blow before the last strike is over", waits, ahead.asked + " " + landings + ", strikes at " + served.gaps());
        });
    }

    /**
     * A client that never said that it had heard of its parries, and says it one by one: after each contact it covers
     * itself, tells of a parry and strikes again, with numbers below those of before.
     */
    private Scene keptParries() {
        int[] kept = new int[5];
        Scene scene = scene("kept-parries", 0, 60).at(-9, () -> ahead = sparring(0, 2)).at(-2, () -> t.server(p -> {
            for (int i = 0; i < kept.length; i++) {
                kept[i] = CombatAttachments.data(p).parried(p.level().getGameTime(), ahead.getId()).number();
            }
            return null;
        }));
        for (int i = 0; i <= kept.length; i++) {
            int turn = i;
            scene.at(4 * i, () -> t.server(p -> {
                if (turn > 0) {
                    ServerGuard.onButton(p, new GuardPayload(GuardPayload.Change.PRESS, 0));
                    ServerGuard.onButton(p, new GuardPayload(GuardPayload.Change.RELEASE, 0));
                    ServerCombat.onParryHeard(p, new ParryHeardPayload(kept[turn - 1]));
                }
                ServerCombat.onPress(p, new ComboPressPayload(turn - 1000, new StrikeOrder(Move.CHAIN, 0, false), 1, 0, ComboState.NO_PRESS));
                return null;
            }));
        }
        return scene.at(58, () -> {
            List<Long> starts = served.gaps();
            boolean waits = starts.size() > 2;
            for (int i = 1; i < starts.size(); i++) {
                waits &= starts.get(i) - starts.get(i - 1) >= 7;
            }
            t.check("each strike waits for the end of the one before", waits, starts);
        });
    }

    private float served() {
        return t.server(p -> Stamina.state(p).amount());
    }

    /** Somebody else has the critical first: the kept click that ours took the place of does not come out instead. */
    private Scene taken(int late) {
        return scene("taken", late, 45).at(-9, () -> ahead = sparring(0, 2)).at(0, click()).at(1, () -> opens(ahead)).at(2, click())
                .at(9, () -> t.server(p -> {
                    Stagger.close(ahead, FoeMove.of(ahead).toldAt());
                    return null;
                })).at(43, () -> {
                    t.check("a critical that only the player saw begin", mine.moves.equals(List.of(Move.CHAIN, Move.CRITICAL)), mine.moves);
                    t.check("and nothing in its place on the server", served.moves.equals(List.of(Move.CHAIN)), served.moves);
                    t.check("which costs nothing", served() == Stamina.state(t.player()).amount() && served() > 14, served());
                });
    }

    /** The slash bounces, and before the news arrives they have asked for a critical. */
    private Scene bounced(int late) {
        return scene("bounced", late, 50).at(-9, () -> {
            ahead = sparring(0, 2);
            ahead.answer = BlowResult.BLOCKED;
        }).at(0, click()).at(1, () -> opens(ahead)).at(2, click()).shots(t, 5, 7, 9, 12, 14, 16, 20, 26).at(48, () -> {
            t.check("a critical that only the player saw begin", mine.moves.equals(List.of(Move.CHAIN, Move.CRITICAL)), mine.moves);
            t.check("and the server never plays it", served.moves.equals(List.of(Move.CHAIN)), served.moves);
            t.check("nor spends the opening", open(ahead), "");
        });
    }

    /**
     * The player's side gives the strike of a dash that the server never saw: there it is the first of the combo, and as
     * soon as the news arrives it is here too. Only the gesture and its times change, and once it has landed only these.
     */
    private Scene corrected(int late) {
        List<String> shown = new ArrayList<>();
        double[] from = new double[2];
        Scene scene = scene("corrected", late, 30).at(-9, () -> ahead = sparring(0, 2)).at(-1, () -> {
            CombatAttachments.data(t.player()).feet.dashed(AnimClock.ticks() - 20, 20);
            from[0] = t.player().getX();
            from[1] = t.player().getZ();
        }).at(0, click()).shots(t, 1, 2, 3, 4, 5, 6, 7, 8);
        shows(scene, 0, 10, shown);
        return scene.at(29, () -> {
            t.check("the strike becomes the one of the server", shown.getLast().equals(late < 2 ? "CHAIN sword_slash_1" : "CHAIN dash_hit")
                    && (late == 0 || shown.getFirst().equals("DASH dash_hit")), shown);
            t.check("which was that one from the start", served.moves.equals(List.of(Move.CHAIN)), served.moves);
            t.check("and it hits once", t.server(p -> ahead.asked.size()) == 1, ahead.asked);
            double moved = Math.hypot(t.player().getX() - from[0], t.player().getZ() - from[1]);
            t.check("nobody is moved", moved < 0.05, moved);
        });
    }

    /** Writes down each strike that the player's side gives, with its clip. */
    private void shows(Scene scene, int from, int to, List<String> shown) {
        for (int tick = from; tick <= to; tick++) {
            scene.at(tick, () -> PlayerAnimations.get(t.player().getId()).ifPresent(p -> {
                String now = CombatAttachments.data(t.player()).combo.move() + " " + p.id().substring("doomforge:".length());
                if (shown.isEmpty() || !shown.getLast().equals(now)) {
                    shown.add(now);
                }
            }));
        }
    }

    /**
     * The same of a click kept during a strike: both sides agreed on it when it was made, and only then the player's side
     * makes another one of it.
     */
    private Scene correctedLater(int late) {
        List<String> shown = new ArrayList<>();
        Scene scene = scene("corrected-kept", late, 30).at(-9, () -> ahead = sparring(0, 2)).at(0, click()).at(4, click())
                .at(6, () -> CombatAttachments.data(t.player()).feet.dashed(AnimClock.ticks() - 20, 20))
                .shots(t, 6, 7, 8, 9, 10, 11, 12, 13);
        shows(scene, 0, 18, shown);
        return scene.at(29, () -> {
            t.check("a kept strike becomes the one of the server too", shown.contains("DASH dash_hit") || late == 0, shown);
            t.check("and ends as it", shown.getLast().equals("CHAIN sword_slash_2"), shown);
            t.check("which was that one from the start", served.moves.equals(List.of(Move.CHAIN, Move.CHAIN)), served.moves);
            t.check("and each hits once", t.server(p -> ahead.asked.size()) == 2, ahead.asked);
        });
    }

    /** As if they had just touched somebody: out of a fight the key only crouches. */
    private void fights() {
        CombatAttachments.data(t.player()).feet.fought(AnimClock.ticks());
    }

    private static boolean striking(ServerPlayer p) {
        return CombatAttachments.data(p).combo.active();
    }
}
