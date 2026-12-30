package dev.doomforge.story;

import dev.doomforge.config.StoryConfig;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.story.core.Heard;
import dev.doomforge.story.core.Line;
import dev.doomforge.story.core.SceneScript;
import dev.doomforge.story.core.ScenePlay;
import dev.doomforge.story.core.ScenePlay.State;
import dev.doomforge.story.StoryScene.Purpose;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Plays the scenes of the saga. Nobody is stopped to listen: a line is on the screen while its hearers walk, and is cut short
 * if they leave or have to fight. What is left half done has not been seen, so it is played again.
 *
 * <p>Only on the server, and only on its thread. Without the saga, or without its story, nothing happens.
 */
public final class StoryRunner {
    private static final int SPOTS_EVERY = 10;
    private static final List<SceneSpot> SPOTS = new ArrayList<>();
    /** The earliest first. */
    private static final List<StoryScene> RUNNING = new ArrayList<>();
    /** What had been said of each scene when it was left because they died. Until the game is closed. */
    private static final Map<String, Heard> HEARD = new HashMap<>();

    private StoryRunner() {
    }

    // ---- What the rest of the mod calls

    /** Register once, while the mod loads. */
    public static void place(SceneSpot spot) {
        SPOTS.add(spot);
    }

    /**
     * Begins a scene here and now, for whoever is near. If all of them have already seen it they only hear its last line, and
     * nothing of a fight. While they are in another it waits for that one to end.
     *
     * <p>If they leave it half done nobody begins it again but whoever called this: do it each time that its occasion comes,
     * until {@link dev.doomforge.saga.core.Story#seen} says that it is done; or use a {@link SceneSpot}.
     *
     * @return whether it began: not without a story, if it is already being played, if nobody is here to see it or if there
     *         is nothing left of it to tell
     */
    public static boolean start(SceneScript script, ServerLevel level, Vec3 at, Stage stage) {
        if (!StoryConfig.enabled() || script.name().isEmpty() || playing(script.name()).isPresent()) {
            return false;
        }
        StoryScene scene = scene(script, level, at, stage, Purpose.FIRST, 0);
        List<ServerPlayer> near = level.players().stream().filter(scene::reaches).toList();
        if (near.isEmpty()) {
            return false;
        }
        int from = HEARD.getOrDefault(script.name(), Heard.NOTHING).from(near.stream().map(Entity::getUUID).toList());
        if (from > 0) {
            scene = scene(script, level, at, stage, Purpose.FIRST, from);
        }
        if (near.stream().allMatch(p -> SagaRecord.of(p).story().seen(script.name()))) {
            Optional<SceneScript> again = script.again(stage.facts());
            if (again.isEmpty()) {
                return false;
            }
            scene = scene(again.get(), level, at, stage, Purpose.AGAIN, 0);
        }
        RUNNING.add(scene);
        return true;
    }

    private static StoryScene scene(SceneScript script, ServerLevel level, Vec3 at, Stage stage, Purpose purpose, int from) {
        return new StoryScene(script, level, at, stage, purpose, new ScenePlay(script, Texts.words(), stage.facts(), from));
    }

    /**
     * Something said in passing, outside any scene. Dropped, and false, if somebody near is already listening to something, or
     * fights and it is longer than a shout.
     */
    public static boolean remark(ServerLevel level, Vec3 from, Line line, Stage stage) {
        if (!StoryConfig.enabled()) {
            return false;
        }
        StoryScene scene = scene(SceneScript.remark(line), level, from, stage, Purpose.PASSING, 0);
        List<ServerPlayer> near = level.players().stream().filter(scene::reaches).toList();
        if (near.isEmpty() || near.stream().anyMatch(p -> listening(p) || Danger.near(p) && !Texts.words().brief(line))) {
            return false;
        }
        RUNNING.add(scene);
        return true;
    }

    /** Something has happened to this player that some scene they are in may be waiting for. */
    public static void signal(ServerPlayer player, String signal) {
        for (StoryScene scene : List.copyOf(RUNNING)) {
            if (scene.attends(player)) {
                scene.signal(signal);
            }
        }
    }

    /** This player is in some scene, or somebody is telling them something. */
    public static boolean listening(ServerPlayer player) {
        return RUNNING.stream().anyMatch(scene -> scene.attends(player));
    }

    /** The one of this name, if it is being played now. */
    public static Optional<StoryScene> playing(String scene) {
        return RUNNING.stream().filter(s -> s.isOf(scene)).findFirst();
    }

    // ---- The game bus

    static void onServerTick(ServerTickEvent.Post event) {
        if (RUNNING.isEmpty() && (SPOTS.isEmpty() || event.getServer().getTickCount() % SPOTS_EVERY != 0)) {
            return;
        }
        if (!StoryConfig.enabled()) {
            leaveAll();
            return;
        }
        List<StoryScene> earlier = new ArrayList<>();
        // What a scene does may begin another.
        for (StoryScene scene : List.copyOf(RUNNING)) {
            State state = scene.tick(player -> earlier.stream().noneMatch(s -> s.attends(player)));
            earlier.add(scene);
            if (state != State.PLAYING) {
                RUNNING.remove(scene);
                if (state == State.LEFT && !scene.dead().isEmpty()) {
                    HEARD.put(scene.name(), new Heard(scene.dead()));
                } else {
                    HEARD.remove(scene.name());
                }
                scene.end(state);
            }
        }
        if (event.getServer().getTickCount() % SPOTS_EVERY == 0) {
            SPOTS.forEach(spot -> look(event.getServer(), spot));
        }
    }

    private static void look(MinecraftServer server, SceneSpot spot) {
        if (playing(spot.script().name()).isPresent()) {
            return;
        }
        GlobalPos where = spot.where().apply(server).orElse(null);
        ServerLevel level = where == null ? null : server.getLevel(where.dimension());
        if (level == null) {
            return;
        }
        Vec3 at = Vec3.atBottomCenterOf(where.pos());
        // From further than the scene reaches it could not begin for them, and would again and again for those inside.
        double reach = Math.min(spot.reach(), spot.script().within());
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && player.position().closerThan(at, reach)
                    && !SagaRecord.of(player).story().seen(spot.script().name()) && !listening(player) && spot.ready().test(player)) {
                start(spot.script(), level, at, spot.stage().apply(player));
                return;
            }
        }
    }

    private static void leaveAll() {
        List<StoryScene> all = List.copyOf(RUNNING);
        RUNNING.clear();
        all.forEach(scene -> scene.end(State.LEFT));
    }

    /** As if nobody had ever told anything. Nothing in the game does. */
    public static void reset() {
        leaveAll();
        HEARD.clear();
    }

    /** Before the world is saved: what a scene had put in it goes. */
    static void onServerStopping(ServerStoppingEvent event) {
        leaveAll();
    }

    static void onServerStopped(ServerStoppedEvent event) {
        RUNNING.clear();
        HEARD.clear();
    }

    /** Clicking on whoever speaks passes the line. */
    static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        for (StoryScene scene : List.copyOf(RUNNING)) {
            // The other hand is asked right after, for the same click.
            if (event.getHand() == InteractionHand.MAIN_HAND && scene.touched(player, event.getTarget())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                return;
            }
        }
    }

    /** Whoever is in a scene without a fight is not hurt while it goes on. */
    static void onDamage(LivingIncomingDamageEvent event) {
        Danger.onDamage(event);
        if (event.getEntity() instanceof ServerPlayer player && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && RUNNING.stream().anyMatch(scene -> scene.shelters(player))) {
            event.setCanceled(true);
        }
    }

    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RUNNING.forEach(scene -> scene.died(player));
        }
    }
}
