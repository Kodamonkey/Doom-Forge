package dev.doomforge.folk;

import dev.doomforge.config.SagaConfig;
import dev.doomforge.folk.core.Cell;
import dev.doomforge.folk.core.Footing;
import dev.doomforge.folk.core.Gesture;
import dev.doomforge.folk.core.Home;
import dev.doomforge.folk.core.Sayings;
import dev.doomforge.folk.core.Who;
import dev.doomforge.saga.core.Spot;
import dev.doomforge.story.Stage;
import dev.doomforge.story.StoryRunner;
import dev.doomforge.story.core.Line;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The neighbours. The world remembers who has come back and where they live; their body appears when somebody comes near and goes
 * when nobody is. Only on the server, and only on its thread. Without the saga there is nobody.
 *
 * <p>Whoever tells the story calls {@link #settle} once each of them has a place, {@link #stage} and {@link #say} for what they do
 * in a scene, and makes its {@link Stage} a {@link Cast} so that they speak with their own mouth.
 */
public final class Folk {
    /** Blocks from a player at which they have a body and think. */
    static final double THINKS = 48;
    /** And from which they lose it again. */
    private static final double GONE = 56;
    private static final int LOOK_EVERY = 10;
    /** Ticks until somebody whose body was taken away has another. */
    private static final int BACK_AFTER = 40;
    /** Between two things said in passing, whoever says them. */
    private static final int QUIET = 6000;
    /** Cosine of the edge of what a player sees. */
    private static final double SEEN = 0.4;
    /** Further than this from their place they do not walk back: they wait until nobody looks. */
    private static final double WALKS_HOME = 14;

    private static final Map<Who, Neighbour> BODIES = new EnumMap<>(Who.class);
    private static final Map<Who, Act> ACTS = new EnumMap<>(Who.class);
    private static final Map<Who, Integer> LOST = new EnumMap<>(Who.class);
    private static final Map<Who, Sayings> SAYINGS = new EnumMap<>(Who.class);
    private static int quietUntil;

    /** What a scene has asked of somebody: another body would go on with it. */
    private record Act(ServerLevel level, Vec3 at, @Nullable Float facing, Gesture gesture, int until) {
    }

    /** A stage on which the neighbours speak with their own mouth. */
    public interface Cast extends Stage {
        @Nullable
        @Override
        default Entity who(String speaker) {
            return Who.of(speaker).flatMap(Folk::body).orElse(null);
        }
    }

    private static final Cast CAST = new Cast() {
    };

    private Folk() {
    }

    // ---- What the rest of the mod calls

    /**
     * They live here from now on, and it is saved. False if they already did, or without the saga.
     *
     * @param post   the block where they stand while they work
     * @param facing where they look then, in degrees
     */
    public static boolean settle(MinecraftServer server, Who who, GlobalPos post, float facing) {
        BlockPos at = post.pos();
        Home home = new Home(new Spot(post.dimension().location().toString(), at.getX(), at.getY(), at.getZ()), Math.round(facing));
        if (!RefugeWorld.change(server, refuge -> refuge.settling(who, home))) {
            return false;
        }
        body(who).filter(body -> body.level().dimension() == post.dimension()).ifPresent(body -> body.livesAt(at, facing));
        return true;
    }

    /** They no longer live anywhere. Their body goes as soon as nobody looks at it. */
    public static boolean leave(MinecraftServer server, Who who) {
        body(who).ifPresent(Neighbour::livesNowhere);
        return RefugeWorld.change(server, refuge -> refuge.leaving(who));
    }

    public static Optional<GlobalPos> home(MinecraftServer server, Who who) {
        return RefugeWorld.of(server).home(who).flatMap(home -> Optional.ofNullable(ResourceLocation.tryParse(home.at().dimension()))
                .map(id -> GlobalPos.of(ResourceKey.create(Registries.DIMENSION, id), new BlockPos(home.at().x(), home.at().y(), home.at().z()))));
    }

    /** Their body, while they have one. */
    public static Optional<Neighbour> body(Who who) {
        return Optional.ofNullable(BODIES.get(who)).filter(body -> !body.isRemoved());
    }

    /**
     * In a scene: they go there, do this for so long and then go back to their own business. Nothing else reaches them meanwhile.
     * They need not live anywhere. If they are near they walk, and if not they are there at once.
     *
     * @param facing where they look, in degrees; null, towards whoever is nearest (with {@link Gesture#TURN_BACK}, away)
     * @return whether they have a body there: not without the saga, nor if nobody is near to see it
     */
    public static boolean stage(ServerLevel level, Who who, Vec3 at, @Nullable Float facing, Gesture gesture, int ticks) {
        if (!SagaConfig.enabled()) {
            return false;
        }
        Act act = new Act(level, at, facing, gesture, level.getServer().getTickCount() + ticks);
        ACTS.put(who, act);
        LOST.remove(who);
        Neighbour body = body(who).orElse(null);
        if (body != null && body.level() == level) {
            body.stage(at, facing, gesture, ticks);
            return true;
        }
        dismiss(who);
        return attend(level.getServer(), who);
    }

    /** The same, looking at whoever is nearest. */
    public static boolean stage(ServerLevel level, Who who, Vec3 at, Gesture gesture, int ticks) {
        return stage(level, who, at, null, gesture, ticks);
    }

    /** The scene no longer needs them. */
    public static void unstage(Who who) {
        ACTS.remove(who);
        body(who).ifPresent(Neighbour::unstage);
    }

    /**
     * They say this, outside any scene. Dropped, and false, if they are not here, if somebody near is already listening to something
     * or if there is a fight and it is longer than a shout.
     *
     * @param key of its text, {@code saga.doomforge...}
     */
    public static boolean say(Who who, String key) {
        Neighbour body = body(who).orElse(null);
        if (body == null || !StoryRunner.remark((ServerLevel) body.level(), body.position(), new Line(who.id(), key), CAST)) {
            return false;
        }
        body.glances();
        return true;
    }

    // ---- For their bodies

    /** Something for whoever passes by, if nobody has said anything for a while. */
    static void passing(Neighbour body) {
        int now = body.level().getServer().getTickCount();
        if (now >= quietUntil && body(body.who()).filter(b -> b == body).isPresent()) {
            speaks(body);
        }
    }

    /** What comes next of what they have to say; then all of them are quiet for a while. */
    private static void speaks(Neighbour body) {
        Sayings sayings = SAYINGS.computeIfAbsent(body.who(), who -> new Sayings(who, 0));
        if (say(body.who(), sayings.next())) {
            sayings.said();
            quietUntil = body.level().getServer().getTickCount() + QUIET;
        }
    }

    /** Whether somebody has them in front of their eyes. */
    public static boolean isWatched(LivingEntity body) {
        return body.level().players().stream().anyMatch(player -> {
            Vec3 way = body.getEyePosition().subtract(player.getEyePosition());
            return way.length() < GONE && (way.length() < 2 || player.getViewVector(1).dot(way.normalize()) > SEEN) && player.hasLineOfSight(body);
        });
    }

    // ---- The game bus

    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % LOOK_EVERY != 0) {
            return;
        }
        for (Who who : Who.values()) {
            attend(server, who);
        }
    }

    /** Gives them a body or takes it away, whatever should be. Whether they have one now. */
    private static boolean attend(MinecraftServer server, Who who) {
        int now = server.getTickCount();
        ACTS.computeIfPresent(who, (w, act) -> now >= act.until ? null : act);
        Neighbour body = BODIES.get(who);
        if (body != null && body.isRemoved()) {
            BODIES.remove(who);
            LOST.put(who, now + BACK_AFTER);
            body = null;
        }
        if (!SagaConfig.enabled()) {
            ACTS.remove(who);
            dismiss(who);
            return false;
        }
        Act act = ACTS.get(who);
        GlobalPos home = home(server, who).orElse(null);
        if (body != null) {
            boolean stays = act != null || home != null && home.dimension() == body.level().dimension()
                    && body.position().closerThan(Vec3.atBottomCenterOf(home.pos()), WALKS_HOME);
            if (!isNear(body.level().players(), body.position(), GONE) || !stays && !isWatched(body)) {
                dismiss(who);
                return false;
            }
            return true;
        }
        if (act == null && home == null || now < LOST.getOrDefault(who, 0)) {
            return false;
        }
        ServerLevel level = act != null ? act.level : server.getLevel(home.dimension());
        Vec3 at = act != null ? act.at : Vec3.atBottomCenterOf(home.pos());
        if (level == null || !isNear(level.players(), at, THINKS) || !level.isPositionEntityTicking(BlockPos.containing(at))) {
            return false;
        }
        Neighbour born = FolkEntities.TYPES.get(who).get().create(level);
        if (act == null) {
            FolkGround ground = new FolkGround(level, at, born);
            Optional<Cell> place = Footing.near(ground, FolkGround.cell(home.pos()));
            if (place.isEmpty()) {
                return false; // There is no floor to stand on any more.
            }
            at = ground.floor(place.get());
        }
        float facing = RefugeWorld.of(server).home(who).map(h -> (float) h.facing()).orElse(0F);
        float turned = act != null && act.facing != null ? act.facing : facing;
        born.moveTo(at.x, at.y, at.z, turned, 0);
        born.yBodyRot = born.yHeadRot = turned;
        if (home != null && home.dimension() == level.dimension()) {
            born.livesAt(home.pos(), facing);
        }
        if (act != null) {
            born.stage(null, act.facing, act.gesture, act.until - now);
        }
        if (!level.addFreshEntity(born)) {
            return false;
        }
        BODIES.put(who, born);
        return true;
    }

    private static boolean isNear(Iterable<? extends Player> players, Vec3 at, double blocks) {
        for (Entity player : players) {
            if (player.position().closerThan(at, blocks)) {
                return true;
            }
        }
        return false;
    }

    private static void dismiss(Who who) {
        Neighbour body = BODIES.remove(who);
        if (body != null) {
            body.discard();
        }
    }

    /** Before the world is saved. */
    static void onServerStopping(ServerStoppingEvent event) {
        forget();
    }

    private static void forget() {
        for (Who who : Who.values()) {
            dismiss(who);
        }
        ACTS.clear();
        LOST.clear();
        SAYINGS.clear();
        quietUntil = 0;
    }

    /** As if nobody had ever come back. Nothing in the game does. */
    public static void reset(MinecraftServer server) {
        forget();
        RefugeWorld.reset(server);
    }

    /** On both sides: a click on them is for talking, whatever is in the hand. After the scenes, which may have a use for it. */
    static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Neighbour body)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        if (event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND && !body.isStaged()) {
            body.talks(player);
            speaks(body);
        }
    }
}
