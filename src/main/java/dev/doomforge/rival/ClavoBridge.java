package dev.doomforge.rival;

import dev.doomforge.config.ClavoConfig;
import dev.doomforge.folk.Folk;
import dev.doomforge.murk.Murk;
import dev.doomforge.place.core.BridgeSite;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.WorldSaves;
import dev.doomforge.rival.core.ClavoMind;
import dev.doomforge.rival.core.ClavoRound;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.SagaWorld;
import dev.doomforge.saga.core.Site;
import dev.doomforge.saga.core.Spot;
import dev.doomforge.story.Missions;
import dev.doomforge.story.SceneSpot;
import dev.doomforge.story.Stage;
import dev.doomforge.story.StoryRunner;
import dev.doomforge.story.StoryScene;
import dev.doomforge.story.core.Line;
import dev.doomforge.story.core.Mission;
import dev.doomforge.story.core.SceneScript;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The bridge of {@link Clavo}: where it stands, who still has their duel to fight there, and what he says. There is one in each
 * world. What is saved is where it is and which round each player has got to; his body appears when one of them comes near.
 *
 * <p>Whoever tells the story calls {@link #offer} when its time has come, and that is all: the bridge is built as soon as there is
 * room for it out of everybody's sight, and he waits on it for ever. {@link #site} says where to take them and {@link #owes}
 * whether they have been there. The mission is {@link #MISSION}: {@code HEARD} once he has shouted, {@code ACCEPTED} when the duel
 * begins, {@code DONE} with the draw. Only on the server, and only on its thread. Without the saga, nothing.
 */
public final class ClavoBridge {
    /** The name of the mission and of its scene. */
    public static final String MISSION = "clavo";
    /** In {@code missions}: the round they have got to. */
    private static final String ROUND = "clavo_round";
    /** In {@code missions}: the guide ember has pointed at him. */
    private static final String POINTED = "clavo_ember";
    private static final String SPEAKER = "clavo";
    private static final String KEY = "saga.doomforge.1.clavo.";

    // Facts and signals of the scene.
    private static final String AGAIN = "again";
    private static final String NO_BRIDGE = "no_bridge";
    private static final String UNDER_DONE = "under_done";
    private static final String TIME_DONE = "time_done";
    private static final String DUCKED = "ducked";
    private static final String PAID = "paid";
    private static final String PAST_UNDER = "past_under";
    private static final String PAST_TIME = "past_time";
    private static final String READY = "ready";
    private static final String DUEL = "duel";
    private static final String BROKEN = "broken";
    private static final String SEATED = "seated";

    private static final SceneScript SCENE = SceneScript.of(1, MISSION).within(28).fight()
            .reach(MISSION, Mission.HEARD)
            .except(AGAIN, s -> s.say(SPEAKER, 1)
                    .except(NO_BRIDGE, t -> t.say(SPEAKER, 2))
                    .only(NO_BRIDGE, t -> t.say(SPEAKER, 3).say(SPEAKER, 4)))
            .only(AGAIN, s -> s.say(SPEAKER, 5))
            .cue(READY)
            .until(DUEL)
            .except(PAST_UNDER, s -> s.say(SPEAKER, 6).until(UNDER_DONE)
                    .only(DUCKED, t -> t.say(SPEAKER, 7)).except(DUCKED, t -> t.say(SPEAKER, 8)))
            .except(PAST_TIME, s -> s.say(SPEAKER, 9).until(TIME_DONE)
                    .only(PAID, t -> t.say(SPEAKER, 10)).except(PAID, t -> t.say(SPEAKER, 11)))
            .say(SPEAKER, 12)
            .until(BROKEN, SEATED)
            .only(BROKEN, s -> s.say(SPEAKER, 13))
            .until(SEATED)
            .say(SPEAKER, 14)
            .say(SPEAKER, 15)
            .say(SPEAKER, 16);
    private static final int MISSED_UNDER = 20;
    private static final int SPARED = 23;
    private static final int FROM_AFAR = 24;
    private static final int RUNS_AWAY = 25;
    /** What he says to whoever clicks on him once he is on the ground. */
    private static final int[] RESTING = {30, 31, 32};

    /** Blocks at which he has a body, and at which he loses it. */
    private static final double APPEARS = 48;
    private static final double GONE = 56;
    private static final double SHOUTS = 16;
    /** Blocks at which somebody is in the duel although another fights it (saga design, world, 8). */
    private static final double TOGETHER = 48;
    /** As beside a lit forge. */
    private static final double QUIET = 24;
    /** It does not come out of nothing in front of anybody. */
    private static final double UNSEEN = 32;
    /** Nor beside where somebody lives: so far from any bed, as the camps, and from any lit forge. */
    private static final int FROM_BEDS = 48;
    private static final int FROM_FORGES = 60;
    private static final int LOOK_EVERY = 10;
    private static final int BACK_AFTER = 100;
    private static final int PLACES_A_TICK = 60;
    /** Ticks until it looks again at land that was not there. */
    private static final int AGAIN_AFTER = 200;
    /** Times that it looks for a bridge before being content with the lanterns. */
    private static final int LOOKS = 3;
    private static final int ASIDE_WAITS = 60;
    private static final int AFAR_EVERY = 200;
    private static final Set<MobSpawnType> BY_THEMSELVES = EnumSet.of(MobSpawnType.NATURAL, MobSpawnType.PATROL,
            MobSpawnType.REINFORCEMENT, MobSpawnType.JOCKEY);

    /** What the map of each player was told last. */
    private static final Map<ServerPlayer, Optional<RivalRecord.Spot>> MARKED = new WeakHashMap<>();

    @Nullable
    private static Clavo body;
    private static int lostUntil;
    @Nullable
    private static BridgeSite.Search search;
    private static int looks;
    private static int searchAt;
    @Nullable
    private static Line aside;
    private static int asideUntil;
    private static int afarAt;
    private static int resting;

    private ClavoBridge() {
    }

    // ---- What the rest of the mod calls

    /**
     * From now on there is a bridge between 60 and 240 blocks from this forge, or there will be as soon as it fits: it is looked for
     * in the land that is loaded, tick by tick. Asked again it changes nothing, for there is only one in a world.
     *
     * @return whether there is or will be one: not without the saga and its story, nor with {@code foes.clavo.enabled} off
     */
    public static boolean offer(ServerLevel level, BlockPos forge) {
        if (!ClavoConfig.enabled()) {
            return false;
        }
        MinecraftServer server = level.getServer();
        if (BridgeWorld.forge(server).isEmpty()) {
            BridgeWorld.ask(server, new Spot(level.dimension().location().toString(), forge.getX(), forge.getY(), forge.getZ()));
        }
        return true;
    }

    /** The middle of it, where he stands. Nothing until it is there. */
    public static Optional<GlobalPos> site(MinecraftServer server) {
        return bridge(server).map(site -> GlobalPos.of(BridgeWorld.dimension(BridgeWorld.forge(server).orElseThrow()),
                new BlockPos(site.x(), site.floor(), site.z())));
    }

    /** How it lies; {@code whole} is false where only its lanterns fitted. */
    public static Optional<BridgeSite> bridge(MinecraftServer server) {
        return BridgeWorld.forge(server).isEmpty() ? Optional.empty() : BridgeWorld.bridge(server);
    }

    /** They have not had their duel. Always so before there is a bridge. */
    public static boolean owes(ServerPlayer player) {
        return ClavoConfig.enabled() && roundOf(player) != ClavoRound.SEATED;
    }

    public static ClavoRound roundOf(ServerPlayer player) {
        return ClavoRound.of(SagaRecord.of(player).story().mission(ROUND));
    }

    /** His body, while he has one. */
    public static Optional<Clavo> body() {
        return Optional.ofNullable(body).filter(b -> !b.isRemoved());
    }

    /** Where he waits for this player, for their map. */
    static Optional<RivalRecord.Spot> waitsFor(ServerPlayer player) {
        return owes(player) ? site(player.server).map(at -> new RivalRecord.Spot(at.dimension(), Vec3.atBottomCenterOf(at.pos()))) : Optional.empty();
    }

    /** Where the guide ember has to point instead of along its road: once, to whoever he waits for and has not heard him yet. */
    public static Optional<GlobalPos> pointsAt(ServerPlayer player) {
        if (!owes(player) || SagaRecord.of(player).story().mission(POINTED) > 0 || Missions.of(player, MISSION).isPresent()) {
            return Optional.empty();
        }
        Optional<GlobalPos> at = site(player.server).filter(s -> s.dimension() == player.level().dimension());
        at.ifPresent(s -> SagaRecord.change(player, saga -> saga.story(story -> story.mission(POINTED, 1))));
        return at;
    }

    // ---- What he tells of the duel

    private static void signal(String signal) {
        StoryRunner.playing(MISSION).ifPresent(scene -> scene.signal(signal));
    }

    /** Somebody has stepped on it. */
    static void met(Clavo clavo) {
        if (clavo == body) {
            signal(DUEL);
        }
    }

    static void began(Clavo clavo) {
        if (clavo == body) {
            signal(DUEL); // Whoever comes back soon is not looked at first.
            together(clavo).forEach(player -> Missions.reach(player, MISSION, Mission.ACCEPTED));
        }
    }

    /** Everybody who is there has got this far, whoever did it. */
    static void passed(Clavo clavo, ClavoRound round, boolean earned) {
        for (ServerPlayer player : together(clavo)) {
            if (owes(player) && roundOf(player).ordinal() < round.ordinal()) {
                SagaRecord.change(player, saga -> saga.story(story -> story.mission(ROUND, round.ordinal())));
                if (round == ClavoRound.SEATED) {
                    Missions.reach(player, MISSION, Mission.DONE);
                }
            }
        }
        if (clavo != body) {
            return;
        }
        if (round == ClavoRound.ON_TIME) {
            if (earned) {
                signal(DUCKED);
            }
            signal(UNDER_DONE);
        } else if (round == ClavoRound.FINISH) {
            if (earned) {
                signal(PAID);
            }
            signal(TIME_DONE);
        }
        if (round == ClavoRound.SEATED) {
            WorldSaves.soon(clavo.level().getServer());
        }
    }

    static void missed(Clavo clavo, ClavoRound round, int failures) {
        if (failures < ClavoMind.TRIES) {
            say(clavo, MISSED_UNDER + round.ordinal());
        }
    }

    static void broken(Clavo clavo) {
        if (clavo == body) {
            signal(BROKEN);
        }
    }

    static void seated(Clavo clavo) {
        if (clavo == body) {
            signal(SEATED);
        }
    }

    static void spared(Clavo clavo) {
        say(clavo, SPARED);
    }

    static void left(Clavo clavo) {
        say(clavo, RUNS_AWAY);
    }

    static void struckFromAfar(Clavo clavo, ServerPlayer by) {
        int now = by.server.getTickCount();
        if (now >= afarAt && owes(by)) {
            afarAt = now + AFAR_EVERY;
            say(clavo, FROM_AFAR);
        }
    }

    /** In the middle of the duel, as soon as he is not saying something else. */
    private static void say(Clavo clavo, int line) {
        boolean spares = aside != null && aside.key().equals(KEY + SPARED); // Nothing is worth more than that one.
        if (clavo == body && !spares) {
            aside = new Line(SPEAKER, KEY + line);
            asideUntil = clavo.level().getServer().getTickCount() + ASIDE_WAITS;
        }
    }

    private static List<ServerPlayer> together(Clavo clavo) {
        return ((ServerLevel) clavo.level()).players().stream()
                .filter(p -> p.isAlive() && !p.isSpectator() && p.closerThan(clavo, TOGETHER)).toList();
    }

    // ---- The scene

    static SceneSpot spot() {
        return new SceneSpot(SCENE, ClavoBridge::site, SHOUTS, player -> owes(player) && body().isPresent(), Duel::new);
    }

    /** Every line there is, for whoever checks them. */
    static SceneScript scene() {
        return SCENE;
    }

    private static final class Duel implements Stage {
        private final Set<String> facts = new HashSet<>();

        private Duel(ServerPlayer first) {
            ClavoRound round = roundOf(first);
            if (Missions.reached(first, MISSION, Mission.ACCEPTED)) {
                facts.add(AGAIN);
            }
            if (round.ordinal() >= ClavoRound.ON_TIME.ordinal()) {
                facts.add(PAST_UNDER);
            }
            if (round.ordinal() >= ClavoRound.FINISH.ordinal()) {
                facts.add(PAST_TIME);
            }
            if (!bridge(first.server).map(BridgeSite::whole).orElse(true)) {
                facts.add(NO_BRIDGE);
            }
        }

        @Nullable
        @Override
        public Entity who(String speaker) {
            return speaker.equals(SPEAKER) ? body : null;
        }

        @Override
        public Set<String> facts() {
            return facts;
        }

        @Override
        public void cue(String cue, StoryScene scene) {
            body().ifPresent(clavo -> clavo.ready(true));
        }

        @Override
        public void over(StoryScene scene, List<ServerPlayer> fresh) {
            left(scene);
        }

        @Override
        public void left(StoryScene scene) {
            body().ifPresent(clavo -> clavo.ready(false));
        }
    }

    // ---- The game bus

    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        boolean looks = now % LOOK_EVERY == 0;
        if (looks) {
            mark(server);
        }
        if (!ClavoConfig.enabled()) {
            forget();
            return;
        }
        if (aside != null) {
            Line line = aside;
            if (now > asideUntil || StoryRunner.playing(MISSION).filter(scene -> scene.aside(line)).isPresent()) {
                aside = null;
            }
        }
        Spot forge = BridgeWorld.forge(server).orElse(null);
        if (forge == null) {
            return;
        }
        ServerLevel level = server.getLevel(BridgeWorld.dimension(forge));
        if (level == null) {
            return;
        }
        BridgeSite site = BridgeWorld.bridge(server).orElse(null);
        if (site == null) {
            look(level, forge, now);
        } else if (looks) {
            attend(level, site, now);
            keepOthersOut();
        }
    }

    /** A little further each tick. */
    private static void look(ServerLevel level, Spot forge, int now) {
        if (level.players().isEmpty() || now < searchAt) {
            return;
        }
        if (search == null) {
            search = looks < LOOKS ? BridgeSite.Search.bridge(forge.x(), forge.z()) : BridgeSite.Search.lanterns(forge.x(), forge.z());
        }
        BridgeBuilder builder = new BridgeBuilder(level);
        Optional<BridgeSite> found = search.look(builder, PLACES_A_TICK, site -> isFree(level, site));
        if (found.isPresent() && builder.build(found.get())) {
            search = null;
            looks = 0;
            BridgeSite site = found.get();
            BridgeWorld.built(level.getServer(), site);
            SagaWorld.place(level.getServer(), Site.BRIDGE, GlobalPos.of(level.dimension(), new BlockPos(site.x(), site.floor(), site.z())));
            return;
        }
        if (search.over()) {
            boolean lanterns = looks >= LOOKS;
            // What it has seen whole will not change by looking again.
            looks = lanterns ? 0 : search.blind() ? looks + 1 : LOOKS;
            searchAt = looks == LOOKS ? now : now + AGAIN_AFTER;
            search = null;
        }
    }

    /** Nobody sees it come up, nobody lives there, no fog that hurts is on it, and no creature is where it goes. */
    private static boolean isFree(ServerLevel level, BridgeSite site) {
        Vec3 middle = new Vec3(site.x() + 0.5, site.floor(), site.z() + 0.5);
        double x = site.alongX() ? 11 : 3;
        double z = site.alongX() ? 3 : 11;
        BlockPos at = BlockPos.containing(middle);
        for (int along = -11; along <= 11; along += 11) {
            if (Murk.at(level, middle.x + (site.alongX() ? along : 0), middle.y + 1, middle.z + (site.alongX() ? 0 : along)) > 0) {
                return false;
            }
        }
        return level.players().stream().noneMatch(p -> p.position().closerThan(middle, UNSEEN)) && !Forges.burnsNear(level, at, FROM_FORGES)
                && level.getPoiManager().getInRange(type -> type.is(PoiTypes.HOME), at, FROM_BEDS, PoiManager.Occupancy.ANY).findAny().isEmpty()
                && level.getEntitiesOfClass(Entity.class, new AABB(middle.x - x, middle.y - 6, middle.z - z, middle.x + x, middle.y + 6, middle.z + z),
                        e -> e instanceof LivingEntity || e.isPickable()).isEmpty();
    }

    /** Gives him a body or takes it away, whatever should be. */
    private static void attend(ServerLevel level, BridgeSite site, int now) {
        if (body != null && body.isRemoved()) {
            body = null;
            lostUntil = now + BACK_AFTER;
        }
        Vec3 middle = new Vec3(site.x() + 0.5, site.floor(), site.z() + 0.5);
        if (body != null) {
            boolean stays = StoryRunner.playing(MISSION).isPresent() || body.getTarget() != null || isNear(level, middle, GONE, true);
            if (!isNear(level, body.position(), GONE, false) || !stays && !Folk.isWatched(body)) {
                dismiss();
            }
            return;
        }
        if (now < lostUntil || !isNear(level, middle, APPEARS, true) || !level.isPositionEntityTicking(BlockPos.containing(middle))) {
            return;
        }
        Clavo born = RivalEntities.CLAVO.get().create(level);
        for (int down = -1; born != null && down < 6; down++) {
            AABB room = born.getType().getSpawnAABB(middle.x, middle.y - down, middle.z);
            if (level.noCollision(room) && !level.noCollision(room.move(0, -0.2, 0))) {
                born.moveTo(middle.x, middle.y - down, middle.z, 0, 0);
                born.guards(site);
                level.players().stream().min((a, b) -> Double.compare(a.distanceToSqr(middle), b.distanceToSqr(middle)))
                        .ifPresent(player -> born.faces(player.position()));
                if (level.addFreshEntity(born)) {
                    body = born;
                    born.ready(StoryRunner.playing(MISSION).isPresent()); // A command killed him in the middle of it.
                }
                return;
            }
        }
    }

    /** @param owing only those who have not had their duel */
    private static boolean isNear(ServerLevel level, Vec3 at, double blocks, boolean owing) {
        return level.players().stream().anyMatch(p -> !p.isSpectator() && p.position().closerThan(at, blocks) && (!owing || owes(p)));
    }

    private static void dismiss() {
        if (body != null) {
            body.discard();
            body = null;
        }
    }

    /** Whoever fights him has enough with him: those who were after them already let them be. */
    private static void keepOthersOut() {
        if (body == null || !(body.getTarget() instanceof ServerPlayer player)) {
            return;
        }
        for (Mob mob : body.level().getEntitiesOfClass(Mob.class, body.getBoundingBox().inflate(TOGETHER), m -> m != body && m.getTarget() == player)) {
            mob.setTarget(null);
        }
    }

    static void onChangeTarget(LivingChangeTargetEvent event) {
        if (body != null && event.getEntity() != body && event.getNewAboutToBeSetTarget() instanceof ServerPlayer player
                && body.getTarget() == player && event.getEntity().closerThan(body, TOGETHER)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!BY_THEMSELVES.contains(event.getSpawnType()) || !(event.getEntity() instanceof Enemy) || !ClavoConfig.enabled()) {
            return;
        }
        ServerLevel level = event.getLevel().getLevel();
        if (site(level.getServer()).filter(at -> at.dimension() == level.dimension()
                && at.pos().closerToCenterThan(new Vec3(event.getX(), event.getY(), event.getZ()), QUIET)).isPresent()) {
            event.setSpawnCancelled(true);
        }
    }

    /** After the scenes: a click passes a line before it asks for another. */
    static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Clavo clavo) || clavo != body || clavo.round() != ClavoRound.SEATED
                || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        Line line = new Line(SPEAKER, KEY + RESTING[resting]);
        if (StoryRunner.remark((ServerLevel) clavo.level(), clavo.position(), line, new Stage() {
            @Override
            public Entity who(String speaker) {
                return clavo;
            }
        })) {
            resting = (resting + 1) % RESTING.length;
        }
    }

    /** On the maps of those for whom he waits, and of nobody else. */
    private static void mark(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Optional<RivalRecord.Spot> spot = waitsFor(player);
            if (!spot.equals(MARKED.getOrDefault(player, Optional.empty()))) {
                MARKED.put(player, spot);
                WaitingRivals.of(server).tell(player);
            }
        }
    }

    /** Before the world is saved. */
    static void onServerStopping(ServerStoppingEvent event) {
        forget();
        MARKED.clear();
        afarAt = 0;
    }

    private static void forget() {
        dismiss();
        lostUntil = 0;
        search = null;
        looks = 0;
        searchAt = 0;
        aside = null;
        resting = 0;
    }

    /** As if there had never been a bridge; its blocks stay. Nothing in the game does. */
    public static void reset(MinecraftServer server) {
        forget();
        BridgeWorld.reset(server);
    }
}
