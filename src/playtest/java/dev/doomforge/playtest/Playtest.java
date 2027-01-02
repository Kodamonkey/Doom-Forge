package dev.doomforge.playtest;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.core.BodyHalf;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.config.MurkConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.folk.Folk;
import dev.doomforge.grave.Graves;
import dev.doomforge.lesson.Lessons;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.core.BreathState;
import dev.doomforge.path.PlayerPath;
import dev.doomforge.path.core.Hint;
import dev.doomforge.playtest.core.SceneTags;
import dev.doomforge.playtest.core.Share;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.client.ClientProgress;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.stamina.Stamina;
import dev.doomforge.story.StoryRunner;
import dev.doomforge.stamina.core.StaminaState;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.Callback;
import org.slf4j.Logger;

/**
 * Makes a flat world, plays every {@link Scenes scene} with real key presses, checks the results and
 * takes pictures. Leaves everything in the game folder: report.txt and one sheet of pictures per scene.
 *
 * <p>With {@code -Pterrain=<seed>} it opens a normal world of that seed instead, with its structures, and plays only
 * the scenes marked with {@link Scene#inTerrain}: {@code runPlaytest -Pterrain=7 -Pscenes=ruin-land}. There
 * {@link #travel} and {@link #loaded} go to a place and wait for it, and {@link #watch} looks at it from anywhere.
 *
 * <p>With {@code runPlaytestPair} there is a second player, in a game of their own ({@link Pair}), and only the scenes
 * marked {@code pair} are played. That second game has one of these too, for its keys, its camera and its pictures.
 */
final class Playtest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Ticks between putting the world in order and the first step of a scene. */
    private static final int SETTLE = 12;
    /** Ticks a scene may be ahead of the server before it waits for it. */
    private static final int MAY_LEAD = 3;
    /** Ticks the server may be ahead of the player's game before it waits for it. */
    private static final int MAY_LAG = 1;
    /** What Minecraft makes up for after the player's game has stood still. It forgets the rest. */
    private static final long MADE_UP_NANOS = 10 * 50_000_000L;
    private static final long WAIT_AT_MOST_NANOS = 20_000_000_000L;
    private static final int MAX_CRASHES = 5;
    private static final int WARM_UP = 60;
    private static final int USUAL_SCALE = 2;
    /**
     * What {@link #reset} teaches: all but what raises a maximum or changes what light weapons do, for scenes count on
     * the plain ones.
     */
    private static final Set<Ability> USUAL = EnumSet.complementOf(EnumSet.of(Ability.LONG_BREATH, Ability.ESSENCE_WELL,
            Ability.DOUBLE_EDGE, Ability.WIND_BLADE, Ability.STEEL_CROSS, Ability.COUNTER_EDGE, Ability.EDGE_STORM));
    /** How the report says that something failed in a hurry. What came of it at the usual pace is further down. */
    private static final String HURRIED = "HURRIED ";
    private static final int CLOSE_AFTER_TICKS = 60;
    private static final long CLOSE_WITHIN_MILLIS = 60_000;
    /** To open the world and close it, besides twice what the scenes last. */
    private static final int SPARE_TICKS = 20 * 300;
    /** Opening a saved world may stop at a question nobody answers. */
    private static final int OPEN_WORLD_TICKS = 1200;

    final Minecraft mc = Minecraft.getInstance();
    private final Path out = mc.gameDirectory.toPath().toAbsolutePath().normalize();
    private final List<Scene> scenes = new ArrayList<>();
    private final List<String> report = new ArrayList<>();
    private final Map<String, List<Path>> shots = new LinkedHashMap<>();
    /** Taken with {@link #orbit}: the sheet shows only their middle, where the player is. */
    private final Set<Path> closeUps = new HashSet<>();
    /** On which tick of {@link AnimClock} each picture was taken. */
    private final Map<Path, Long> taken = new LinkedHashMap<>();
    /** Writing one takes as long as a whole tick: here it holds up nobody. */
    private final ExecutorService darkroom = Executors.newSingleThreadExecutor(job -> {
        Thread thread = new Thread(job, "playtest-pictures");
        thread.setDaemon(true);
        return thread;
    });
    private final Set<String> heard = new HashSet<>();
    private final List<KeyMapping> tapped = new ArrayList<>();
    private boolean started;
    private volatile boolean finished;
    /** Waiting for the world, before leaving it. */
    private volatile boolean settling;
    private int warmUp;
    private int opening;
    private int total;
    private long giveUpAfter = 2 * SPARE_TICKS;
    private volatile int current = -1;
    private int tick;
    private int waited;
    private int crashes;
    /** What the server had counted when this scene started, and how many ticks the scene has played since. */
    private int serverStart;
    private int played;
    /** Ticks of the server since this scene started, less those of the player's game. */
    private final AtomicInteger ahead = new AtomicInteger();
    /** Playing in a normal world. */
    private boolean terrain;
    private int failures;
    /** What has failed in the scene being played because of the hurry, or so it seems until it is played again. */
    private int stumbles;
    /** Those that can be written afresh to play them again: all but those of a world that is copied. */
    private final Set<String> repeatable = new HashSet<>();
    private String wantedShot;
    /** The same in the second game, which has no scenes: the first one says where it goes. */
    private Path wantedFile;
    /** Where the player starts every scene. */
    double x;
    double y;
    double z;
    float pitch;
    private int closing;
    /** Whether the second player was still in at the end of the scene before is already known. */
    private boolean secondSeen;
    private boolean orbiting;
    private float orbitYaw;
    private float orbitPitch;
    private double orbitDistance;
    /** Set by {@link #film}: where the camera stands and where it looks. */
    private Vec3 filmFrom;
    private Vec3 filmAt;
    boolean holdLook = true;
    /** Only in the first game of two. */
    private final Pair pair = Pair.FIRST ? new Pair(this, out) : null;
    private final Other other = pair == null ? null : new Other(this, pair);

    /** As soon as the game loads: if this one dies, nobody takes the report of the last one for its own. */
    void forgetReport() {
        try {
            Files.deleteIfExists(out.resolve("report.txt"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    void tick() {
        if (mc.level != null && !mc.isPaused()) {
            ahead.decrementAndGet();
        }
        if (finished) {
            if (closing > 0 && --closing == 0) {
                close();
            }
            return;
        }
        String trouble = pair == null ? null : pair.tick();
        if (trouble != null) {
            check("both games keep going", false, trouble);
            finish();
            return;
        }
        try {
            if (++total > giveUpAfter) {
                check("the playtest finishes in time", false, "stuck at scene " + (current + 1) + " of " + scenes.size());
                finish();
            } else if (!started) {
                start();
            } else if (mc.player != null && mc.level != null) {
                if (++warmUp > WARM_UP) {
                    step();
                }
            } else if (mc.screen instanceof BackupConfirmScreen question) {
                skipBackup(question);
            } else if (current < 0 && ++opening > OPEN_WORLD_TICKS) {
                check("the world opens", false, mc.screen == null ? "no screen"
                        : mc.screen.getClass().getSimpleName() + ": " + mc.screen.getTitle().getString());
                finish();
            }
        } catch (Throwable t) {
            LOGGER.error("Playtest crashed", t);
            check("no exception", false, String.valueOf(t));
            if (++crashes > MAX_CRASHES || current < 0) {
                finish();
            } else {
                endScene(); // The others do not have to pay for this one.
                tick++;
            }
        }
    }

    /** Minecraft asks it once of a world that has a dimension of a mod. Another tick may be needed for its buttons. */
    private void skipBackup(BackupConfirmScreen question) {
        for (var child : List.copyOf(question.children())) {
            if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents words
                    && words.getKey().equals("selectWorld.backupJoinSkipButton")) {
                button.onPress();
                return;
            }
        }
    }

    /**
     * Whoever uses the computer meanwhile does not play: when the window of the game is in front, what they type and
     * click would reach it too. The scenes press the keys of the game, not those of the keyboard.
     */
    private void ignorePeople() {
        long window = mc.getWindow().getWindow();
        Stream.of(GLFW.glfwSetKeyCallback(window, null), GLFW.glfwSetCharModsCallback(window, null),
                GLFW.glfwSetCursorPosCallback(window, null), GLFW.glfwSetMouseButtonCallback(window, null),
                GLFW.glfwSetScrollCallback(window, null), GLFW.glfwSetDropCallback(window, null))
                .filter(Objects::nonNull).forEach(Callback::free);
    }

    /** As soon as the game has opened: from now on it is ours. */
    boolean takeOver() {
        if (mc.getOverlay() != null || mc.screen == null) {
            return false;
        }
        ignorePeople();
        mc.options.onboardAccessibility = false;
        mc.options.pauseOnLostFocus = false;
        mc.options.tutorialStep = TutorialSteps.NONE;
        mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
        mc.options.renderDistance().set(4);
        interfaceScale(USUAL_SCALE);
        return true;
    }

    private void start() throws IOException {
        started = takeOver();
        if (!started) {
            return;
        }
        FreshWorld.deleteOld(out, "saves");
        FreshWorld.deleteOld(out, "shots");
        Files.deleteIfExists(out.resolve("config").resolve("doomforge-server.toml")); // A run before may have saved the saga or the new core on.
        Files.createDirectories(out.resolve("shots"));
        String only = System.getProperty("doomforge.playtest.scenes", "");
        String world = System.getProperty("doomforge.playtest.world", "");
        if (!world.isBlank()) {
            Path copy = out.resolve("saves").resolve("playtest");
            SampleWorld sample = SampleWorld.in(Path.of(world));
            if (sample == null) {
                scenes.add(new OldWorldScenes(this).open());
                copyWorld(Path.of(world), copy);
            } else {
                scenes.add(new OldWorldScenes(this).sample(sample));
                scenes.add(new SagaScenes(this).sample(sample)); // After it: this one lets the world change.
                scenes.add(new PlaceScenes(this).sample(sample));
                sample.unpack(copy);
            }
            if (!allTagged(scenes)) {
                finish();
                return;
            }
            mc.createWorldOpenFlows().openWorld("playtest", () -> {
                check("the world opens", false, "refused");
                finish();
            });
            return;
        }
        choose(written(), only);
    }

    /** All there are. */
    private List<Scene> written() {
        List<Scene> all = new ArrayList<>(new Scenes(this).all());
        all.addAll(new BodyScenes(this).all());
        all.addAll(new SpellScenes(this).all());
        all.addAll(new NewSpellScenes(this).all());
        all.addAll(new FlowScenes(this).all());
        all.addAll(new GearScenes(this).all());
        all.addAll(new StaminaScenes(this).all());
        all.addAll(new DefenseScenes(this).all());
        all.addAll(new GuardScenes(this).all());
        all.addAll(new FoeScenes(this).all());
        all.addAll(new SweepScenes(this).all());
        all.addAll(new CandleScenes(this).all());
        all.addAll(new FaceOffScenes(this).all());
        all.addAll(new MoveScenes(this).all());
        all.addAll(new GraveScenes(this).all());
        all.addAll(new ProgressScenes(this).all());
        all.addAll(new TwinBladesTreeScenes(this).all());
        all.addAll(new TwinBladesScenes(this).all());
        all.addAll(new TwinBladesFoeScenes(this).all());
        all.addAll(new TwinBladesFaultScenes(this).all());
        all.addAll(new TwinBladesArenaScenes(this).all());
        all.addAll(new MurkScenes(this).all());
        all.addAll(new TieScenes(this).all());
        all.addAll(new ArmsScenes(this).all());
        all.addAll(new FightScenes(this).all());
        all.addAll(new BestiaryScenes(this).all());
        all.addAll(new RivalScenes(this).all());
        all.addAll(new RuinScenes(this).all());
        all.addAll(new DungeonScenes(this).all());
        all.addAll(new GuardianScenes(this).all());
        all.addAll(new SwornScenes(this).all());
        all.addAll(new DeepScenes(this).all());
        all.addAll(new PathScenes(this).all());
        all.addAll(new SagaScenes(this).all());
        all.addAll(new FolkScenes(this).all());
        all.addAll(new PeopleScenes(this).all());
        all.addAll(new StoryScenes(this).all());
        all.addAll(new PlaceScenes(this).all());
        all.addAll(new LessonScenes(this).all());
        all.addAll(new ImpactScenes(this).all());
        all.addAll(new LayerScenes(this).all());
        all.addAll(new MeasureScenes(this).all());
        all.addAll(new ArenaMoveScenes(this).all());
        all.addAll(new ArenaAirScenes(this).all());
        all.addAll(new StanceScenes(this).all());
        all.addAll(new LedgeScenes(this).all());
        all.addAll(new ArenaDefenceScenes(this).all());
        all.addAll(new SwordScenes(this).all());
        all.addAll(new ActScenes(this).all());
        all.addAll(new ArenaDelayScenes(this).all());
        all.addAll(new ArenaRoomScenes(this).all());
        all.addAll(new TwinBladesBodyScenes(this).all());
        all.addAll(new ShadowScenes(this).all());
        all.addAll(new BreathScenes(this).all());
        all.addAll(new PairScenes(this).all());
        all.addAll(new WaitScenes(this).all());
        all.addAll(new GuideScenes(this).all()); // Last: its ending turns the Murk golden.
        return all;
    }

    private void choose(List<Scene> all, String only) throws IOException {
        if (!allTagged(all)) {
            finish();
            return;
        }
        all.forEach(s -> repeatable.add(s.name));
        Set<String> tags = SceneTags.asked(System.getProperty("doomforge.playtest.tags", ""));
        String seed = System.getProperty("doomforge.playtest.terrain", "");
        terrain = !seed.isBlank();
        for (Scene s : all) {
            if (s.terrain == terrain && s.tags.has("pair") == Pair.FIRST && s.tags.fit(tags) && (only.isBlank() || Stream.of(only.split(",")).anyMatch(s.name::contains))) {
                scenes.add(s);
            }
        }
        Share share = Share.of(System.getProperty("doomforge.playtest.share", ""));
        List<Scene> mine = share.of(scenes, s -> s.lastTick() + SETTLE);
        scenes.clear();
        scenes.addAll(mine);
        if (scenes.isEmpty()) {
            check("there is a scene with these names and tags for " + (Pair.FIRST ? "two games" : "one game"), false,
                    "names '" + only + "', tags " + tags + ", share " + share.mine() + " of " + share.shares());
            finish(); // Nothing played is not everything right.
            return;
        }
        LOGGER.info("PLAYTEST plays {} of {} scenes: {}", scenes.size(), all.size(),
                scenes.stream().map(s -> s.name + " [" + s.tags + "]").collect(Collectors.joining(", ")));
        giveUpAfter = SPARE_TICKS + scenes.stream().mapToLong(Playtest::lasts).sum();
        if (pair != null) {
            giveUpAfter += Pair.COMES_WITHIN_TICKS;
            pair.start();
        }
        if (terrain) {
            FreshWorld.landscape(mc, "playtest", FreshWorld.quietRules(), Long.parseLong(seed));
        } else {
            FreshWorld.flat(mc, "playtest", FreshWorld.quietRules());
        }
    }

    /** Nothing is played while a scene does not say what it is about: whoever asks for a system would miss it. */
    private boolean allTagged(List<Scene> all) {
        List<String> without = all.stream().filter(s -> !s.tags.missing().isEmpty())
                .map(s -> s.name + " lacks " + String.join(" and ", s.tags.missing())).toList();
        if (!without.isEmpty()) {
            check("every scene has a system and a chapter", false, without);
        }
        return without.isEmpty();
    }

    /** Plays on a copy: the original is only read. */
    private static void copyWorld(Path from, Path to) throws IOException {
        try (Stream<Path> files = Files.walk(from)) {
            for (Path file : files.toList()) {
                Path copy = to.resolve(from.relativize(file).toString());
                if (Files.isDirectory(file)) {
                    Files.createDirectories(copy);
                } else if (!file.endsWith("session.lock")) {
                    Files.copy(file, copy);
                }
            }
        }
    }

    /**
     * On the server, before each tick. When the player's game stands still for a moment (the first blow of all, a disk
     * that is slow to answer) the server would go on without it: what is a tick after another for the scene would come
     * seconds later there, and a combo would have been forgotten.
     */
    void waitForPlayer(MinecraftServer server) {
        if (current < 0 || !playerCounts() || ahead.incrementAndGet() <= MAY_LAG) {
            return;
        }
        long from = System.nanoTime();
        // What the player's game asks of the server meanwhile is answered.
        server.managedBlock(() -> ahead.get() <= MAY_LAG || !playerCounts() || !server.isRunning()
                || System.nanoTime() - from > WAIT_AT_MOST_NANOS);
        long waited = System.nanoTime() - from;
        if (waited > WAIT_AT_MOST_NANOS) {
            LOGGER.warn("The server waited {} s for nothing", waited / 1_000_000_000);
            ahead.set(0);
        }
        if (waited > MADE_UP_NANOS) {
            postpone(server, waited - MADE_UP_NANOS);
        }
    }

    /** Not while they leave the world: their game waits for the server then, until it has seen them go. */
    private boolean playerCounts() {
        ClientPacketListener connection = mc.getConnection();
        return !finished && !settling && mc.level != null && !mc.isPaused() && connection != null && connection.getConnection().isConnected();
    }

    /** Or it would hurry until it had made up for all of it, and the player's game does not. */
    private static void postpone(MinecraftServer server, long nanos) {
        try {
            var next = MinecraftServer.class.getDeclaredField("nextTickTimeNanos");
            next.setAccessible(true);
            next.setLong(server, next.getLong(server) + nanos);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void step() {
        // A server that has fallen behind would find the scene already over.
        int server = mc.getSingleplayerServer().getTickCount();
        if (server < serverStart) {
            serverStart = server; // The world was left and opened again.
            played = 0;
        }
        // Under a screen that stops the world it will not catch up until the scene closes it.
        if (current >= 0 && !mc.isPaused() && played - (server - serverStart) > MAY_LEAD) {
            return;
        }
        beforeSteps();
        if (current < 0 || tick > scenes.get(current).lastTick()) {
            if (wantedShot != null && current >= 0) {
                return; // Its last picture is still to be taken: in the next scene it would show something else.
            }
            if (mc.player.isDeadOrDying()) {
                mc.player.respawn(); // The scene before ended with a death, and nobody plays from a grave.
                mc.setScreen(null);
                return;
            }
            if (pair != null && !secondReady()) {
                return;
            }
            if (stumbles > 0) {
                playAgain();
            }
            if (++current >= scenes.size()) {
                finish();
                return;
            }
            tick = -SETTLE;
            waited = 0;
            played = 0;
            serverStart = mc.getSingleplayerServer().getTickCount();
            ahead.set(0);
            forgetSounds();
            if (!scenes.get(current).asLoaded) {
                reset();
            }
        }
        Pace.keep(mc, scenes.get(current));
        lookAhead();
        Scene.Wait wait = scenes.get(current).waits.get(tick);
        if (wait != null && !wait.happened().getAsBoolean()) {
            if (++waited <= wait.atMostTicks()) {
                return;
            }
            check(wait.what(), false, "nothing after " + wait.atMostTicks() + " ticks");
        }
        waited = 0;
        played++;
        List<Runnable> steps = scenes.get(current).steps.get(tick);
        if (steps != null) {
            steps.forEach(Runnable::run);
        }
        tick++;
    }

    /** Right after, at the usual pace and from the beginning, as if this time had not been. */
    private void playAgain() {
        String name = scenes.get(current).name;
        Scene again = written().stream().filter(s -> s.name.equals(name)).findFirst().orElseThrow();
        again.unhurried = true;
        scenes.add(current + 1, again);
        giveUpAfter += lasts(again);
        report.removeIf(line -> line.startsWith("PASS " + name + " |"));
        List<Path> pictures = shots.remove(name);
        if (pictures != null) {
            pictures.forEach(closeUps::remove);
            pictures.forEach(taken::remove); // Or whoever waits for one would think that it is there.
        }
        stumbles = 0;
        LOGGER.info("PLAYTEST AGAIN {}, at the usual pace", name);
    }

    private static long lasts(Scene s) {
        return 2L * (s.lastTick() + SETTLE) + s.waits.values().stream().mapToLong(Scene.Wait::atMostTicks).sum();
    }

    private void beforeSteps() {
        // After standing still, Minecraft plays up to ten ticks in a row and listens to the server only before the first.
        while (mc.pollTask()) {
            // What the server has said is heard before each of them.
        }
        tapped.forEach(k -> KeyMapping.set(k.getKey(), false));
        tapped.clear();
        Reflex.tick(this);
        mc.getToasts().clear();
    }

    private void lookAhead() {
        if (holdLook && mc.player != null) {
            mc.player.setYRot(0);
            mc.player.setXRot(pitch);
        }
    }

    /** Between two scenes: says so if the second player was thrown out of the last one, and waits until they are back. */
    private boolean secondReady() {
        if (current >= 0 && !secondSeen) {
            other.stillIn();
        }
        secondSeen = true;
        if (current + 1 < scenes.size() && !pair.ready()) {
            return false;
        }
        secondSeen = false;
        return true;
    }

    /** The scene being played now is one of those whose names begin like this. */
    boolean playing(String prefix) {
        int now = current;
        return now >= 0 && now < scenes.size() && scenes.get(now).name.startsWith(prefix);
    }

    void sound(PlaySoundEvent event) {
        if (event.getSound() != null) { // Or somebody has silenced it.
            heard.add(event.getName());
        }
    }

    /** Whether this sound has reached the player since the scene started or since {@link #forgetSounds}. */
    boolean heard(SoundEvent sound) {
        return heard.contains(sound.getLocation().getPath());
    }

    void forgetSounds() {
        heard.clear();
    }

    /** A piece of news is on the screen, over whoever is in front. */
    boolean news() {
        try {
            var notices = Class.forName("dev.doomforge.progress.client.Notices");
            var waiting = notices.getDeclaredField("WAITING");
            var age = notices.getDeclaredField("age");
            waiting.setAccessible(true);
            age.setAccessible(true);
            return !((Collection<?>) waiting.get(null)).isEmpty() && age.getInt(null) > 0;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Same place, same state, nothing left over from the scene before. */
    private void reset() {
        ownReset();
        server(p -> {
            StoryRunner.reset(); // Before anybody is taken away: it goes on if it never sees the saga off.
            Folk.reset(p.server);
            ServerLevel level = p.server.overworld(); // The scene before may have ended somewhere else.
            if (y == 0) {
                BlockPos spawn = level.getSharedSpawnPos();
                x = spawn.getX() + 0.5;
                y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spawn.getX(),
                        spawn.getZ());
                z = spawn.getZ() + 0.5;
            }
            hour(level, 6000);
            level.setWeatherParameters(6000, 0, false, false); // A world that is copied brings its own.
            // Around the player and around the place: whoever comes back from the Nether is not where the scene was.
            for (BlockPos around : List.of(p.blockPosition(), BlockPos.containing(x, y, z))) {
                level.getEntities((Entity) null, new AABB(around).inflate(80), e -> !(e instanceof Player))
                        .forEach(Entity::discard);
            }
            BlockPos feet = BlockPos.containing(x, y, z);
            if (!terrain) {
                BlockPos.betweenClosed(feet.offset(-4, 0, -4), feet.offset(4, 5, 6))
                        .forEach(b -> level.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState()));
                // Under the walls of the scene before the grass has died.
                BlockPos.betweenClosed(feet.offset(-4, -1, -4), feet.offset(4, -1, 6)).forEach(b -> {
                    if (level.getBlockState(b).is(Blocks.DIRT)) {
                        level.setBlockAndUpdate(b, Blocks.GRASS_BLOCK.defaultBlockState());
                    }
                });
            }
            p.setGameMode(GameType.SURVIVAL);
            asNew(p);
            canBeHurt(p);
            p.setRespawnPosition(level.dimension(), null, 0, false, false);
            p.teleportTo(level, x, y, z, 0, 0);
            return null;
        });
        ownAsNew(mc.player);
        if (other != null) {
            other.reset(x, y, z);
        }
    }

    /** Told at once: Minecraft says it once a second, and the first pictures would keep the light of before. */
    static void hour(ServerLevel level, int ticks) {
        level.setDayTime(ticks);
        level.players().forEach(p -> p.connection.send(new ClientboundSetTimePacket(level.getGameTime(), ticks,
                level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT))));
    }

    /** The part of it that each game does by itself. */
    void ownReset() {
        // With its window behind another one Minecraft does not bring the mouse to the middle for each screen: it would
        // stay where the scene before left it.
        point(1, mc.getWindow().getGuiScaledHeight() - 2.0);
        for (KeyMapping k : mc.options.keyMappings) {
            KeyMapping.set(k.getKey(), false);
        }
        mc.setScreen(null);
        ClientProgress.clear();
        ArenaSettings.standard();
        view(CameraType.FIRST_PERSON);
        mainHand(HumanoidArm.RIGHT);
        interfaceScale(USUAL_SCALE);
        renderDistance(terrain ? 10 : 4);
        pitch = 10;
        holdLook = true;
    }

    /** On the server: whole, with empty hands and nothing left of what they were doing. */
    static void asNew(ServerPlayer p) {
        Lessons.reset(p); // First: what they left outside of a lesson would come back over all of this.
        p.getInventory().clearContent();
        p.getInventory().selected = 0;
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        // Nothing earned, no forge known, and every ability at hand.
        teachUsual(p);
        // Scenes in a row would run out and have their dash refused.
        p.setData(Stamina.STATE, StaminaState.full(ServerConfig.stamina()));
        Stamina.sync(p);
        p.removeData(CombatAttachments.DATA);
        p.setData(CombatAttachments.STREAK, 0);
        p.setRemainingFireTicks(0);
        p.setArrowCount(0);
        p.setStingerCount(0);
        p.setData(SorceryAttachments.STATE, SorceryState.full(ServerConfig.sorcery()));
        p.syncData(SorceryAttachments.STATE);
        p.setData(MurkAttachments.BREATH, BreathState.full(MurkConfig.breath()));
        p.syncData(MurkAttachments.BREATH);
        p.removeData(Graves.DATA);
        p.removeData(DeepAttachments.DEEDS);
        p.removeData(SagaRecord.DATA);
        Gifts.giveBack(p);
        p.setData(PlayerPath.DATA, PlayerPath.veteran().with(Hint.GUIDE).with(Hint.FORMS)); // No advice over the pictures, and no place on the map.
    }

    /**
     * Minecraft spares whoever has just come in or back from a death for three seconds, and the scene before may have
     * been one. Not in {@link #asNew}: the arena uses it too, and a person who gets up there keeps those seconds.
     */
    static void canBeHurt(ServerPlayer p) {
        try {
            var spared = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            spared.setAccessible(true);
            spared.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The same on the client, for what only it knows. */
    static void ownAsNew(LocalPlayer player) {
        player.removeData(CombatAttachments.DATA);
        if (ServerConfig.newCore()) {
            // The guard that would have taken its clip away is gone, and no step takes the place of what the hands do.
            PlayerAnimations.stop(player.getId(), BodyHalf.HANDS);
            PlayerAnimations.stop(player.getId(), BodyHalf.FEET);
        }
        player.getInventory().selected = 0;
    }

    void frame() {
        if (wantedFile != null) {
            save(wantedFile);
            wantedFile = null;
        }
        if (wantedShot == null || current < 0 || current >= scenes.size()) {
            return;
        }
        String scene = scenes.get(current).name;
        Path file = picture(wantedShot);
        wantedShot = null;
        save(file);
        taken.put(file, AnimClock.ticks());
        shots.computeIfAbsent(scene, s -> new ArrayList<>()).add(file);
        if (orbiting) {
            closeUps.add(file);
        }
    }

    private void save(Path file) {
        NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        darkroom.execute(() -> {
            try (image) {
                image.writeToFile(file);
            } catch (IOException e) {
                LOGGER.error("Could not save {}", file, e);
            }
        });
    }

    /** On which tick of {@link AnimClock} this picture of the scene was taken; -1 if no frame was drawn in time for it. */
    long takenAt(String name) {
        return taken.getOrDefault(picture(name), -1L);
    }

    /** Where this picture of the scene is, once it is written. */
    Path picture(String name) {
        return out.resolve("shots").resolve(scenes.get(current).name + "-" + name + ".png");
    }

    /** Waits until every picture taken so far is on the disk. */
    void develop() {
        CompletableFuture.runAsync(() -> { }, darkroom).join();
    }

    // What scenes can do.

    /** Out to the title, saving, and into the same world again. The scene goes on with its next tick once inside. */
    void leaveAndComeBack() {
        leaveAndComeBack(() -> { });
    }

    /** @param meanwhile with the world closed and everything of it on the disk */
    void leaveAndComeBack(Runnable meanwhile) {
        settle();
        mc.level.disconnect();
        mc.disconnect(new GenericMessageScreen(Component.literal("playtest")));
        meanwhile.run();
        mc.createWorldOpenFlows().openWorld("playtest", () -> check("the world opens again", false, "refused"));
    }

    /**
     * Until no part of the world is half loaded: Minecraft 1.21.1 never finishes closing a world with one. Its
     * {@code ChunkMap.processUnloads} tries again and again without letting go of the thread that the load waits for.
     */
    private void settle() {
        settling = true; // The server must not wait for this game meanwhile: it would load nothing.
        String busy = "";
        try {
            for (int tries = 0; tries < 600; tries++) {
                busy = server(p -> halfLoaded(p.server));
                if (busy.isEmpty()) return;
                Thread.sleep(50);
            }
            check("nothing is half loaded when they leave", false, busy);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            settling = false;
        }
    }

    private static String halfLoaded(MinecraftServer server) {
        try {
            var field = ChunkMap.class.getDeclaredField("visibleChunkMap");
            field.setAccessible(true);
            List<String> busy = new ArrayList<>();
            for (ServerLevel level : server.getAllLevels()) {
                for (Object each : ((Map<?, ?>) field.get(level.getChunkSource().chunkMap)).values()) {
                    ChunkHolder holder = (ChunkHolder) each;
                    if (holder.getGenerationRefCount() != 0) {
                        busy.add(level.dimension().location() + " " + holder.getPos() + " " + holder.getPersistedStatus()
                                + " level " + holder.getTicketLevel());
                    }
                }
            }
            return busy.isEmpty() ? "" : busy.size() + ": " + busy.subList(0, Math.min(12, busy.size()));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    LocalPlayer player() {
        return mc.player;
    }

    /** Runs on the server thread and waits for the answer. */
    <T> T server(Function<ServerPlayer, T> job) {
        onlyFirst();
        MinecraftServer server = mc.getSingleplayerServer();
        if (server.isSameThread()) {
            // One job that asks for another would wait for itself.
            return job.apply(own(server));
        }
        return server.submit(() -> job.apply(own(server))).join();
    }

    /** The player of this game. Whoever comes back from the dead is last on the list. */
    private static ServerPlayer own(MinecraftServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        return players.stream().filter(p -> server.isSingleplayerOwner(p.getGameProfile())).findFirst().orElseGet(players::getFirst);
    }

    private static void onlyFirst() {
        if (Pair.SECOND) {
            throw new IllegalStateException("the second game has neither the server nor the report: ask from the first one");
        }
    }

    /** The second player. Only in scenes marked {@code pair}. */
    Other other() {
        if (other == null) {
            throw new IllegalStateException("there is one only in the scenes marked \"pair\" (runPlaytestPair)");
        }
        return other;
    }

    /**
     * What the second player does reaches the server this many ticks late, and what happens there reaches them as late:
     * twice this, there and back. Every scene starts at 0. The first player plays where the server is: no delay.
     */
    void delay(int ticks) {
        delay(ticks, ticks);
    }

    /** The same, with one delay for what they do and another for what they are told. */
    void delay(int in, int out) {
        DelayedPipe.set(other().server(p -> p.connection.getConnection().channel()), in, out);
    }

    // What the second game does by itself. The first one asks for the rest with Other.play and Other.ask.

    /** The beginning of each of its ticks. */
    void follow() {
        beforeSteps();
        lookAhead();
    }

    /** What it has in front: {@link PairLine#IN_THE_WORLD} when its player can play. */
    String where() {
        if (mc.player != null && mc.level != null && mc.screen == null) {
            return PairLine.IN_THE_WORLD;
        }
        return mc.screen == null ? "nothing" : mc.screen.getClass().getSimpleName() + " '" + mc.screen.getTitle().getString()
                + "' " + thrownOutFor();
    }

    /** Into the world that the first game has opened, or out of the grave if they are already there. */
    void join(int port) {
        if (mc.level != null) {
            if (mc.player.isDeadOrDying()) {
                mc.player.respawn();
            }
            mc.setScreen(null);
        } else if (!(mc.screen instanceof ConnectScreen)) {
            String address = "localhost:" + port;
            ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address),
                    new ServerData("playtest", address, ServerData.Type.OTHER), false, null);
        }
    }

    /** The reason on the screen of whoever has been thrown out, by its key; empty on any other screen. */
    String thrownOutFor() {
        if (!(mc.screen instanceof DisconnectedScreen)) {
            return "";
        }
        try {
            var details = DisconnectedScreen.class.getDeclaredField("details");
            details.setAccessible(true);
            Component reason = ((DisconnectionDetails) details.get(mc.screen)).reason();
            return reason.getContents() instanceof TranslatableContents words ? words.getKey() : reason.getString();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    void shotTo(String file) {
        wantedFile = Path.of(file);
    }

    /** Down for one tick, with its click, as a person would. */
    void tap(KeyMapping key) {
        press(key);
        tapped.add(key);
    }

    void press(KeyMapping key) {
        KeyMapping.set(key.getKey(), true);
        KeyMapping.click(key.getKey());
    }

    void release(KeyMapping key) {
        KeyMapping.set(key.getKey(), false);
    }

    /** Minecraft only goes on mining while it holds the mouse, and it does not take it with its window behind another one. */
    void holdsMouse(boolean holds) {
        try {
            var held = MouseHandler.class.getDeclaredField("mouseGrabbed");
            held.setAccessible(true);
            held.setBoolean(mc.mouseHandler, holds);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * A close camera that follows the player, without the interface: 0 looks from behind, 90 from the
     * player's right, 180 from the front, 270 from the left. {@link #view} goes back to the game's own.
     */
    void orbit(float yaw, float pitch, double distance) {
        view(CameraType.THIRD_PERSON_BACK);
        orbiting = true;
        orbitYaw = yaw;
        orbitPitch = pitch;
        orbitDistance = distance;
        mc.options.hideGui = true;
        mc.options.damageTiltStrength().set(0.0); // Or it looks at the ground just when a blow lands.
    }

    /** A camera that stands still in the world, without the interface, whatever the player does. */
    void film(Vec3 from, Vec3 at) {
        view(CameraType.THIRD_PERSON_BACK);
        filmFrom = from;
        filmAt = at;
        mc.options.hideGui = true;
        mc.options.damageTiltStrength().set(0.0);
    }

    void turnCamera(ViewportEvent.ComputeCameraAngles event) {
        if (filmFrom != null) {
            Vec3 way = filmAt.subtract(filmFrom);
            event.setYaw((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
            event.setPitch((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
        }
        if (orbiting && mc.player != null) {
            event.setYaw(mc.player.getYRot() - orbitYaw);
            event.setPitch(orbitPitch);
        }
    }

    /** Minecraft puts the camera at the eyes and then moves it back; here it starts from the middle of the body. */
    void placeCamera(CalculateDetachedCameraDistanceEvent event) {
        if (filmFrom == null && !orbiting || mc.player == null) {
            return;
        }
        try {
            var move = Camera.class.getDeclaredMethod("setPosition", Vec3.class);
            move.setAccessible(true);
            move.invoke(event.getCamera(), filmFrom != null ? filmFrom
                    : mc.player.getPosition(event.getCamera().getPartialTickTime()).add(0, 1.0, 0));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        event.setDistance(filmFrom != null ? 0 : (float) orbitDistance);
    }

    /** How many chunks are seen. Every scene starts at 4 on the flat world and at 10 on a normal one. */
    void renderDistance(int chunks) {
        if (mc.options.renderDistance().get() != chunks) {
            mc.options.renderDistance().set(chunks);
            mc.options.broadcastOptions(); // The server sends no more land than it was asked for.
        }
    }

    /** Far away at once. The place may not exist yet: {@link #loaded} says when it is there and drawn. */
    void travel(double toX, double toY, double toZ, GameType as) {
        calm = -MOVES;
        server(p -> {
            p.setGameMode(as);
            p.teleportTo(p.serverLevel(), toX, toY, toZ, 0, 0);
            return null;
        });
    }

    /** Ticks until the client knows that it is somewhere else. */
    private static final int MOVES = 12;
    private int calm;

    /** Taken somewhere else by other means than {@link #travel}: {@link #loaded} begins to count again. */
    void moved() {
        calm = -MOVES;
    }

    /** The land around the player is there and drawn, and has been for a moment. To be asked every tick. */
    boolean loaded() {
        calm = drawn() ? calm + 1 : 0;
        return calm >= 6;
    }

    private boolean drawn() {
        int far = mc.options.renderDistance().get() - 1;
        for (int i = -far; i <= far; i += far) {
            for (int j = -far; j <= far; j += far) {
                // The corners of the square are farther than it sees.
                double share = i != 0 && j != 0 ? 0.7 : 1;
                if (!mc.level.getChunkSource().hasChunk((mc.player.getBlockX() >> 4) + (int) (i * share),
                        (mc.player.getBlockZ() >> 4) + (int) (j * share))) {
                    return false;
                }
            }
        }
        return mc.levelRenderer.hasRenderedAllSections();
    }

    /** From this point towards that one, as a spectator and without the interface. Until the next scene. */
    void watch(Vec3 eye, Vec3 at) {
        calm = -MOVES;
        view(CameraType.FIRST_PERSON);
        mc.options.hideGui = true;
        holdLook = false;
        Vec3 way = at.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        float down = (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        server(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(p.serverLevel(), eye.x, eye.y - p.getEyeHeight(), eye.z, yaw, down);
            return null;
        });
    }

    void view(CameraType type) {
        orbiting = false;
        filmFrom = null;
        mc.options.hideGui = false;
        mc.options.damageTiltStrength().set(1.0);
        mc.options.setCameraType(type);
    }

    void mainHand(HumanoidArm arm) {
        mc.options.mainHand().set(arm);
        mc.options.broadcastOptions();
    }

    void give(int slot, ItemStack stack) {
        server(p -> {
            p.getInventory().setItem(slot, stack);
            return null;
        });
    }

    /** A mob in front ({@code ahead}) and to the left ({@code left}) of the starting point. */
    <T extends Mob> T spawn(EntityType<T> type, double ahead, double left, boolean ai) {
        return server(p -> {
            T mob = type.create(p.serverLevel());
            mob.setNoAi(!ai);
            mob.setPersistenceRequired();
            mob.moveTo(x + left, y, z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    /** On the server: what every scene starts knowing. Also for a second player, who otherwise knows nothing. */
    static void teachUsual(ServerPlayer player) {
        PlayerProgress progress = new PlayerProgress();
        progress.state().setKnown(USUAL);
        player.setData(ProgressAttachments.PROGRESS, progress);
    }

    /** Exactly these abilities and no others; none at all without arguments. */
    void knowOnly(Ability... abilities) {
        server(p -> {
            ProgressAttachments.of(p).state().setKnown(List.of(abilities));
            ProgressAttachments.sync(p);
            return null;
        });
    }

    /** The scale of the interface, as in the video options. Every scene starts at 2. */
    void interfaceScale(int scale) {
        if (mc.options.guiScale().get() != scale) {
            mc.options.guiScale().set(scale);
            mc.resizeDisplay();
        }
    }

    /** Puts the pointer on a point of the open screen, in the units of the interface. */
    void point(double guiX, double guiY) {
        try {
            var window = mc.getWindow();
            for (String axis : List.of("xpos", "ypos")) {
                var field = MouseHandler.class.getDeclaredField(axis);
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, axis.equals("xpos")
                        ? guiX * window.getScreenWidth() / window.getGuiScaledWidth()
                        : guiY * window.getScreenHeight() / window.getGuiScaledHeight());
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        if (mc.screen != null) {
            mc.screen.mouseMoved(guiX, guiY);
        }
    }

    /** On the server, also for the player: their own game hears of it later. */
    float health(LivingEntity e) {
        return server(p -> (e == mc.player ? p : e).getHealth());
    }

    float essence() {
        return server(p -> SorceryAttachments.state(p).essence());
    }

    float stamina() {
        return server(p -> Stamina.state(p).amount());
    }

    /** What the player's own bar shows. */
    float staminaShown() {
        return Stamina.state(mc.player).amount();
    }

    /** Nothing else to see here: on to the next scene. */
    void endScene() {
        tick = Math.max(tick, scenes.get(current).lastTick());
    }

    void shot(String name) {
        wantedShot = name;
    }

    /** The name of the scene being played. */
    String scene() {
        return scenes.get(current).name;
    }

    void check(String what, boolean ok, Object got) {
        onlyFirst();
        Scene scene = current >= 0 && current < scenes.size() ? scenes.get(current) : null;
        boolean again = !ok && scene != null && Pace.hurries(scene) && repeatable.contains(scene.name);
        String line = (ok ? "PASS " : again ? HURRIED : "FAIL ") + (scene != null ? scene.name : "-") + " | " + what + " | got " + got;
        report.add(line);
        LOGGER.info("PLAYTEST {}", line);
        if (again) {
            stumbles++;
        } else if (!ok) {
            failures++;
        }
    }

    private void finish() {
        finished = true;
        failures += stumbles; // It ends here, and they will not be played again.
        develop();
        if (pair != null) {
            gatherOthers();
            pair.end();
        }
        shots.forEach((scene, files) -> {
            try {
                sheet(scene, files);
            } catch (IOException e) {
                LOGGER.error("Could not make the sheet of {}", scene, e);
            }
        });
        String summary = "PLAYTEST " + (failures == 0 ? "PASSED" : "FAILED") + ": "
                + report.stream().filter(line -> !line.startsWith(HURRIED)).count() + " checks, " + failures + " failed";
        report.add(summary);
        LOGGER.info(summary);
        try {
            Files.write(out.resolve("report.txt"), report);
        } catch (IOException e) {
            LOGGER.error("Could not write the report", e);
        }
        if (failures == 0) {
            closing = CLOSE_AFTER_TICKS;
        } else {
            Runtime.getRuntime().halt(1); // So that Gradle fails. The world is thrown away anyway.
        }
    }

    /** Puts the pictures of the second game after ours, and closes it. */
    private void gatherOthers() {
        if (pair.tick() == null) {
            try {
                other.ask(o -> {
                    o.develop();
                    return null;
                });
            } catch (IllegalStateException e) {
                check("the second game saves its pictures", false, e.getMessage());
            }
            pair.tick(); // By now it has answered to everything: what went wrong at the very end counts too.
        }
        other.shots().forEach((scene, files) -> {
            List<Path> there = files.stream().filter(Files::exists).toList();
            if (there.size() < files.size()) {
                check("the second game takes its pictures of " + scene, false, there);
            }
            if (!there.isEmpty()) {
                shots.computeIfAbsent(scene, s -> new ArrayList<>()).addAll(there);
            }
        });
    }

    /** From any thread, when this game no longer listens: says why in the report and ends at once. */
    void giveUp(String what, String why) {
        String line = "FAIL - | " + what + " | got " + why;
        LOGGER.error("PLAYTEST {}", line);
        try {
            List<String> all = new ArrayList<>(List.copyOf(report));
            all.add(line);
            all.add("PLAYTEST FAILED: it had to be cut short");
            Files.write(out.resolve("report.txt"), all);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Could not write the report", e);
        }
        Runtime.getRuntime().halt(1);
    }

    /**
     * Leaves the world as a player would. Minecraft can spin for ever if it is still generating chunks by then
     * ({@code ChunkMap.scheduleUnload}), so nothing may be half loaded by then, and it is not waited for without end.
     */
    private void close() {
        Thread watch = new Thread(() -> {
            try {
                Thread.sleep(CLOSE_WITHIN_MILLIS);
            } catch (InterruptedException e) {
                return;
            }
            String line = "FAIL - | the world closes | got still open after " + CLOSE_WITHIN_MILLIS / 1000 + " s";
            LOGGER.error("PLAYTEST {}", line);
            try {
                Files.writeString(out.resolve("report.txt"), line + System.lineSeparator(), StandardOpenOption.APPEND);
            } catch (IOException e) {
                LOGGER.error("Could not write the report", e);
            }
            Runtime.getRuntime().halt(1);
        }, "playtest-close");
        watch.setDaemon(true);
        watch.start();
        settle();
        mc.stop();
    }

    private void sheet(String scene, List<Path> files) throws IOException {
        int columns = Math.min(4, files.size());
        int w = 400;
        int h = 0;
        BufferedImage sheet = null;
        Graphics2D g = null;
        for (int i = 0; i < files.size(); i++) {
            BufferedImage image = ImageIO.read(files.get(i).toFile());
            if (closeUps.contains(files.get(i))) {
                image = image.getSubimage(image.getWidth() / 4, image.getHeight() / 4, image.getWidth() / 2,
                        image.getHeight() / 2);
            }
            if (sheet == null) {
                h = w * image.getHeight() / image.getWidth();
                sheet = new BufferedImage(w * columns, h * ((files.size() + columns - 1) / columns),
                        BufferedImage.TYPE_INT_RGB);
                g = sheet.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.setColor(Color.YELLOW);
            }
            g.drawImage(image, i % columns * w, i / columns * h, w, h, null);
            g.drawString(files.get(i).getFileName().toString(), i % columns * w + 4, i / columns * h + 14);
        }
        ImageIO.write(sheet, "png", out.resolve("sheet-" + scene + ".png").toFile());
    }
}
