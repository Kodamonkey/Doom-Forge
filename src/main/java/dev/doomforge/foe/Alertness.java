package dev.doomforge.foe;

import dev.doomforge.DoomForge;
import dev.doomforge.config.StealthConfig;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.core.Bulk;
import dev.doomforge.foe.core.FoeRank;
import dev.doomforge.foe.core.Looks;
import dev.doomforge.foe.core.Noise;
import dev.doomforge.foe.core.SenseKind;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.foe.net.SensePayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What an enemy knows of the players around it, and what the rest of the mod can ask of that or do to it. Server only.
 * With {@link Stealth#OFF}, and for whoever is not in the tag {@code senses_shadow}, everything is as in Minecraft: it
 * fights whoever is its target.
 */
public final class Alertness {
    /** {@code data/doomforge/tags/entity_type/senses_shadow.json}. */
    private static final TagKey<EntityType<?>> OBEY = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "senses_shadow"));
    /** From this close on, whoever fights a player has them in a fight. */
    private static final double FIGHT_AROUND = 24;
    private static final int ASKS_AGAIN = 5;
    private static final int LOOKS_EVERY = 4;
    /** Whoever fights has them in sight for five seconds after each look. */
    private static final int LOOKS_FIGHTING = 10;
    /** The same for those it fights and does not go for. */
    private static final int LOOKS_AT_OTHERS = 20;
    /** What it has not looked at for longer than this it has not seen. */
    private static final int LOOKS_BACK = 8;
    private static final int PLAYERS = 4;
    private static final double SEEN_FROM = Bulk.FARTHEST * Bulk.MOST;
    private static final double TOUCHES = 0.05;
    /** What Minecraft takes from whoever crouches, which is in the posture already. */
    private static final double DISCRETE = 0.8;

    /** Told to the player along with the step. */
    private static final int TOLD_SPENT = 8;
    private static final List<BiConsumer<Mob, ServerPlayer>> FINDERS = new CopyOnWriteArrayList<>();
    private static final Looks<Alertness> LOOKS = new Looks<>();

    /** Of one player. */
    static final class Memory {
        final ServerPlayer player;
        final Awareness knows;
        /** Where it last noticed them. */
        Vec3 place;
        private boolean touching;
        private long looked = Long.MIN_VALUE / 2;
        private int told;

        private Memory(ServerPlayer player, Awareness knows) {
            this.player = player;
            this.knows = knows;
            place = player.position();
        }
    }

    private final Mob mob;
    private final List<Memory> memories = new ArrayList<>();
    private long looked;
    private boolean asked;
    /** It has had its silent strike, until it is calm again. */
    private boolean spent;
    /** Whom it would go for in Minecraft. */
    private Predicate<LivingEntity> wants = who -> false;

    Alertness(Mob mob) {
        this.mob = mob;
        long now = mob.level().getGameTime();
        looked = now - Math.floorMod(now + mob.getId(), LOOKS_EVERY);
    }

    // For everybody.

    public static SenseKind kind(Mob mob) {
        return !mob.getType().is(OBEY) ? SenseKind.NONE : mob instanceof HasSenses own ? own.senses() : SenseKind.HUMAN;
    }

    /** Whether shadow and silence mean anything to it now. */
    public static boolean obeys(Mob mob) {
        return StealthConfig.world() == Stealth.ALL && kind(mob) != SenseKind.NONE
                && !(mob instanceof Raider raider && raider.hasActiveRaid());
    }

    /** For other parts of the mod, once, while it loads: who has just found out which player. */
    public static void onFound(BiConsumer<Mob, ServerPlayer> listener) {
        FINDERS.add(listener);
    }

    /**
     * Whether it obeys shadow and has not found this player out.
     *
     * @param forgiven {@link Awareness#hasSeen}
     */
    public static boolean unaware(Mob mob, ServerPlayer player, int forgiven) {
        if (!obeys(mob)) {
            return false;
        }
        Alertness own = existing(mob);
        Memory memory = own == null ? null : own.memory(player);
        if (memory == null || memory.knows.state() != Awareness.State.FIGHT) {
            return mob.getTarget() != player;
        }
        return !memory.knows.hasSeen(mob.level().getGameTime(), forgiven);
    }

    /** One of the hard ones that has had a silent strike since it was last calm. */
    public static boolean spent(Mob mob) {
        Alertness own = existing(mob);
        return own != null && own.spent;
    }

    /** It has it now. */
    public static void strikeQuietly(Mob mob) {
        of(mob).spent = true;
    }

    /** Whether somebody near fights this player, besides this one. */
    public static boolean othersFight(ServerPlayer player, Mob but) {
        return !fighters(player, but).isEmpty();
    }

    private static List<Mob> fighters(ServerPlayer player, @Nullable Mob but) {
        return player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FIGHT_AROUND),
                mob -> mob != but && mob.isAlive() && mob.distanceToSqr(player) <= FIGHT_AROUND * FIGHT_AROUND && fights(mob, player));
    }

    /** Whether some enemy nearby fights this player. */
    public static boolean inFight(ServerPlayer player) {
        Exposure exposure = Exposure.of(player);
        long now = player.level().getGameTime();
        if (now - exposure.foughtAt >= ASKS_AGAIN || now < exposure.foughtAt) {
            exposure.foughtAt = now;
            exposure.fought = !fighters(player, null).isEmpty();
        }
        return exposure.fought;
    }

    public static boolean fights(Mob mob, ServerPlayer player) {
        return obeys(mob) ? state(mob, player) == Awareness.State.FIGHT || mob.getTarget() == player : mob.getTarget() == player;
    }

    public static Awareness.State state(Mob mob, ServerPlayer player) {
        Alertness own = existing(mob);
        Memory memory = own == null ? null : own.memory(player);
        return memory == null ? Awareness.State.CALM : memory.knows.state();
    }

    /** From 0 to 100. */
    public static double suspicion(Mob mob, ServerPlayer player) {
        Alertness own = existing(mob);
        Memory memory = own == null ? null : own.memory(player);
        return memory == null ? 0 : memory.knows.value();
    }

    /** It finds them out at once: it fights them, and shouts to nobody. */
    public static void reveal(Mob mob, ServerPlayer player) {
        if (obeys(mob)) {
            Alertness own = of(mob);
            Memory memory = own.remember(player);
            memory.place = player.position();
            boolean finds = memory.knows.state() != Awareness.State.FIGHT;
            memory.knows.reveal(own.now());
            own.goFor(player);
            if (finds) {
                own.found(player);
            }
        }
    }

    /** At least this sure, from 0 to 100, that there is somebody where this player is. */
    public static void suspect(Mob mob, ServerPlayer player, double atLeast) {
        suspect(mob, player, atLeast, player.position());
    }

    /** @param place where it will go to look */
    public static void suspect(Mob mob, ServerPlayer player, double atLeast, Vec3 place) {
        if (obeys(mob) && !mob.isNoAi() && of(mob).notices(player)) {
            Memory memory = of(mob).remember(player);
            memory.place = place;
            memory.knows.suspect(atLeast, mob.level().getGameTime());
        }
    }

    /** This player has made a noise there. */
    public static void heard(ServerPlayer player, Vec3 at, Noise noise) {
        if (StealthConfig.world() != Stealth.ALL) {
            return;
        }
        for (Mob mob : listeners(player.level(), at, noise)) {
            Alertness own = of(mob);
            double adds = noise.adds(mob.getEyePosition().distanceTo(at), own.walled(at, noise));
            if (adds > 0 && own.notices(player)) {
                Memory memory = own.remember(player);
                memory.place = at;
                memory.knows.hears(adds, own.now());
            }
        }
    }

    /** One of those that shadow and silence are for, and not one of the hard ones among them. */
    static boolean common(Mob mob) {
        return kind(mob) != SenseKind.NONE && Opponents.rank(mob) == FoeRank.COMMON;
    }

    /** This player has blown ash into its eyes: it has forgotten what it saw, and knows where that came from. */
    static void blinded(Mob mob, ServerPlayer by) {
        if (!obeys(mob)) {
            return;
        }
        Alertness own = of(mob);
        if (own.notices(by)) {
            own.remember(by).place = by.position();
        }
        for (Memory memory : own.memories) {
            if (memory.player == by) {
                memory.knows.blinded(own.now());
            } else {
                memory.knows.forgets(own.now());
            }
        }
    }

    /** Whoever it fights has to be before its eyes, or it has lost them. */
    static void seesAgain(Mob mob) {
        Alertness own = existing(mob);
        if (own == null || !obeys(mob)) {
            return;
        }
        own.looked = own.now();
        for (Memory memory : own.memories) {
            if (memory.knows.state() == Awareness.State.FIGHT
                    && !(own.apparent(memory.player) <= Bulk.FARTHEST && own.free(Exposure.of(memory.player).chest()))) {
                memory.knows.loses(own.now());
                own.stopGoingFor(memory.player);
            }
        }
    }

    /** Whether it has noticed nobody. */
    public static boolean calm(Mob mob) {
        Alertness own = existing(mob);
        return own == null || own.foremost() == null;
    }

    // For the package.

    /** Its goals ask it from now on. */
    static Alertness of(Mob mob) {
        Alertness own = mob.getData(FoeAttachments.ALERTNESS);
        if (!own.asked) {
            own.asked = true;
            SenseHooks.open(mob, own);
        }
        return own;
    }

    @Nullable
    static Alertness existing(Mob mob) {
        return mob.getExistingDataOrNull(FoeAttachments.ALERTNESS);
    }

    /** One more reason for which it goes for a player in Minecraft. */
    void wants(Predicate<LivingEntity> reason) {
        wants = wants.or(reason);
    }

    /** What it thinks of most: whoever startles it, whoever it fights, whoever it looks for. */
    @Nullable
    Memory foremost() {
        Memory best = null;
        for (Memory memory : memories) {
            if (memory.knows.state() != Awareness.State.CALM && (best == null || weight(memory) > weight(best))) {
                best = memory;
            }
        }
        return best;
    }

    private static double weight(Memory memory) {
        return switch (memory.knows.state()) {
            case CALM -> 0;
            case DOUBT -> memory.knows.value();
            case SEARCH -> 200 + memory.knows.value();
            case FIGHT -> 400;
            case STARTLED -> 500;
        };
    }

    /** They see it from now on, and know nothing of it. */
    void untold(ServerPlayer player) {
        Memory memory = memory(player);
        if (memory != null) {
            memory.told = 0;
        }
    }

    /** It knows nothing of anybody: it is as in Minecraft again, or dead. */
    void clear() {
        for (int i = memories.size() - 1; i >= 0; i--) {
            forget(i);
        }
    }

    /** At the beginning of each tick of the server: whoever was left without a look in the last one. */
    static void lookInTurn() {
        LOOKS.begin();
        for (Alertness next = LOOKS.next(); next != null; next = LOOKS.next()) {
            if (next.mob.isAlive() && !next.mob.isNoAi() && obeys(next.mob)) {
                next.look();
            }
        }
    }

    static void nobodyWaits() {
        LOOKS.clear();
    }

    void tick() {
        if (!mob.isAlive()) {
            clear();
            return;
        }
        if (mob.isNoAi()) {
            return;
        }
        long now = now();
        if (mob.getTarget() instanceof ServerPlayer target && target.isAlive()) {
            // However it came to that: a trap, one of its own that was struck, Minecraft. Or it would be asleep for ever.
            Memory memory = remember(target);
            if (memory.knows.state() != Awareness.State.FIGHT) {
                memory.place = target.position();
                memory.knows.reveal(now);
                found(target);
            }
        }
        if (now - looked >= (fights() ? LOOKS_FIGHTING : LOOKS_EVERY) && LOOKS.may(this)) {
            look();
        }
        for (int i = memories.size() - 1; i >= 0; i--) {
            Memory memory = memories.get(i);
            if (memory.player.isRemoved() || !memory.player.isAlive() || memory.player.level() != mob.level()) {
                forget(i);
                continue;
            }
            switch (memory.knows.tick(now)) {
                case STARTLED -> FoeSounds.breathesIn(mob);
                case SHOUTS -> shout(memory);
                case LOST -> stopGoingFor(memory.player);
                case GIVES_UP, NONE -> {
                }
            }
            keepAt(memory, now);
            if (memory.knows.empty()) {
                forget(i);
            } else {
                tell(memory);
            }
        }
    }

    private void keepAt(Memory memory, long now) {
        if (memory.knows.state() != Awareness.State.FIGHT) {
            return;
        }
        if (mob instanceof HasSenses own && own.keepsItsFight()) {
            if (mob.getTarget() == null) {
                memory.knows.letGo(now);
            } else if (mob.getTarget() == memory.player) {
                memory.knows.reveal(now); // As if it saw them, wherever they hide.
            }
        } else if (mob.getTarget() == null && now - memory.knows.sensed() <= LOOKS_AT_OTHERS && mob.canAttack(memory.player)) {
            mob.setTarget(memory.player); // Minecraft drops whoever is further than it looks for prey.
        }
    }

    /** And has nobody else to find out. */
    private boolean fights() {
        for (Memory memory : memories) {
            if (memory.knows.state() != Awareness.State.FIGHT) {
                return false;
            }
        }
        return !memories.isEmpty();
    }

    // What it sees.

    private void look() {
        int ticks = (int) Math.min(now() - looked, LOOKS_BACK);
        looked = now();
        if (Blindness.active(mob)) {
            return;
        }
        for (ServerPlayer player : around()) {
            Memory memory = memory(player);
            boolean fights = memory != null && memory.knows.state() == Awareness.State.FIGHT;
            if (!(fights ? mob.canAttack(player) : notices(player))) {
                if (memory != null) {
                    forget(memories.indexOf(memory));
                }
                continue;
            }
            boolean touching = mob.getBoundingBox().inflate(TOUCHES).intersects(player.getBoundingBox());
            if (touching && (memory == null || !memory.touching)) {
                memory = remember(player);
                memory.place = player.position();
                memory.knows.bumped(now());
            }
            if (memory != null) {
                memory.touching = touching;
            }
            if (fights) {
                if (now() - memory.looked < (mob.getTarget() == player ? LOOKS_FIGHTING : LOOKS_AT_OTHERS)) {
                    continue;
                }
                memory.looked = now();
            }
            // Whoever already fights them follows them with its eyes, as in Minecraft.
            double apparent = fights ? mob.distanceTo(player) <= Math.max(SEEN_FROM, mob.getAttributeValue(Attributes.FOLLOW_RANGE)) ? 0
                    : Double.POSITIVE_INFINITY : apparent(player);
            if (apparent <= Bulk.FARTHEST && free(Exposure.of(player).chest())) {
                memory = remember(player);
                memory.place = player.position();
                memory.knows.sees(apparent, ticks, now());
            }
        }
    }

    /** The nearest it could see, and those it remembers. */
    private List<ServerPlayer> around() {
        List<ServerPlayer> near = new ArrayList<>(2);
        for (var any : mob.level().players()) {
            ServerPlayer player = (ServerPlayer) any;
            if (mob.distanceToSqr(player) <= SEEN_FROM * SEEN_FROM || memory(player) != null) {
                near.add(player);
            }
        }
        if (near.size() > PLAYERS) {
            near.sort(Comparator.comparingDouble(mob::distanceToSqr));
            return near.subList(0, PLAYERS);
        }
        return near;
    }

    private double apparent(ServerPlayer player) {
        Exposure exposure = Exposure.of(player);
        Vec3 way = exposure.chest().subtract(mob.getEyePosition());
        double angle = Bulk.angle(Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG - 90 - mob.getYHeadRot());
        double height = Bulk.height(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG);
        double bulk = Bulk.of(exposure.cover(kind(mob) != SenseKind.MURK), angle, height);
        double apparent = Bulk.apparent(mob.distanceTo(player), bulk);
        // Invisible, or with the head of one of its own: the same share as in Minecraft.
        return apparent > Bulk.FARTHEST ? apparent
                : apparent * (player.isDiscrete() ? DISCRETE : 1) / Math.max(0.01, player.getVisibilityPercent(mob));
    }

    private boolean free(Vec3 point) {
        LOOKS.traced();
        return between(point).getType() == HitResult.Type.MISS;
    }

    private HitResult between(Vec3 point) {
        return mob.level().clip(new ClipContext(mob.getEyePosition(), point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
    }

    private boolean notices(ServerPlayer player) {
        return !player.isSpectator() && mob.canAttack(player) && !mob.isAlliedTo(player) && wants.test(player)
                && (!(mob instanceof HasSenses own) || own.attends());
    }

    // What it hears.

    private static List<Mob> listeners(Level level, Vec3 at, Noise noise) {
        double radius = noise.radius();
        return level.getEntitiesOfClass(Mob.class, AABB.ofSize(at, 2 * radius, 2 * radius, 2 * radius),
                mob -> mob.isAlive() && !mob.isNoAi() && obeys(mob) && mob.getEyePosition().distanceToSqr(at) <= radius * radius);
    }

    private boolean walled(Vec3 at, Noise noise) {
        if (!noise.wallMatters(mob.getEyePosition().distanceTo(at))) {
            return false;
        }
        HitResult hit = between(at);
        return hit.getType() != HitResult.Type.MISS && hit.getLocation().distanceToSqr(at) > 1; // Not what makes the noise.
    }

    // What it does.

    private void shout(Memory memory) {
        FoeSounds.shouts(mob);
        goFor(memory.player);
        found(memory.player);
        Vec3 mouth = mob.getEyePosition();
        for (Mob other : listeners(mob.level(), mouth, Noise.SHOUT)) {
            if (other != mob && Noise.SHOUT.reaches(other.getEyePosition().distanceTo(mouth), of(other).walled(mouth, Noise.SHOUT))) {
                suspect(other, memory.player, Awareness.HEARD_AT_MOST);
            }
        }
    }

    private void found(ServerPlayer player) {
        FINDERS.forEach(listener -> listener.accept(mob, player));
    }

    private void goFor(ServerPlayer player) {
        if (!(mob.getTarget() instanceof ServerPlayer other && other.isAlive())) {
            mob.setTarget(player);
        }
    }

    /** Without this a goal in progress would remember them. */
    private void stopGoingFor(ServerPlayer player) {
        if (mob.getTarget() != null && mob.getTarget() != player) {
            return;
        }
        for (WrappedGoal goal : mob.targetSelector.getAvailableGoals()) {
            if (goal.getGoal() instanceof TargetGoal) {
                goal.stop();
            }
        }
        mob.setTarget(null);
        if (mob.getLastHurtByMob() == player) {
            mob.setLastHurtByMob(null);
        }
        mob.getNavigation().stop();
    }

    @Nullable
    private Memory memory(ServerPlayer player) {
        for (Memory memory : memories) {
            if (memory.player == player) {
                return memory;
            }
        }
        return null;
    }

    private Memory remember(ServerPlayer player) {
        Memory memory = memory(player);
        if (memory == null) {
            memory = new Memory(player, new Awareness(Opponents.rank(mob) != FoeRank.COMMON, now()));
            memories.add(memory);
        }
        return memory;
    }

    private void forget(int i) {
        Memory memory = memories.remove(i);
        if (memory.told != 0 && !memory.player.hasDisconnected()) {
            PacketDistributor.sendToPlayer(memory.player, new SensePayload(mob.getId(), 0, false));
        }
        spent &= !memories.isEmpty();
    }

    private void tell(Memory memory) {
        int step = memory.knows.step();
        int news = step + (spent ? TOLD_SPENT : 0);
        if (news != memory.told) {
            memory.told = news;
            PacketDistributor.sendToPlayer(memory.player, new SensePayload(mob.getId(), step, spent));
        }
    }

    private long now() {
        return mob.level().getGameTime();
    }
}
