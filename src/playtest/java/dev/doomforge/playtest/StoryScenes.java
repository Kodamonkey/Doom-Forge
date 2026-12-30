package dev.doomforge.playtest;

import dev.doomforge.murk.MurkWorld;
import dev.doomforge.saga.Arrivals;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.SagaWorld;
import dev.doomforge.saga.core.Arrival;
import dev.doomforge.saga.core.PlayerSaga;
import dev.doomforge.story.Missions;
import dev.doomforge.story.SceneSpot;
import dev.doomforge.story.Stage;
import dev.doomforge.story.StoryRunner;
import dev.doomforge.story.StoryScene;
import dev.doomforge.story.client.StoryLines;
import dev.doomforge.story.core.Line;
import dev.doomforge.story.core.Mission;
import dev.doomforge.story.core.SceneScript;
import dev.doomforge.story.net.LinePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** The engine of the scenes: lines without a window, and what becomes of a scene that somebody leaves. */
final class StoryScenes {
    /** As long as a line may be, in each language. */
    private static final Map<String, String> LONGEST = Map.of(
            "en_us", "The well went dry on the night the bells of the hill stopped.",
            "es_es", "El pozo se secó la misma noche en que callaron las campanas.");
    /** What nothing is known of lasts as long as the longest. */
    private static final int LONG = 90;
    /** A text of the mod that is a single word: in a fight it is a shout. */
    private static final String SHOUT = "saga.doomforge.who.zarza";
    private static final int CORNER = 320;

    private static final SceneScript TALK = SceneScript.of(1, "test_talk").say("zarza", 1).say("yesca", 2).cue("bell").hold(10)
            .say("ember", 3).reach("test_errand", Mission.HEARD);
    private static final SceneScript ERRAND = SceneScript.of(1, "test_errand").say("zarza", 1)
            .until(SceneScript.touch("zarza")).reach("test_errand", Mission.ACCEPTED).say("zarza", 2);
    private static final SceneScript FIGHT = SceneScript.of(1, "test_fight").fight().within(32).say("zarza", SHOUT).cue("foe")
            .until("won").say("zarza", SHOUT).say("zarza", 1).reach("test_errand", Mission.DONE);
    private static final SceneScript SPOT = SceneScript.of(1, "test_spot").say("zarza", 1);

    /** Where {@link #SPOT} is, while a scene of these wants it. */
    @Nullable
    private static GlobalPos spot;
    private static final Cast SPOT_CAST = new Cast();

    private final Playtest t;
    private final Cast cast = new Cast();
    private Mob foe;
    private int readings;

    StoryScenes(Playtest t) {
        this.t = t;
        if (!placed) {
            placed = true;
            StoryRunner.place(new SceneSpot(SPOT, server -> Optional.ofNullable(spot), 6, p -> true, p -> SPOT_CAST));
        }
    }

    private static boolean placed;

    /** Whoever is in a scene, and what has been asked of them. */
    private static final class Cast implements Stage {
        @Nullable
        private Entity zarza;
        @Nullable
        private Entity yesca;
        private String words = "";
        private final List<String> did = new ArrayList<>();
        @Nullable
        private Consumer<StoryScene> foe;

        @Override
        public Entity who(String speaker) {
            return speaker.equals("zarza") ? zarza : speaker.equals("yesca") ? yesca : null;
        }

        @Override
        public Component words(Line line) {
            return line.key().equals(SHOUT) ? Component.translatable(line.key()) : Component.literal(words);
        }

        @Override
        public void cue(String cue, StoryScene scene) {
            did.add(cue);
            if (foe != null) {
                foe.accept(scene);
            }
        }

        @Override
        public void over(StoryScene scene, List<ServerPlayer> fresh) {
            did.add("over");
        }

        @Override
        public void left(StoryScene scene) {
            did.add("left");
        }
    }

    List<Scene> all() {
        return Scene.tagged("historia", "c1", List.of(lines("en_us"), lines("es_es"), small(), walkAway(), danger(), blow(), die(), leaveWorld(), errand(), fight(), spot(),
                off()));
    }

    private void server(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    /** Zarza ahead to the left and Yesca to the right, and the saga on. */
    private Scene scene(String name) {
        return new Scene(name).at(-12, () -> {
            ArenaSettings.saga(true);
            meet();
        });
    }

    private void meet() {
        cast.zarza = t.spawn(Passerby.TYPE.get(), 3, 0, false);
        cast.yesca = t.spawn(Passerby.TYPE.get(), 3, -1.6, false);
        cast.words = LONGEST.get("en_us");
        cast.did.clear();
        cast.foe = null;
    }

    private void start(SceneScript script) {
        t.check("it begins", t.server(p -> StoryRunner.start(script, p.serverLevel(), new Vec3(t.x, t.y, t.z), cast)), "");
    }

    private String says() {
        LinePayload line = StoryLines.shown();
        return line == null ? "" : line.name().getString();
    }

    private void says(String who) {
        t.check(who.isEmpty() ? "nobody speaks" : who + " speaks", says().equals(who), says());
    }

    private boolean seen(SceneScript script) {
        return t.server(p -> SagaRecord.of(p).story().seen(script.name()));
    }

    private void did(String... what) {
        List<String> did = t.server(p -> List.copyOf(cast.did));
        t.check("it did " + List.of(what), did.equals(List.of(what)), did);
    }

    private Scene lines(String language) {
        ProgressScenes screens = new ProgressScenes(t);
        return scene("story-lines-" + language).at(-8, () -> {
            screens.language(language);
            cast.words = LONGEST.get(language);
        }).at(0, () -> {
            t.forgetSounds();
            start(TALK);
        }).at(6, () -> {
            says("Zarza");
            t.check("a page is turned", t.heard(SoundEvents.BOOK_PAGE_TURN), "");
        }).shots(t, 8).at(LONG + 6, () -> says("Yesca")).shots(t, LONG + 8).at(2 * LONG + 8, () -> {
            says("");
            did("bell");
        }).at(2 * LONG + 20, () -> says(Component.translatable("saga.doomforge.who.ember").getString())).shots(t, 2 * LONG + 22)
                .at(3 * LONG + 20, () -> {
                    says("");
                    did("bell", "over");
                    t.check("it has been seen", seen(TALK), "");
                    t.check("the errand is known", t.server(p -> Missions.of(p, "test_errand")).equals(Optional.of(Mission.HEARD)), "");
                    t.check("the client knows as well", SagaRecord.of(t.player()).story().seen(TALK.name()), "");
                    start(TALK);
                }).at(3 * LONG + 26, () -> says(Component.translatable("saga.doomforge.who.ember").getString()))
                .at(4 * LONG + 26, () -> {
                    says("");
                    did("bell", "over");
                    screens.language("en_us");
                });
    }

    /** The smallest screen there is, with every bar, and with the inventory open. */
    private Scene small() {
        ProgressScenes screens = new ProgressScenes(t);
        return scene("story-lines-small").at(-8, () -> {
            screens.language("es_es");
            cast.words = LONGEST.get("es_es");
            t.mc.getWindow().setWindowed(640, 480);
        }).at(-4, () -> t.interfaceScale(2)).at(-2, () -> server(p -> {
            p.setAirSupply(100);
            p.getAttribute(Attributes.ARMOR).setBaseValue(10);
        })).at(0, () -> start(TALK)).at(6, () -> t.check("the screen is the smallest", t.mc.getWindow().getGuiScaledWidth() == CORNER,
                t.mc.getWindow().getGuiScaledWidth() + "x" + t.mc.getWindow().getGuiScaledHeight())).shots(t, 8)
                .at(10, () -> t.mc.setScreen(new InventoryScreen(t.player()))).shots(t, 13)
                .at(15, () -> t.player().closeContainer()).at(20, () -> {
                    t.mc.getWindow().setWindowed(854, 480);
                    screens.language("en_us");
                    server(p -> p.getAttribute(Attributes.ARMOR).setBaseValue(0));
                }).at(26, () -> { });
    }

    private void go(double ahead) {
        server(p -> p.teleportTo(p.serverLevel(), t.x, t.y, t.z + ahead, 0, 0));
    }

    /** Away and back in time, then away for good, then again from the start. */
    private Scene walkAway() {
        return scene("story-walk-away").at(0, () -> start(TALK)).at(LONG + 6, () -> says("Yesca")).at(LONG + 8, () -> go(-30))
                .at(LONG + 16, () -> says("")).at(LONG + 18, () -> go(0)).at(LONG + 26, () -> says("Yesca")).shots(t, LONG + 27)
                .at(LONG + 28, () -> go(-30)).at(LONG + 60, () -> {
                    did("left");
                    t.check("half a scene has not been seen", !seen(TALK), "");
                    go(0);
                }).at(LONG + 66, () -> start(TALK)).at(LONG + 72, () -> says("Zarza"));
    }

    private void foe(double ahead) {
        foe = t.spawn(EntityType.HUSK, ahead, 1.5, false);
        server(p -> foe.setTarget(p));
    }

    private Scene danger() {
        return scene("story-danger").at(0, () -> start(TALK)).at(6, () -> says("Zarza")).at(8, () -> foe(6)).at(18, () -> {
            says("");
            did();
            t.shot("quiet");
        }).at(20, () -> server(p -> t.check("nobody talks of the weather in a fight",
                !StoryRunner.remark(p.serverLevel(), p.position(), new Line("zarza", "saga.doomforge.1.test.1"), cast), "")))
                .at(24, () -> server(p -> foe.discard())).at(60, () -> says("")).at(76, () -> says("Zarza")).shots(t, 77);
    }

    /** Nothing hurts whoever listens; whoever is being attacked is on their own from the second blow. */
    private Scene blow() {
        return scene("story-unharmed").at(-6, () -> foe = t.spawn(EntityType.HUSK, 2, 1.5, false)).at(0, () -> start(TALK)).at(6, () -> {
            float hit = t.server(p -> {
                p.hurt(p.damageSources().mobAttack(foe), 4);
                return p.getHealth();
            });
            t.check("the blow does not land", hit == t.player().getMaxHealth(), hit);
        }).at(10, () -> {
            says("");
            float hit = t.server(p -> {
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().mobAttack(foe), 4);
                return p.getHealth();
            });
            t.check("the next one does", hit < t.player().getMaxHealth(), hit);
        });
    }

    /** What had been said is not said again; what they did is done again. */
    private Scene die() {
        return scene("story-die").at(0, () -> start(TALK)).at(LONG + 6, () -> {
            says("Yesca");
            server(ServerPlayer::kill);
        }).at(LONG + 12, () -> says("")).at(LONG + 30, () -> t.player().respawn()).at(LONG + 50, () -> go(0)).at(LONG + 60, () -> {
            did("left");
            start(TALK);
        }).at(LONG + 66, () -> says("Yesca")).shots(t, LONG + 67);
    }

    private Scene leaveWorld() {
        return scene("story-leave-world").at(-11, () -> ArenaSettings.sagaForGood(true)).at(0, () -> start(TALK)).at(6, () -> says("Zarza")).at(8, () -> {
            readings = 0;
            t.leaveAndComeBack();
        }).until(10, "the world is there again", 1200, () -> t.mc.level != null && t.mc.player != null && ++readings > 40).at(12, () -> {
            says("");
            t.check("it had not been seen", !seen(TALK), "");
            t.check("and what was in it was put away", cast.did.equals(List.of("left")), cast.did);
            meet();
        }).at(16, () -> start(TALK)).at(22, () -> {
            says("Zarza");
            ArenaSettings.sagaForGood(false);
        }).at(40, () -> { });
    }

    /** A click on whoever speaks passes the line; a click on whoever waits says yes. */
    private Scene errand() {
        return scene("story-errand").at(0, () -> start(ERRAND)).at(6, () -> {
            says("Zarza");
            t.tap(t.mc.options.keyUse);
        }).at(12, () -> {
            says("");
            t.check("nothing is accepted by passing a line", t.server(p -> Missions.of(p, "test_errand")).isEmpty(), "");
        }).at(16, () -> t.tap(t.mc.options.keyUse)).at(22, () -> {
            t.check("a click accepts", t.server(p -> Missions.reached(p, "test_errand", Mission.ACCEPTED)), "");
            says("Zarza");
        }).at(24, () -> t.tap(t.mc.options.keyUse)).at(30, () -> {
            says("");
            t.check("and it is over", seen(ERRAND), "");
        });
    }

    private Scene fight() {
        return scene("story-fight").at(-8, () -> cast.foe = scene -> {
            if (foe == null) {
                foe = EntityType.HUSK.create(scene.level());
                foe.moveTo(t.x + 1.5, t.y, t.z + 5, 180, 0);
                foe.setYHeadRot(180);
                foe.setYBodyRot(180);
                foe.setNoAi(true);
                foe.setTarget(scene.here().getFirst());
                scene.level().addFreshEntity(foe);
            }
        }).at(-7, () -> foe = null).at(0, () -> start(FIGHT)).at(6, () -> says("Zarza")).at(60, () -> {
            did("foe");
            says("");
            float hit = t.server(p -> {
                p.hurt(p.damageSources().mobAttack(foe), 4);
                return p.getHealth();
            });
            t.check("a fight hurts", hit < t.player().getMaxHealth(), hit);
        }).at(64, () -> server(p -> StoryRunner.signal(p, "won"))).at(70, () -> says("Zarza")).shots(t, 71).at(112, () -> {
            says("");
            server(p -> foe.discard());
        }).at(170, () -> says("Zarza")).at(260, () -> {
            t.check("it is won", t.server(p -> Missions.reached(p, "test_errand", Mission.DONE)), "");
            t.check("a fight is not told again", !t.server(p -> StoryRunner.start(FIGHT, p.serverLevel(), p.position(), cast)), "");
        });
    }

    /** Whoever comes near begins it; whoever has seen it does not. */
    private Scene spot() {
        return scene("story-spot").at(-10, () -> server(p -> {
            SPOT_CAST.zarza = cast.zarza;
            SPOT_CAST.words = cast.words;
            SPOT_CAST.did.clear();
            spot = GlobalPos.of(p.level().dimension(), BlockPos.containing(t.x, t.y, t.z + 12));
        })).at(14, () -> says("")).at(15, () -> go(8)).at(32, () -> says("Zarza")).at(LONG + 45, () -> {
            says("");
            t.check("it has been seen", seen(SPOT), "");
        }).at(LONG + 80, () -> {
            says("");
            server(p -> spot = null);
        });
    }

    private Scene off() {
        return scene("story-off").at(-2, () -> ArenaSettings.story(false)).at(0, () -> server(p -> {
            t.check("nothing begins", !StoryRunner.start(TALK, p.serverLevel(), p.position(), cast), "");
            t.check("nobody says anything", !StoryRunner.remark(p.serverLevel(), p.position(), new Line("zarza", SHOUT), cast), "");
            Missions.reach(p, "test_errand", Mission.HEARD);
            t.check("there are no errands", Missions.of(p, "test_errand").isEmpty(), "");
            SagaWorld.reset(p.server); // An earlier scene may have left this world far ahead.
            MurkWorld.reset(p.server);
            SagaRecord.change(p, saga -> PlayerSaga.begin(false));
            t.check("what a scene would teach comes at the forges", Arrivals.next(p).equals(Optional.of(Arrival.ZARZA)), Arrivals.next(p));
        })).at(4, () -> {
            ArenaSettings.story(true);
            t.check("and with them it is theirs to tell", t.server(p -> Arrivals.next(p)).isEmpty(), t.server(p -> Arrivals.next(p)));
            start(TALK);
        }).at(10, () -> {
            says("Zarza");
            ArenaSettings.story(false);
        }).at(16, () -> {
            says("");
            did("left");
        });
    }
}
