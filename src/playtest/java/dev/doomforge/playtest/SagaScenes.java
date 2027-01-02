package dev.doomforge.playtest;

import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.progress.net.ForgeRequestPayload;
import dev.doomforge.saga.Arrivals;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.Nodes;
import dev.doomforge.saga.SagaModule;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.SagaWorld;
import dev.doomforge.saga.core.Arrival;
import dev.doomforge.saga.core.Choice;
import dev.doomforge.saga.core.Gift;
import dev.doomforge.saga.core.Node;
import dev.doomforge.saga.core.PlayerSaga;
import dev.doomforge.saga.core.WorldSaga;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

/** What the saga saves and how what they missed reaches whoever was already playing. */
final class SagaScenes {
    private static final List<Arrival> FIRST_DELIVERY = List.of(Arrival.ZARZA, Arrival.YESCA, Arrival.CALAMO);
    /** What of the record of a sample is only the player's or of the whole world, wherever they are. */
    static final List<String> KEPT = List.of("inventory", "ender_chest", "tree", "seals", "forges", "map", "graves",
            "rivals", "deep_forge", "saga", "advancements");
    /** Parts of the record of a sample that resting at a forge has no business with. */
    private static final List<String> UNTOUCHED = List.of("seals", "rivals", "deep_forge", "graves");

    private final Playtest t;
    private final ProgressScenes forges;
    private PlayerSaga before;
    private WorldSaga worldBefore;

    SagaScenes(Playtest t) {
        this.t = t;
        this.forges = new ProgressScenes(t);
    }

    List<Scene> all() {
        return Scene.tagged("historia", "c1", List.of(off(), queue(), guardians(), keeps(), relog(), switches(), creative()));
    }

    private void server(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    private PlayerSaga saga() {
        return t.server(SagaRecord::of);
    }

    private WorldSaga world() {
        return t.server(p -> SagaWorld.of(p.server));
    }

    private static Set<Gift> usable(Player player) {
        Set<Gift> usable = new TreeSet<>();
        Arrays.stream(Gift.values()).filter(gift -> Gifts.has(player, gift)).forEach(usable::add);
        return usable;
    }

    /** The server and this client agree on exactly these. */
    private void has(String when, Gift... gifts) {
        Set<Gift> there = t.server(SagaScenes::usable);
        Set<Gift> here = usable(t.player());
        t.check(when, there.equals(Set.of(gifts)) && here.equals(there), there + " here " + here);
    }

    /** As if they had beaten the last smith in the first version. */
    private static void beatVhal(ServerPlayer p) {
        CompoundTag won = new CompoundTag();
        won.putInt("victories", 1);
        p.setData(DeepAttachments.DEEDS, DeepAttachments.read(won));
        p.syncData(DeepAttachments.DEEDS);
        seal(p, Seal.values());
    }

    private static void seal(ServerPlayer p, Seal... seals) {
        for (Seal seal : seals) {
            ProgressAttachments.of(p).state().grant(seal);
        }
        ProgressAttachments.sync(p);
    }

    private void forget() {
        server(p -> {
            SagaWorld.reset(p.server);
            MurkWorld.reset(p.server);
        });
    }

    /** With the switch off a rest is a rest: nothing is learnt and nothing is written. */
    private Scene off() {
        return forges.atForge("saga-off").at(-11, () -> {
            worldBefore = world();
            server(SagaScenes::beatVhal);
        }).at(5, () -> {
            forges.close();
            server(p -> {
                Gifts.give(p, Gift.BREAK);
                Nodes.learn(p, Node.RECOIL);
                SagaRecord.change(p, saga -> saga.story(story -> story.seeing("smoke")));
                SagaWorld.see(p.server, "smoke");
                SagaWorld.choose(p.server, Choice.KESHNA, "raised");
                SagaModule.meet(p);
            });
        }).at(12, () -> {
            t.check("no record is made", !t.server(p -> p.hasData(SagaRecord.DATA)), saga());
            t.check("nor does the world remember", world().equals(worldBefore), world());
            t.check("the fog stays grey", !t.server(p -> Murk.golden(p.server.overworld())), "");
            t.check("nothing waits for them", t.server(Arrivals::next).isEmpty(), "");
            has("and they can do nothing new");
        }).shots(t, 14);
    }

    /** One thing at each rest, in the order of a new game, and then no more. */
    private Scene queue() {
        Scene scene = forges.atForge("saga-queue").at(-11, () -> {
            ArenaSettings.saga(true);
            server(p -> {
                beatVhal(p);
                SagaModule.meet(p);
            });
            t.check("they come late, and with nothing in their hands", saga().story().late()
                    && saga().skills().gifts().isEmpty(), saga());
            t.check("their fog is golden and the world is in the second chapter", t.server(p -> SagaWorld.chapter(p.server)) == 2
                    && t.server(p -> Murk.golden(p.server.overworld())), world());
        });
        int rest = 0;
        for (Arrival arrival : FIRST_DELIVERY) {
            int from = rest;
            if (rest > 0) {
                scene.at(from - 4, () -> t.tap(t.mc.options.keyUse));
            }
            Optional<Arrival> after = Optional.of(arrival).filter(a -> a != Arrival.CALAMO).map(a -> Arrival.values()[a.ordinal() + 1]);
            scene.at(from + 4, () -> t.shot(arrival.name().toLowerCase(Locale.ROOT) + "-screen")).at(from + 6, forges::close)
                    .at(from + 24, () -> t.shot(arrival.name().toLowerCase(Locale.ROOT)))
                    .at(from + 26, () -> {
                        t.check(arrival + " came", saga().skills().gifts().containsAll(arrival.gifts()), saga().skills().gifts());
                        t.check("and only one: next is " + after, t.server(Arrivals::next).equals(after), t.server(Arrivals::next));
                    });
            if (arrival == Arrival.ZARZA) {
                scene.at(from + 105, () -> t.shot("zarza-second"));
            }
            rest += arrival == Arrival.ZARZA ? 190 : 110;
        }
        int last = rest;
        return scene.at(last - 6, () -> {
            has("all four of this delivery, and the client knows", Gift.LOOSE_BODY, Gift.SILENT_STRIKE, Gift.BREATH, Gift.BREAK);
            before = saga();
        }).at(last - 4, () -> t.tap(t.mc.options.keyUse)).at(last + 6, forges::close).at(last + 24, () -> {
            t.shot("nothing-more");
            t.check("another rest brings nothing", saga().equals(before), saga());
            t.check("their second chapter waits for what is still to come", saga().story().chapter() == 1, saga().story().chapter());
        }).at(last + 26, this::forget);
    }

    /** While Vhal lives: what is owed for Oren, and nothing for the two whose gift does not exist yet. */
    private Scene guardians() {
        return new Scene("saga-guardians").at(0, () -> {
            ArenaSettings.saga(true);
            server(p -> {
                SagaModule.meet(p);
                seal(p, Seal.OREN, Seal.YSRA, Seal.GORM);
            });
            t.check("the first chapter", t.server(p -> SagaWorld.chapter(p.server)) == 1, world());
            // This test player has played, so they are late.
            server(p -> Gifts.give(p, List.of(Gift.LOOSE_BODY, Gift.SILENT_STRIKE, Gift.BREATH)));
            t.check("Oren's comes", t.server(Arrivals::next).equals(Optional.of(Arrival.CALAMO)), t.server(Arrivals::next));
            server(p -> SagaRecord.change(p, saga -> saga.lessons(lessons -> lessons.offering("1"))));
            t.check("a lesson that cannot be entered holds nothing", t.server(Arrivals::next).equals(Optional.of(Arrival.CALAMO)),
                    t.server(Arrivals::next));
            ArenaSettings.newCore(true);
            t.check("not before the lesson that waits", t.server(Arrivals::next).isEmpty(), "");
            server(p -> {
                SagaRecord.change(p, saga -> saga.lessons(lessons -> lessons.skipping("1")));
                Arrivals.finish(p, Arrival.CALAMO);
            });
            t.check("the other two wait for their delivery", t.server(Arrivals::next).isEmpty(), t.server(Arrivals::next));
        }).at(6, this::forget);
    }

    /** A gift is for ever; what was lent is not. */
    private Scene keeps() {
        return forges.atForge("saga-keeps").at(-11, () -> {
            ArenaSettings.saga(true);
            server(p -> {
                SagaModule.meet(p);
                Gifts.give(p, List.of(Gift.LOOSE_BODY, Gift.SILENT_STRIKE, Gift.BREATH));
                Nodes.learn(p, Node.BURNING_BREAK);
                Gifts.lend(p, List.of(Gift.BREAK));
            });
        }).at(2, () -> {
            has("three of theirs and one lent", Gift.LOOSE_BODY, Gift.SILENT_STRIKE, Gift.BREATH, Gift.BREAK);
            t.check("the knot is awake", t.server(p -> Nodes.has(p, Node.BURNING_BREAK)), "");
            forges.ask(ForgeRequestPayload.Action.MELT, 0);
        }).at(8, () -> {
            t.check("the tree is melted down", !t.server(p -> ProgressAttachments.of(p).state().knows(Ability.REPULSION)), "");
            has("the gifts are not", Gift.LOOSE_BODY, Gift.SILENT_STRIKE, Gift.BREATH, Gift.BREAK);
            t.check("the knot sleeps but is theirs", t.server(p -> !Nodes.has(p, Node.BURNING_BREAK)
                    && Nodes.learnt(p, Node.BURNING_BREAK)), "");
            forges.close();
            server(ServerPlayer::kill);
        }).at(20, () -> t.player().respawn()).at(34, () -> {
            t.mc.setScreen(null);
            has("death takes back only what was lent", Gift.LOOSE_BODY, Gift.SILENT_STRIKE, Gift.BREATH);
            t.check("and not the knot", t.server(p -> Nodes.learnt(p, Node.BURNING_BREAK)), "");
        }).at(36, this::forget);
    }

    /** Coming in with the saga on from the start, as it will be: twice, and the second changes nothing. */
    private Scene relog() {
        return new Scene("saga-relog").at(0, () -> {
            ArenaSettings.sagaForGood(true);
            server(p -> {
                beatVhal(p);
                SagaWorld.reset(p.server);
            });
        }).at(4, t::leaveAndComeBack).until(6, "inside again", 1200, this::inside).at(16, () -> {
            t.check("the saga meets them as they come in", saga().open() && saga().story().late(), saga());
            t.check("and turns their fog golden", t.server(p -> Murk.golden(p.server.overworld())), "");
            t.check("in the second chapter", world().chapter(false) == 2, world());
            server(p -> {
                Gifts.give(p, List.of(Gift.LOOSE_BODY, Gift.SILENT_STRIKE));
                Gifts.lend(p, List.of(Gift.BREAK));
                SagaRecord.change(p, saga -> saga.story(story -> story.seeing("smoke").mission("lamps", 2)));
                SagaWorld.see(p.server, "smoke");
                SagaWorld.choose(p.server, Choice.KESHNA, "raised");
            });
            t.check("what is decided stays decided", !t.server(p -> SagaWorld.choose(p.server, Choice.KESHNA, "dropped"))
                    && t.server(p -> SagaWorld.choice(p.server, Choice.KESHNA)).equals(Optional.of("raised")), world());
            before = saga();
            worldBefore = world();
        }).at(20, t::leaveAndComeBack).until(22, "inside again", 1200, this::inside).at(32, () -> {
            t.check("the player comes back the same", saga().equals(before), saga() + " was " + before);
            t.check("so does the world", world().equals(worldBefore), world() + " was " + worldBefore);
            has("only what was lent is gone", Gift.LOOSE_BODY, Gift.SILENT_STRIKE);
        }).shots(t, 34).at(36, () -> {
            forget();
            ArenaSettings.sagaForGood(false);
        }).at(55, () -> { });
    }

    private boolean inside() {
        return t.mc.player != null && t.mc.level != null && t.server(p -> p.isAlive());
    }

    /** Whoever runs the server may close one of them. */
    private Scene switches() {
        return new Scene("saga-switches").at(0, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.gift(Gift.LOOSE_BODY, false);
            server(p -> {
                SagaModule.meet(p);
                t.check("a closed one is not given", !Gifts.give(p, Gift.LOOSE_BODY), "");
                Arrivals.finish(p, Arrival.ZARZA);
                t.check("and does not stop the next", Arrivals.next(p).equals(Optional.of(Arrival.YESCA)), Arrivals.next(p));
                Gifts.give(p, Gift.BREATH);
            });
        }).at(4, () -> {
            has("the others are theirs", Gift.SILENT_STRIKE, Gift.BREATH);
            ArenaSettings.gift(Gift.BREATH, false);
            has("closing one takes its use", Gift.SILENT_STRIKE);
            ArenaSettings.gift(Gift.BREATH, true);
            ArenaSettings.gift(Gift.LOOSE_BODY, true);
            has("opening it again gives it back", Gift.SILENT_STRIKE, Gift.BREATH);
            t.check("and what was missed comes after all", t.server(Arrivals::next).equals(Optional.of(Arrival.ZARZA)),
                    t.server(Arrivals::next));
            ArenaSettings.saga(false);
            has("with the saga off, none");
            t.check("but they are kept", saga().skills().gifts().size() == 2, saga());
        }).at(6, this::forget);
    }

    /** The two buttons of the forge in creative. */
    private Scene creative() {
        return forges.atForge("saga-creative").at(-11, () -> {
            ArenaSettings.saga(true);
            server(p -> p.setGameMode(GameType.CREATIVE));
        }).at(2, () -> forges.ask(ForgeRequestPayload.Action.LEARN_ALL, 0)).at(8, () -> {
            has("all that there is", Gift.allBuilt().toArray(Gift[]::new));
            forges.ask(ForgeRequestPayload.Action.FORGET_ALL, 0);
        }).at(14, () -> {
            has("nothing of it");
            forges.close();
            forget();
        });
    }

    // ---- The samples

    /**
     * The saga comes to a world of the first version: it loses nothing, says the same the second time, and pays what is
     * owed. Plays after {@link OldWorldScenes#sample}, with the switch turned on for the first time.
     */
    Scene sample(SampleWorld sample) {
        List<Arrival> owed = sample.name().equals("no-guardians") ? List.of(Arrival.ZARZA, Arrival.YESCA) : FIRST_DELIVERY;
        CompoundTag[] had = new CompoundTag[1];
        List<Arrival> came = new ArrayList<>();
        return new Scene("sample-saga-" + sample.name()).tags("historia", "c1").asLoaded().until(0, "the land is there", 2400, t::loaded).at(0, () -> {
            had[0] = t.server(WorldRecord::take);
            t.check("the saga had left nothing written", !saga().open() && had[0].getCompound("saga").getCompound("world").isEmpty(),
                    had[0].getCompound("saga"));
            ArenaSettings.saga(true);
            server(SagaModule::meet);
            before = saga();
            worldBefore = world();
            t.check("they come late", before.story().late(), before);
            t.check("the chapter is that of its fog", t.server(p -> SagaWorld.chapter(p.server))
                    == (sample.name().equals("vhal-dead") ? 2 : 1), worldBefore);
            unharmed("met", had[0], KEPT);
            server(SagaModule::meet);
            t.check("meeting them again changes nothing", saga().equals(before) && world().equals(worldBefore), saga());
        }).at(4, t::leaveAndComeBack).until(6, "inside again", 1200, this::inside)
                .until(8, "the land is there", 2400, t::loaded).at(8, () -> {
                    t.check("with the switch off again the record waits", saga().equals(before) && world().equals(worldBefore)
                            && t.server(SagaScenes::usable).isEmpty(), saga());
                    ArenaSettings.saga(true);
                    server(SagaModule::meet);
                    t.check("and on again it is the same", saga().equals(before) && world().equals(worldBefore), saga());
                    unharmed("back", had[0], KEPT);
                    // The scene before may have ended over a trap, looking on.
                    BlockPos home = home();
                    t.travel(home.getX() + 1.5, home.getY() + 1, home.getZ() + 0.5, GameType.CREATIVE);
                }).until(12, "their forge is there", 2400, t::loaded).at(12, () -> {
                    BlockPos home = home();
                    server(p -> {
                        for (int rest = 0; rest < 6; rest++) {
                            Arrivals.next(p).ifPresent(came::add);
                            Forges.rest(p, home);
                        }
                    });
                    t.check("one at each rest, in order", came.equals(owed), came);
                    unharmed("rested", had[0], UNTOUCHED);
                }).at(14, () -> t.shot("notice")).at(30, () -> t.shot("notice-whole"))
                .at(34, () -> t.check("the sample is as it was", sample.untouched(), sample.folder()));
    }

    private BlockPos home() {
        return t.server(p -> ProgressAttachments.of(p).forges().iterator().next().pos());
    }

    private void unharmed(String when, CompoundTag had, List<String> parts) {
        CompoundTag now = t.server(WorldRecord::take);
        for (String part : parts) {
            List<String> lost = WorldRecord.lost(had.getCompound(part), now.getCompound(part));
            t.check(when + ": " + part, lost.isEmpty(), lost);
        }
    }
}
