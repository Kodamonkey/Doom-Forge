package dev.doomforge.playtest;

import com.mojang.logging.LogUtils;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.grave.Graves;
import dev.doomforge.path.PlayerPath;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.client.ClientProgress;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.stamina.Stamina;
import dev.doomforge.stamina.core.StaminaState;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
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
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.slf4j.Logger;

/**
 * Makes a flat world, plays every {@link Scenes scene} with real key presses, checks the results and
 * takes pictures. Leaves everything in the game folder: report.txt and one sheet of pictures per scene.
 *
 * <p>With {@code -Pterrain=<seed>} it opens a normal world of that seed instead, with its structures, and plays only
 * the scenes marked with {@link Scene#inTerrain}: {@code runPlaytest -Pterrain=7 -Pscenes=ruin-land}. There
 * {@link #travel} and {@link #loaded} go to a place and wait for it, and {@link #watch} looks at it from anywhere.
 */
final class Playtest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Ticks between putting the world in order and the first step of a scene. */
    private static final int SETTLE = 12;
    /** Ticks a scene may be ahead of the server before it waits for it. */
    private static final int MAY_LEAD = 3;
    private static final int MAX_CRASHES = 5;
    private static final int WARM_UP = 60;
    private static final int USUAL_SCALE = 2;
    /**
     * What {@link #reset} teaches: all but what raises a maximum or changes what light weapons do, for scenes count on
     * the plain ones.
     */
    private static final Set<Ability> USUAL = EnumSet.complementOf(EnumSet.of(Ability.LONG_BREATH, Ability.ESSENCE_WELL,
            Ability.DOUBLE_EDGE, Ability.WIND_BLADE, Ability.STEEL_CROSS, Ability.COUNTER_EDGE, Ability.EDGE_STORM));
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
    private final Set<String> heard = new HashSet<>();
    private final List<KeyMapping> tapped = new ArrayList<>();
    private boolean started;
    private boolean finished;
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
    /** Playing in a normal world. */
    private boolean terrain;
    private int failures;
    private String wantedShot;
    /** Where the player starts every scene. */
    double x;
    double y;
    double z;
    float pitch;
    private int closing;
    private boolean orbiting;
    private float orbitYaw;
    private float orbitPitch;
    private double orbitDistance;
    /** Set by {@link #film}: where the camera stands and where it looks. */
    private Vec3 filmFrom;
    private Vec3 filmAt;
    boolean holdLook = true;

    void tick() {
        if (finished) {
            if (closing > 0 && --closing == 0) {
                close();
            }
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

    private void start() throws IOException {
        if (mc.getOverlay() != null || mc.screen == null) {
            return;
        }
        started = true;
        mc.options.onboardAccessibility = false;
        mc.options.pauseOnLostFocus = false;
        mc.options.tutorialStep = TutorialSteps.NONE;
        mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
        mc.options.renderDistance().set(4);
        interfaceScale(USUAL_SCALE);
        for (String old : List.of("saves", "shots")) {
            deleteOld(out.resolve(old));
        }
        Files.createDirectories(out.resolve("shots"));
        String only = System.getProperty("doomforge.playtest.scenes", "");
        String world = System.getProperty("doomforge.playtest.world", "");
        if (!world.isBlank()) {
            scenes.add(new OldWorldScenes(this).open());
            copyWorld(Path.of(world), out.resolve("saves").resolve("playtest"));
            mc.createWorldOpenFlows().openWorld("playtest", () -> {
                check("the world opens", false, "refused");
                finish();
            });
            return;
        }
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
        all.addAll(new MoveScenes(this).all());
        all.addAll(new GraveScenes(this).all());
        all.addAll(new ProgressScenes(this).all());
        all.addAll(new WawiTreeScenes(this).all());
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
        String seed = System.getProperty("doomforge.playtest.terrain", "");
        terrain = !seed.isBlank();
        for (Scene s : all) {
            if (s.terrain == terrain && (only.isBlank() || Stream.of(only.split(",")).anyMatch(s.name::contains))) {
                scenes.add(s);
            }
        }
        keepShare(System.getProperty("doomforge.playtest.share", ""));
        giveUpAfter = SPARE_TICKS + scenes.stream().mapToLong(s -> 2L * (s.lastTick() + SETTLE)
                + s.waits.values().stream().mapToLong(Scene.Wait::atMostTicks).sum()).sum();
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, null);
        mc.createWorldOpenFlows().createFreshLevel("playtest", new LevelSettings("playtest", GameType.SURVIVAL, false,
                Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT),
                new WorldOptions(terrain ? Long.parseLong(seed) : 1, terrain, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(terrain ? WorldPresets.NORMAL : WorldPresets.FLAT)
                        .value().createWorldDimensions(), new TitleScreen());
    }

    /** "2/3" keeps the second third of the scenes, measured by how long they take. */
    private void keepShare(String share) {
        if (share.isBlank()) {
            return;
        }
        int mine = Integer.parseInt(share.split("/")[0]);
        int shares = Integer.parseInt(share.split("/")[1]);
        long all = scenes.stream().mapToLong(s -> s.lastTick() + SETTLE).sum();
        long before = 0;
        for (Scene s : List.copyOf(scenes)) {
            if (before * shares / Math.max(1, all) != mine - 1) {
                scenes.remove(s);
            }
            before += s.lastTick() + SETTLE;
        }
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

    /** Only the playtest's own folder: the run configuration points the game at build/playtest or build/playtest-N. */
    private void deleteOld(Path folder) throws IOException {
        if (!out.getParent().endsWith("build") || !out.getFileName().toString().matches("playtest(-\\d+)?")) {
            throw new IOException("refusing to clean " + out);
        }
        if (Files.exists(folder)) {
            try (Stream<Path> files = Files.walk(folder)) {
                files.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            }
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
        tapped.forEach(k -> KeyMapping.set(k.getKey(), false));
        tapped.clear();
        mc.getToasts().clear();
        if (current < 0 || tick > scenes.get(current).lastTick()) {
            if (mc.player.isDeadOrDying()) {
                mc.player.respawn(); // The scene before ended with a death, and nobody plays from a grave.
                mc.setScreen(null);
                return;
            }
            if (++current >= scenes.size()) {
                finish();
                return;
            }
            tick = -SETTLE;
            waited = 0;
            played = 0;
            serverStart = mc.getSingleplayerServer().getTickCount();
            forgetSounds();
            if (!scenes.get(current).asLoaded) {
                reset();
            }
        }
        if (holdLook && mc.player != null) {
            mc.player.setYRot(0);
            mc.player.setXRot(pitch);
        }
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

    /** The scene being played now is one of those whose names begin like this. */
    boolean playing(String prefix) {
        int now = current;
        return now >= 0 && now < scenes.size() && scenes.get(now).name.startsWith(prefix);
    }

    void sound(PlaySoundEvent event) {
        heard.add(event.getName());
    }

    /** Whether this sound has reached the player since the scene started or since {@link #forgetSounds}. */
    boolean heard(SoundEvent sound) {
        return heard.contains(sound.getLocation().getPath());
    }

    void forgetSounds() {
        heard.clear();
    }

    /** Same place, same state, nothing left over from the scene before. */
    private void reset() {
        for (KeyMapping k : mc.options.keyMappings) {
            KeyMapping.set(k.getKey(), false);
        }
        mc.setScreen(null);
        ClientProgress.clear();
        view(CameraType.FIRST_PERSON);
        mainHand(HumanoidArm.RIGHT);
        interfaceScale(USUAL_SCALE);
        renderDistance(terrain ? 10 : 4);
        pitch = 10;
        holdLook = true;
        server(p -> {
            ServerLevel level = p.server.overworld(); // The scene before may have ended somewhere else.
            if (y == 0) {
                BlockPos spawn = level.getSharedSpawnPos();
                x = spawn.getX() + 0.5;
                y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spawn.getX(),
                        spawn.getZ());
                z = spawn.getZ() + 0.5;
            }
            level.setDayTime(6000);
            level.getEntities((Entity) null, new AABB(p.blockPosition()).inflate(80), e -> !(e instanceof Player))
                    .forEach(Entity::discard);
            BlockPos feet = BlockPos.containing(x, y, z);
            if (!terrain) {
                BlockPos.betweenClosed(feet.offset(-4, 0, -4), feet.offset(4, 5, 6))
                        .forEach(b -> level.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState()));
            }
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.getInventory().selected = 0;
            p.removeAllEffects();
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(20);
            // Nothing earned, no forge known, and every ability at hand.
            teachUsual(p);
            p.setRespawnPosition(level.dimension(), null, 0, false, false);
            // Scenes in a row would run out and have their dash refused.
            p.setData(Stamina.STATE, StaminaState.full(ServerConfig.stamina()));
            Stamina.sync(p);
            p.removeData(CombatAttachments.DATA);
            p.setData(CombatAttachments.STREAK, 0);
            p.setRemainingFireTicks(0);
            p.setData(SorceryAttachments.STATE, SorceryState.full(ServerConfig.sorcery()));
            p.syncData(SorceryAttachments.STATE);
            p.removeData(Graves.DATA);
            p.removeData(DeepAttachments.DEEDS);
            p.setData(PlayerPath.DATA, PlayerPath.veteran()); // No advice over the pictures, and no place on the map.
            p.teleportTo(level, x, y, z, 0, 0);
            return null;
        });
        mc.player.removeData(CombatAttachments.DATA);
        mc.player.getInventory().selected = 0;
    }

    void frame() {
        if (wantedShot == null || current < 0 || current >= scenes.size()) {
            return;
        }
        String scene = scenes.get(current).name;
        Path file = out.resolve("shots").resolve(scene + "-" + wantedShot + ".png");
        wantedShot = null;
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(file);
            shots.computeIfAbsent(scene, s -> new ArrayList<>()).add(file);
            if (orbiting) {
                closeUps.add(file);
            }
        } catch (IOException e) {
            LOGGER.error("Could not save {}", file, e);
        }
    }

    // What scenes can do.

    /** Out to the title, saving, and into the same world again. The scene goes on with its next tick once inside. */
    void leaveAndComeBack() {
        mc.level.disconnect();
        mc.disconnect(new GenericMessageScreen(Component.literal("playtest")));
        mc.createWorldOpenFlows().openWorld("playtest", () -> check("the world opens again", false, "refused"));
    }

    LocalPlayer player() {
        return mc.player;
    }

    /** Runs on the server thread and waits for the answer. */
    <T> T server(Function<ServerPlayer, T> job) {
        if (mc.getSingleplayerServer().isSameThread()) {
            // One job that asks for another would wait for itself.
            return job.apply(mc.getSingleplayerServer().getPlayerList().getPlayers().get(0));
        }
        return mc.getSingleplayerServer()
                .submit(() -> job.apply(mc.getSingleplayerServer().getPlayerList().getPlayers().get(0))).join();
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
        mc.screen.mouseMoved(guiX, guiY);
    }

    float health(LivingEntity e) {
        return server(p -> e.getHealth());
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

    void check(String what, boolean ok, Object got) {
        String line = (ok ? "PASS " : "FAIL ") + (current >= 0 && current < scenes.size() ? scenes.get(current).name : "-")
                + " | " + what + " | got " + got;
        report.add(line);
        LOGGER.info("PLAYTEST {}", line);
        if (!ok) {
            failures++;
        }
    }

    private void finish() {
        finished = true;
        shots.forEach((scene, files) -> {
            try {
                sheet(scene, files);
            } catch (IOException e) {
                LOGGER.error("Could not make the sheet of {}", scene, e);
            }
        });
        String summary = "PLAYTEST " + (failures == 0 ? "PASSED" : "FAILED") + ": " + report.size() + " checks, "
                + failures + " failed";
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

    /**
     * Leaves the world as a player would. Minecraft can spin for ever if it is still generating chunks by then
     * ({@code ChunkMap.scheduleUnload}), so it is given a moment before, and is not waited for without end.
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
