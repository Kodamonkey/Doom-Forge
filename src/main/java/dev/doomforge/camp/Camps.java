package dev.doomforge.camp;

import dev.doomforge.camp.core.CampLog;
import dev.doomforge.camp.core.CampPlan;
import dev.doomforge.camp.core.Held;
import dev.doomforge.camp.core.Outcome;
import dev.doomforge.camp.core.Post;
import dev.doomforge.camp.core.Round;
import dev.doomforge.camp.core.Sites;
import dev.doomforge.camp.core.Way;
import dev.doomforge.candle.BellAnswer;
import dev.doomforge.candle.CandleEntities;
import dev.doomforge.candle.CandleSergeant;
import dev.doomforge.candle.CandleSoldier;
import dev.doomforge.config.CandleConfig;
import dev.doomforge.config.SagaConfig;
import dev.doomforge.foe.Alertness;
import dev.doomforge.path.ClearedPlaces;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.WorldSaves;
import dev.doomforge.ruin.EmberTraps;
import dev.doomforge.ruin.RuinPiece;
import dev.doomforge.ruin.core.Mark;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.RuinPlan;
import dev.doomforge.ruin.core.Spot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The bastions that the soldiers of the candle move into once their guardian has fallen, one at a time. The world remembers
 * which one it is and who still stands there; their bodies appear when somebody comes near and go when nobody is, so that a
 * part of the land that is unloaded neither loses anybody nor has them twice. Only on the server, and only on its thread.
 */
public final class Camps {
    private static final int LOOK_EVERY = 10;
    private static final int CHOOSE_EVERY = 200;
    /** After looking at all of them and finding somebody living in each. */
    private static final int CHOOSE_AGAIN = 6000;
    private static final int TAKE_EVERY = 100;
    /** Blocks from a player at which they have bodies, and from which they lose them again. */
    private static final double APPEARS = 80;
    private static final double GOES = 96;
    /** Nobody sees them move in or carry their things away. */
    private static final double ALONE = 48;
    private static final double SMOKE_SEEN = 256;
    /** How far from its post one of them may stand, if somebody has built there. */
    private static final int ROOM = 6;
    private static final int ROOM_UP = 3;
    /** Whoever comes to the bell does not come out from behind somebody. */
    private static final double AT_THE_GATE = 8;
    private static final Spot GATE = new Spot(0, 0, 22);
    private static final int REACH = RuinKind.FALLEN_BASTION.reach();

    /** Every cell in which one could stand instead, the nearest first. */
    private static final List<BlockPos> AROUND = Stream.iterate(-ROOM, i -> i <= ROOM, i -> i + 1)
            .flatMap(x -> Stream.iterate(-ROOM, i -> i <= ROOM, i -> i + 1)
                    .flatMap(z -> Stream.iterate(-ROOM_UP, i -> i <= ROOM_UP, i -> i + 1).map(y -> new BlockPos(x, y, z))))
            .filter(at -> at.distSqr(BlockPos.ZERO) <= ROOM * ROOM).sorted(Comparator.comparingDouble(at -> at.distSqr(BlockPos.ZERO))).toList();

    /** One for each of those who hold it, in the same order; null for whoever has no body now. */
    private static final List<CandleSoldier> BODIES = new ArrayList<>();
    @Nullable
    private static CompletableFuture<CampPlan> plan;
    private static long planned;
    private static int chooseAt;

    private Camps() {
    }

    // ---- What the rest of the mod asks

    /** How this bastion was beaten, whoever did it. Empty if nobody has, or if nobody ever held it. By the block in its middle. */
    public static Optional<Outcome> outcome(MinecraftServer server, BlockPos bastion) {
        return CampWorld.of(server).outcome(bastion.asLong());
    }

    /** How each one that has been beaten was, in no order. */
    public static List<Outcome> outcomes(MinecraftServer server) {
        CampLog log = CampWorld.of(server);
        return log.over().keySet().stream().flatMap(at -> log.outcome(at).stream()).toList();
    }

    /** The middle of the bastion that they hold now. */
    public static Optional<BlockPos> held(MinecraftServer server) {
        return !SagaConfig.camps() ? Optional.empty() : CampWorld.of(server).held().map(held -> BlockPos.of(held.at()));
    }

    /** They hold this one from now on, wherever it is, if they hold no other: for whoever builds one of their own. */
    public static boolean hold(ServerLevel level, RuinPiece bastion) {
        CampLog log = CampWorld.of(level.getServer());
        if (!SagaConfig.camps() || level != level.getServer().overworld() || log.held().isPresent() || bastion.kind() != RuinKind.FALLEN_BASTION) {
            return false;
        }
        CampLog now = log.holds(bastion.middle().asLong());
        CampWorld.set(level.getServer(), now);
        settle(level, now, bastion.seed(), bastion.quarters(), CampPlan.of(bastion.seed(), bastion.quarters()));
        return true;
    }

    /** The bodies of those who hold it, while somebody is near. */
    public static List<CandleSoldier> bodies() {
        return BODIES.stream().filter(body -> body != null && !body.isRemoved()).toList();
    }

    /** As if they had never come. Nothing in the game does. */
    public static void reset(MinecraftServer server) {
        dismiss();
        plan = null;
        chooseAt = 0;
        CampLog log = CampWorld.of(server);
        List<Held.Put> own = new ArrayList<>(log.leaves());
        log.held().ifPresent(held -> own.addAll(held.own()));
        CampBlocks.take(server.overworld(), own, 0);
        CampWorld.reset(server);
    }

    // ---- The game bus

    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        if (now % LOOK_EVERY != 0) {
            return;
        }
        if (!SagaConfig.camps()) {
            dismiss();
            return;
        }
        ServerLevel level = server.overworld();
        CampLog log = CampWorld.of(server);
        if (now % TAKE_EVERY == 0 && !log.leaves().isEmpty()) {
            CampWorld.set(server, log.leaving(CampBlocks.take(level, log.leaves(), ALONE)));
            log = CampWorld.of(server);
        }
        Held held = log.held().orElse(null);
        if (held == null) {
            if (now % CHOOSE_EVERY == 0) {
                choose(level);
            }
        } else if (!held.settled()) {
            moveIn(level, log, held);
        } else {
            attend(level, held);
        }
    }

    /** Before the world is saved. */
    static void onServerStopping(ServerStoppingEvent event) {
        dismiss();
        plan = null;
        chooseAt = 0;
    }

    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof CandleSoldier soldier) || !soldier.inCamp() || !(soldier.level() instanceof ServerLevel level)) {
            return;
        }
        int which = BODIES.indexOf(soldier);
        CampLog log = CampWorld.of(level.getServer());
        if (which < 0 || log.held().isEmpty()) {
            return;
        }
        // The blow that kills reveals nobody: whoever fell fighting had found somebody out before it.
        boolean unseen = level.players().stream().noneMatch(player -> Alertness.fights(soldier, player));
        BODIES.set(which, null);
        Held now = log.held().get().fell(which, unseen);
        CampWorld.set(level.getServer(), log.with(now));
        if (now.finished()) {
            over(level, CampWorld.of(level.getServer()));
        }
    }

    /** Nobody else moves in while they are there: it is their eyes that one has to hide from. */
    static void onNaturalSpawn(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() == MobSpawnType.NATURAL && event.getEntity() instanceof Enemy && event.getLevel() instanceof ServerLevel level
                && level == level.getServer().overworld() && SagaConfig.camps()) {
            Held held = CampWorld.of(level.getServer()).held().orElse(null);
            if (held != null && held.settled() && Math.abs(event.getX() - BlockPos.getX(held.at())) <= REACH
                    && Math.abs(event.getZ() - BlockPos.getZ(held.at())) <= REACH) {
                event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            }
        }
    }

    /** A box that somebody puts where one of theirs was is no longer theirs to carry away. */
    static void onPlaced(BlockEvent.EntityPlaceEvent event) {
        if (SagaConfig.camps() && event.getLevel() instanceof ServerLevel level && level == level.getServer().overworld()) {
            CampWorld.set(level.getServer(), CampWorld.of(level.getServer()).claimed(event.getPos().asLong()));
        }
    }

    /** Three more come through the gate, or by the wall if that is where the fight is. Outside of a camp, out of the dark. */
    static void onBell(CandleSergeant by, ServerPlayer against, int many) {
        if (!by.inCamp() || !(by.level() instanceof ServerLevel level) || !BODIES.contains(by)) {
            BellAnswer.OUT_OF_THE_DARK.rung(by, against, many);
            return;
        }
        CampLog log = CampWorld.of(level.getServer());
        Held held = log.held().orElseThrow();
        int first = held.holders().size();
        held = held.rang(many);
        for (int i = first; i < held.holders().size(); i++) {
            BODIES.add(null);
            BlockPos gate = gate(level, held, i);
            if (!ticks(level, gate)) { // They come as soon as somebody is near enough to it.
                continue;
            }
            CandleSoldier one = appear(level, held, i, null, gate);
            if (one == null) {
                held = held.emptied(i);
                continue;
            }
            one.setTarget(against);
            Alertness.reveal(one, against);
            level.sendParticles(ParticleTypes.SMALL_FLAME, one.getX(), one.getY(1.1), one.getZ(), 12, 0.2, 0.3, 0.2, 0.02);
            level.playSound(null, one, SoundEvents.FLINTANDSTEEL_USE, one.getSoundSource(), 1, 0.8f);
        }
        CampWorld.set(level.getServer(), log.with(held));
    }

    // ---- Which one, and when

    private static void choose(ServerLevel level) {
        MinecraftServer server = level.getServer();
        Set<Long> beaten = ClearedPlaces.fallen(level, PlaceKind.BASTION);
        long sun = level.getDayTime();
        long game = level.getGameTime();
        CampLog log = CampWorld.of(server).looks(beaten, sun, game);
        CampWorld.set(server, log);
        if (server.getTickCount() < chooseAt || server.getPlayerList().getPlayers().isEmpty() || !log.due(beaten, sun, game)) {
            return;
        }
        List<Sites.Site> sites = log.free(beaten).stream().map(at -> site(level, BlockPos.of(at))).toList();
        OptionalLong next = Sites.choose(sites);
        if (next.isPresent()) {
            CampWorld.set(server, log.holds(next.getAsLong()));
        } else {
            chooseAt = server.getTickCount() + CHOOSE_AGAIN;
        }
    }

    private static Sites.Site site(ServerLevel level, BlockPos middle) {
        double away = level.getServer().getPlayerList().getPlayers().stream().mapToDouble(player -> {
            BlockPos home = ProgressAttachments.of(player).lastForge().filter(forge -> forge.dimension() == level.dimension()).map(GlobalPos::pos)
                    .orElseGet(player::blockPosition);
            return Math.sqrt(home.distSqr(middle));
        }).min().orElse(0);
        boolean inside = lives(level, middle);
        return new Sites.Site(middle.asLong(), away, inside || Forges.burnsNear(level, middle, Sites.FORGE) || sleeps(level, middle, Sites.BED)
                || level.getPoiManager().getInRange(type -> type.is(PoiTypes.MEETING), middle, Sites.VILLAGE, PoiManager.Occupancy.ANY).findAny().isPresent(),
                inside);
    }

    /** Within its walls. */
    private static boolean lives(ServerLevel level, BlockPos middle) {
        return Forges.burnsNear(level, middle, REACH) || sleeps(level, middle, REACH);
    }

    private static boolean sleeps(ServerLevel level, BlockPos middle, int blocks) {
        return level.getPoiManager().getInRange(type -> type.is(PoiTypes.HOME), middle, blocks, PoiManager.Occupancy.ANY).findAny().isPresent();
    }

    // ---- Moving in and out

    /** Once that land is there and nobody is on it. */
    private static void moveIn(ServerLevel level, CampLog log, Held held) {
        BlockPos middle = BlockPos.of(held.at());
        if (!level.isLoaded(middle) || !level.hasChunksAt(middle.getX() - REACH, middle.getZ() - REACH, middle.getX() + REACH, middle.getZ() + REACH)
                || near(level, middle, ALONE)) {
            return;
        }
        if (lives(level, middle)) { // Since they chose it. They look for another.
            CampWorld.set(level.getServer(), log.spares());
            return;
        }
        RuinPiece bastion = find(level, middle);
        if (bastion == null) { // The land has changed since: there is nothing there to hold.
            CampWorld.set(level.getServer(), log.over(level.getDayTime(), level.getGameTime()));
            return;
        }
        CampPlan ready = plan(held.at(), bastion.seed(), bastion.quarters());
        if (ready != null) {
            settle(level, log, bastion.seed(), bastion.quarters(), ready);
        }
    }

    @Nullable
    private static RuinPiece find(ServerLevel level, BlockPos middle) {
        for (StructureStart start : level.structureManager().startsForStructure(new ChunkPos(middle), any -> true)) {
            for (var piece : start.getPieces()) {
                if (piece instanceof RuinPiece ruin && ruin.kind() == RuinKind.FALLEN_BASTION && ruin.middle().equals(middle)) {
                    return ruin;
                }
            }
        }
        return null;
    }

    /** Null while it is being worked out, which takes longer than a tick has. */
    @Nullable
    private static CampPlan plan(long at, long seed, int quarters) {
        if (plan == null || planned != at) {
            planned = at;
            plan = CompletableFuture.supplyAsync(() -> CampPlan.of(seed, quarters), Util.backgroundExecutor());
        }
        return plan.isDone() ? plan.join() : null;
    }

    private static void settle(ServerLevel level, CampLog log, long seed, int quarters, CampPlan with) {
        Held held = log.held().orElseThrow();
        BlockPos middle = BlockPos.of(held.at());
        planned = held.at();
        plan = CompletableFuture.completedFuture(with);
        for (Mark mark : RuinPlan.draw(RuinKind.FALLEN_BASTION, seed, quarters).marks(Mark.Kind.TRAP)) {
            if (!mark.boss()) { // Whatever still slept there, they have seen to it.
                EmberTraps.spend(level, middle.offset(mark.x(), mark.y(), mark.z()));
            }
        }
        List<Held.Holder> all = with.posts().stream().map(post -> Held.Holder.of(post.duty())).toList();
        CampWorld.set(level.getServer(), log.with(held.settled(seed, quarters, all, CampBlocks.put(level, middle, with.own()))));
        WorldSaves.soon(level.getServer()); // Or their blocks would stay there for ever.
    }

    private static void over(ServerLevel level, CampLog log) {
        dismiss();
        plan = null;
        CampWorld.set(level.getServer(), log.over(level.getDayTime(), level.getGameTime()));
        WorldSaves.soon(level.getServer());
    }

    // ---- While they hold it

    private static void attend(ServerLevel level, Held held) {
        BlockPos middle = BlockPos.of(held.at());
        CampPlan ready = near(level, middle, SMOKE_SEEN) ? plan(held.at(), held.seed(), held.quarters()) : null;
        if (ready != null) {
            smoke(level, middle, ready);
        }
        if (!near(level, middle, BODIES.isEmpty() ? APPEARS : GOES) || level.getDifficulty() == Difficulty.PEACEFUL) {
            remember(level, held);
            dismiss();
            return;
        }
        if (ready == null) {
            return;
        }
        held = remember(level, held);
        while (BODIES.size() < held.holders().size()) {
            BODIES.add(null);
        }
        for (int i = 0; i < held.holders().size(); i++) {
            if (!held.holders().get(i).stands() || BODIES.get(i) != null) {
                continue;
            }
            Post.Duty duty = held.holders().get(i).duty();
            Round round = duty == Post.Duty.RESERVE ? null : ready.posts().get(duty.ordinal()).round();
            BlockPos post = round == null ? gate(level, held, i) : post(middle, round.pose(level.getGameTime()));
            if (ticks(level, post) && appear(level, held, i, round, post) == null) {
                held = held.emptied(i);
            }
        }
        CampLog log = CampWorld.of(level.getServer());
        CampWorld.set(level.getServer(), log.with(held));
        if (held.finished()) {
            over(level, CampWorld.of(level.getServer()));
        }
    }

    /** How much of each of them is left, and whose body is gone with its piece of the land. */
    private static Held remember(ServerLevel level, Held held) {
        for (int i = 0; i < BODIES.size() && i < held.holders().size(); i++) {
            CandleSoldier body = BODIES.get(i);
            if (body == null) {
                continue;
            }
            if (body.isAlive()) {
                held = held.hurt(i, body.getHealth());
            }
            if (body.isRemoved()) {
                BODIES.set(i, null);
            }
        }
        CampLog log = CampWorld.of(level.getServer());
        CampWorld.set(level.getServer(), log.with(held));
        return held;
    }

    private static BlockPos post(BlockPos middle, Round.Pose at) {
        return middle.offset((int) Math.round(at.x()), (int) Math.round(at.y()), (int) Math.round(at.z()));
    }

    /** @param round what it does there; null for whoever came to the bell. @return null if there is no room for it */
    @Nullable
    private static CandleSoldier appear(ServerLevel level, Held held, int which, @Nullable Round round, BlockPos post) {
        Post.Duty duty = held.holders().get(which).duty();
        BlockPos middle = BlockPos.of(held.at());
        Round.Pose pose = round == null ? null : round.pose(level.getGameTime());
        EntityType<? extends CandleSoldier> type = switch (duty.soldier()) {
            case CANDLE -> CandleEntities.CANDLE.get();
            case ARCHER -> CandleEntities.ARCHER.get();
            case SERGEANT -> CandleEntities.SERGEANT.get();
        };
        BlockPos at = CandleConfig.enabled(duty.soldier()) ? room(level, post, type) : null;
        if (at == null || !(type.create(level) instanceof CandleSoldier body)) {
            return null;
        }
        Spot floor = duty == Post.Duty.TOWER && plan != null ? plan.join().tower() : null;
        if (round == null || at.distSqr(post) > 2) { // Its way is not the one that was drawn: it stands there and looks.
            floor = null;
            BlockPos off = at.subtract(middle);
            Spot here = new Spot(off.getX(), off.getY(), off.getZ());
            Spot looks = round == null ? new Spot(2 * here.x(), here.y(), 2 * here.z()) : round.bound(level.getGameTime()).looks();
            round = Round.standing(here, looks.x() == here.x() && looks.z() == here.z() ? new Spot(here.x(), here.y(), here.z() + 8) : looks);
            pose = round.pose(0);
        }
        float yaw = (float) Math.toDegrees(Math.atan2(pose.lookZ(), pose.lookX())) - 90;
        body.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
        body.setYHeadRot(yaw);
        body.setYBodyRot(yaw);
        EventHooks.finalizeMobSpawn(body, level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
        body.join(new RoundGoal(body, middle, round, floor));
        if (held.holders().get(which).health() > 0) {
            body.setHealth(held.holders().get(which).health());
        }
        if (held.rung() && body instanceof CandleSergeant sergeant) {
            sergeant.hasNoBell();
        }
        if (!level.addFreshEntity(body)) {
            return null;
        }
        BODIES.set(which, body);
        return body;
    }

    private static BlockPos gate(ServerLevel level, Held held, int which) {
        BlockPos middle = BlockPos.of(held.at());
        Spot gate = GATE.turned(held.quarters());
        if (level.hasNearbyAlivePlayer(middle.getX() + gate.x(), middle.getY(), middle.getZ() + gate.z(), AT_THE_GATE) && plan != null && plan.isDone()) {
            gate = plan.join().way(Way.WALL).from();
        }
        Spot aside = new Spot(which % 3 * 2 - 2, 0, 0).turned(held.quarters());
        return middle.offset(gate.x() + aside.x(), 0, gate.z() + aside.z());
    }

    /** The nearest place where it fits. Nothing is ever moved to make one. */
    @Nullable
    private static BlockPos room(ServerLevel level, BlockPos post, EntityType<?> type) {
        for (BlockPos off : AROUND) {
            BlockPos at = post.offset(off);
            if (level.isLoaded(at) && SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, at, type)
                    && level.noCollision(type.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))
                    && BODIES.stream().noneMatch(body -> body != null && body.blockPosition().equals(at))) {
                return at;
            }
        }
        return null;
    }

    /** All around it: where the land is not there yet, nobody can tell whether there is room. Whoever sees only a little of it finds them one by one. */
    private static boolean ticks(ServerLevel level, BlockPos post) {
        for (int corner = 0; corner < 4; corner++) {
            if (!level.isPositionEntityTicking(post.offset((corner & 1) == 0 ? ROOM : -ROOM, 0, (corner & 2) == 0 ? ROOM : -ROOM))) {
                return false;
            }
        }
        return true;
    }

    private static void smoke(ServerLevel level, BlockPos middle, CampPlan of) {
        Vec3 from = Vec3.atBottomCenterOf(middle.offset(of.tower().x(), of.tower().y() + 4, of.tower().z()));
        for (ServerPlayer player : level.players()) {
            if (player.position().closerThan(from, SMOKE_SEEN)) {
                level.sendParticles(player, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, from.x, from.y, from.z, 0, 0, 1, 0, 0.07);
            }
        }
    }

    /** Also whoever only looks on. */
    private static boolean near(ServerLevel level, BlockPos middle, double blocks) {
        for (ServerPlayer player : level.players()) {
            if (player.position().closerThan(Vec3.atCenterOf(middle), blocks)) {
                return true;
            }
        }
        return false;
    }

    private static void dismiss() {
        List<CandleSoldier> bodies = List.copyOf(bodies());
        BODIES.clear();
        bodies.forEach(CandleSoldier::discard);
    }
}
