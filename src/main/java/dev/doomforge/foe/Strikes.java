package dev.doomforge.foe;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.Defended;
import dev.doomforge.combat.server.DefenseListener;
import dev.doomforge.combat.server.DefenseRewards;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.Lunge;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.PerfectStep;
import dev.doomforge.saga.Doing;
import dev.doomforge.sorcery.SorceryDamage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The attack a mob is making: it warns, lands and rests, and meanwhile the mob keeps its place. Get it with
 * {@link #of}, start it with {@link #start}; from then on it runs by itself. Server side; everybody else sees
 * {@link FoeMove}.
 */
public final class Strikes {
    /**
     * A blow in the act of hurting somebody.
     *
     * @param seen what stops it, if that was looked at before; null if it has to be looked at now
     */
    public record Landing(Mob attacker, Blow blow, LivingEntity target, @Nullable Defended seen) {}

    /** Neither guard, parry, aegis nor shield stops it. */
    public static final ResourceKey<DamageType> UNSTOPPABLE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "unstoppable"));
    private static final ResourceLocation FACTOR =
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "blow_factor");
    /** Ticks between two attacks of the same mob, on top of the rest. */
    static final int PAUSE = 10;
    static final float TURN_PER_TICK = 30;
    private static final double GIVE_UP_BEYOND = 12;
    private static final double SPEED_OF_A_STEP = Blow.STEP_TICKS;
    /** Minecraft's own event for the bite of a ravager or a hoglin that hits nobody. */
    private static final byte BITE = 4;

    @Nullable
    private static Landing landing;

    private final Mob mob;
    private final StrikeCycle cycle = new StrikeCycle();
    private final Set<LivingEntity> struck = new HashSet<>();
    /** Whom this blow has hurt, or has seen step out of it at the last moment: nobody steps out of it twice. */
    private final Set<LivingEntity> settled = new HashSet<>();
    /** With the new core: the one that has landed and waits for whoever is far away. The next may have begun already. */
    @Nullable
    private PendingBlow pending;
    /** The same, while what comes of it is happening. */
    @Nullable
    private PendingBlow resolving;
    @Nullable
    private LivingEntity target;
    /** Its AI goes for the same target, so when the AI forgets it the blow has no sense. */
    private boolean aimedByAi;
    private float yaw;
    /** Where the last push of a charge found it. */
    private Vec3 ranFrom = Vec3.ZERO;
    private int freeAt;

    Strikes(Mob mob) {
        this.mob = mob;
    }

    public static Strikes of(Mob mob) {
        return mob.getData(FoeAttachments.STRIKES);
    }

    @Nullable
    static Strikes existing(LivingEntity entity) {
        return entity instanceof Mob ? entity.getExistingDataOrNull(FoeAttachments.STRIKES) : null;
    }

    /**
     * The blow that this damage belongs to, or null if it is something else. It answers only from inside
     * {@code hurt}, damage events included: that is how a guard or a parry sees who strikes and with what.
     */
    @Nullable
    public static Landing landing(DamageSource source) {
        return landing != null && landing.attacker == source.getEntity() ? landing : null;
    }

    /** What this player was seen to stop this damage with as it landed, or null if that has to be looked at now. */
    @Nullable
    public static Defended seen(ServerPlayer defender, DamageSource source) {
        Landing own = landing(source);
        return own != null && own.target == defender ? own.seen : null;
    }

    /** Begins an attack. False if it cannot now: busy, just finished another, staggered or without AI. */
    public boolean start(Attack attack, LivingEntity at) {
        if (!ready() || !(mob.level() instanceof ServerLevel)) {
            return false;
        }
        target = at;
        aimedByAi = mob.getTarget() == at;
        yaw = turnPerTick(mob) < TURN_PER_TICK ? mob.getYRot() : towardsTarget();
        cycle.begin(attack);
        Root.STRIKING.hold(mob);
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        if (at instanceof ServerPlayer player) {
            Turns.started(mob, player, attack);
        }
        begin(0);
        return true;
    }

    /** Nothing keeps it from starting an attack. */
    public boolean ready() {
        return !busy() && mob.tickCount >= freeAt && mob.isAlive() && !mob.isNoAi() && !Stagger.active(mob);
    }

    /** What comes of a blow that waited is happening: whoever asks meanwhile is told of the moment in which it landed. */
    private boolean back() {
        return resolving != null && resolving.waited() && !resolving.cut;
    }

    public boolean busy() {
        return back() || cycle.busy();
    }

    public StrikePhase phase() {
        return back() ? StrikePhase.ACTIVE : cycle.phase();
    }

    /** The current blow, or null. */
    @Nullable
    public Blow blow() {
        return back() ? resolving.blow : cycle.blow();
    }

    /** Which blow of the attack it is, from 0. */
    public int index() {
        return resolving != null ? resolving.index : cycle.index();
    }

    public int elapsed() {
        return back() ? resolving.blow.windup() : cycle.elapsed();
    }

    @Nullable
    public LivingEntity target() {
        return back() ? resolving.target : target;
    }

    /** Ends the attack where it is: nothing more lands, and what had landed and was waiting comes to nothing. */
    public void cut() {
        pending = null;
        if (resolving != null) {
            resolving.cut = true;
        }
        if (cycle.busy()) {
            end(true);
        }
    }

    /** A blow that may be for this player lands within so many ticks, or has landed and waits for whoever is far away. */
    public static boolean nearlyLands(LivingEntity attacker, ServerPlayer player, int ticks) {
        Strikes strikes = existing(attacker);
        if (strikes == null) {
            return false;
        }
        return strikes.pending != null && strikes.pending.asks(player) || strikes.cycle.phase() == StrikePhase.WINDUP
                && strikes.target == player && strikes.cycle.blow().windup() - strikes.cycle.elapsed() <= ticks;
    }

    /** Whether the first real blow of this attack would reach somebody who stood still, counting the step forward. */
    public static boolean inReach(Mob mob, Attack attack, LivingEntity target) {
        Blow blow = attack.opener();
        double reach = blow.shape().reach() + blow.advance() + target.getBbWidth() / 2 - BlowShape.PLAYER_HALF_WIDTH;
        return Turns.distance(mob, target) <= reach - 0.1
                && target.getY() < mob.getY() + mob.getBbHeight() && target.getY() + target.getBbHeight() > mob.getY()
                && mob.getSensing().hasLineOfSight(target);
    }

    private void begin(int elapsed) {
        struck.clear();
        settled.clear();
        tell(elapsed);
        if (!cycle.blow().isFeint()) {
            FoeSounds.warn(mob, cycle.blow());
        }
        if (mob instanceof MakesBlows m) {
            m.onBlowStart(cycle.blow());
        }
    }

    private void tell(int elapsed) {
        mob.setData(FoeAttachments.MOVE,
                FoeMove.of(cycle.blow(), cycle.activeTicks(), target.getId(), mob, elapsed, cycle.firm()));
    }

    /** Before the mob's own tick. */
    void tick() {
        if (pending != null) {
            if (mob.isAlive() && !mob.isNoAi()) {
                look(now());
            } else {
                pending = null;
            }
        }
        if (!busy()) {
            return;
        }
        if (!goesOn()) {
            end(true);
            return;
        }
        StrikeCycle.Event event = cycle.tick();
        if (event == StrikeCycle.Event.OVER) {
            end(false);
            return;
        }
        if (event == StrikeCycle.Event.NEXT) {
            begin(cycle.elapsed());
        }
        if (!cycle.locked()) {
            yaw = Mth.approachDegrees(yaw, towardsTarget(), turnPerTick(mob));
        }
        face();
        if (cycle.stepping()) {
            step();
        }
        if (event == StrikeCycle.Event.LANDS) {
            land();
        } else if (event == StrikeCycle.Event.HITTING) {
            goOnHitting();
        }
        if (busy() && mob instanceof MakesBlows m) {
            m.onBlowTick(cycle.blow(), cycle.elapsed());
        }
    }

    /** After the mob's own tick, in which its AI may have turned it. */
    void afterTick() {
        if (busy()) {
            face();
        }
    }

    private boolean goesOn() {
        if (!mob.isAlive() || mob.isNoAi() || target.isRemoved() || target.level() != mob.level()) {
            return false;
        }
        if (cycle.phase() != StrikePhase.WINDUP) {
            return true;
        }
        Blow blow = cycle.blow();
        // A long charge is meant for whoever is far away.
        double runs = blow.lunge().charges() ? blow.lunge().speed() * blow.active() : 0;
        return target.isAlive() && (!aimedByAi || mob.getTarget() == target)
                && Turns.distance(mob, target) <= Math.max(GIVE_UP_BEYOND + blow.shape().reach(), runs);
    }

    /** Degrees it can turn in a tick. With the new core nobody snaps round to whoever has got behind it. */
    static float turnPerTick(Mob mob) {
        MakesBlows ours = mob instanceof MakesBlows m ? m : null;
        float own = ours != null ? ours.turnPerTick() : TURN_PER_TICK;
        return ServerConfig.newCore() && (ours == null || !ours.turnsAsItSays()) ? Math.min(own, Opponents.rank(mob).turn()) : own;
    }

    /** The same outside its blows, where it turned so many degrees until now. */
    static float turnPerTick(Mob mob, float usual) {
        return ServerConfig.newCore() ? Math.min(usual, turnPerTick(mob)) : usual;
    }

    private float towardsTarget() {
        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        return dx * dx + dz * dz < 1.0E-4 ? mob.getYRot() : (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
    }

    private void face() {
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = cycle.locked() ? yaw : towardsTarget();
    }

    private Vec3 ahead() {
        return Vec3.directionFromRotation(0, yaw);
    }

    /** A bit of the step forward, up to touching the target, or a little before, and never off a ledge. */
    private void step() {
        double length = cycle.blow().advance() / SPEED_OF_A_STEP * (mob instanceof MakesBlows m ? m.pace() : 1);
        double touching = (mob.getBbWidth() + target.getBbWidth()) / 2;
        double room = Turns.distance(mob, target) - (mob instanceof MakesBlows b ? Math.max(touching, b.stepsUpTo()) : touching);
        Vec3 step = ahead().scale(Math.min(length, Math.max(0, room)));
        if (step.horizontalDistanceSqr() > 1.0E-6 && (!mob.onGround() || standsAfter(step))) {
            mob.move(MoverType.SELF, step);
        }
    }

    private boolean standsAfter(Vec3 step) {
        AABB there = mob.getBoundingBox().move(step);
        return !mob.level().noCollision(mob, there.expandTowards(0, -1.1, 0).setMaxY(there.minY + 0.1));
    }

    private void land() {
        Blow blow = cycle.blow();
        if (blow.isFeint()) {
            return;
        }
        mob.swing(InteractionHand.MAIN_HAND);
        if (blow.lunge().leaps()) {
            double speed = blow.lunge().leapSpeed(Turns.distance(mob, target));
            Vec3 ahead = ahead();
            mob.setDeltaMovement(ahead.x * speed, blow.lunge().up(), ahead.z * speed);
            mob.hasImpulse = true;
        } else if (blow.shape().kind() != BlowShape.Kind.NONE) {
            FoeSounds.swing(mob);
        }
        charge(blow);
        if (ServerConfig.newCore() && PendingBlow.waits(blow)) {
            if (pending != null) {
                look(Long.MAX_VALUE); // No blow is that quick, but none may be lost.
            }
            pending = new PendingBlow(mob, blow, cycle.index(), target, yaw);
            look(now());
        } else {
            landed(blow, hit(blow));
        }
    }

    /** What the blow does besides hurting. */
    private void landed(Blow blow, boolean hurt) {
        if (!hurt && (mob instanceof Ravager || mob instanceof HoglinBase)) {
            mob.level().broadcastEntityEvent(mob, BITE);
        }
        if (mob instanceof MakesBlows m) {
            m.onBlowImpact(blow, hurt);
        }
    }

    private long now() {
        return mob.level().getGameTime();
    }

    /** Notes how each player was when they saw it land. When it is known of all of them, it hurts them all at once. */
    private void look(long now) {
        PendingBlow waiting = pending;
        asItLanded(waiting, () -> {
            for (LivingEntity who : waiting.due(now)) {
                ServerPlayer player = who instanceof ServerPlayer p ? p : null;
                boolean reached = who.isAlive() && who.level() == mob.level() && reaches(waiting.blow, who);
                if (!reached && player != null) {
                    goesOver(waiting.blow, player);
                }
                waiting.saw(who, new PendingBlow.Seen(reached, reached && player != null ? defended(waiting.blow, player) : null,
                        player != null && dodged(waiting.blow, player)));
            }
            if (waiting.over(now)) {
                pending = null;
                resolving = waiting;
                try {
                    landed(waiting.blow, hit(waiting));
                } finally {
                    resolving = null;
                }
            }
        });
    }

    /** With the mob where it was, and as it was turned, when the blow landed: that is what everybody saw. */
    private void asItLanded(PendingBlow waiting, Runnable job) {
        if (!waiting.waited()) {
            job.run();
            return;
        }
        Vec3 place = mob.position();
        float turned = mob.getYRot();
        float body = mob.yBodyRot;
        float aimed = yaw;
        mob.setPos(waiting.at);
        mob.setYRot(waiting.yaw);
        mob.yBodyRot = waiting.yaw;
        yaw = waiting.yaw;
        try {
            job.run();
        } finally {
            yaw = aimed;
            if (mob.position().equals(waiting.at)) { // Whoever has killed may have gone back to its place.
                mob.setPos(place);
                mob.setYRot(turned);
                mob.yBodyRot = body;
            }
        }
    }

    private Defended defended(Blow blow, ServerPlayer player) {
        Landing outer = landing;
        landing = new Landing(mob, blow, player, null);
        try {
            return DefenseListener.look(player, source(mob, blow.power()));
        } finally {
            landing = outer;
        }
    }

    private boolean hit(PendingBlow waiting) {
        boolean hurt = false;
        for (LivingEntity victim : waiting.reached()) {
            if (waiting.cut) {
                break; // Somebody has turned it back.
            }
            if (victim.isAlive() && victim.level() == mob.level() && harm(mob, waiting.blow, victim, waiting.seen(victim).defended())) {
                hurt = true;
                waiting.settled.add(victim);
            }
        }
        if (!waiting.cut) {
            reward(waiting.blow, waiting.stepped(), waiting.settled);
        }
        return hurt;
    }

    private void goOnHitting() {
        Blow blow = cycle.blow();
        hit(blow);
        if (!busy()) {
            return;
        }
        boolean landed = blow.lunge().leaps() && mob.onGround() && cycle.elapsed() > blow.windup() + 1;
        if (landed || blow.lunge().charges() && runsInto(blow)) {
            cycle.endActive();
            mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
            tell(cycle.elapsed());
        } else {
            charge(blow);
        }
    }

    private void charge(Blow blow) {
        if (blow.lunge().charges()) {
            Vec3 speed = ahead().scale(blow.lunge().speed());
            mob.setDeltaMovement(speed.x, mob.getDeltaMovement().y, speed.z);
            mob.hasImpulse = true;
            ranFrom = mob.position();
        }
    }

    /** It has run into something, and not only along it. */
    private boolean runsInto(Blow blow) {
        return mob.horizontalCollision
                && Lunge.stops(mob.position().subtract(ranFrom).horizontalDistance(), blow.lunge().speed());
    }

    private boolean hit(Blow blow) {
        boolean hurt = false;
        for (LivingEntity victim : within(blow)) {
            if (!busy()) {
                break; // Somebody has turned it back.
            }
            if (struck.contains(victim)) {
                continue;
            }
            if (!reaches(blow, victim)) {
                if (victim instanceof ServerPlayer player) {
                    goesOver(blow, player);
                }
            } else {
                struck.add(victim);
                if (harm(mob, blow, victim)) {
                    hurt = true;
                    settled.add(victim);
                }
            }
        }
        if (busy() && ServerConfig.newCore()) {
            rewardSteps(blow);
        }
        return hurt;
    }

    /** Its blow is over for this one, who parried it: the dash that came before is not worth a second reward. */
    public static void settle(LivingEntity attacker, LivingEntity victim) {
        Strikes strikes = existing(attacker);
        if (strikes != null && strikes.busy()) {
            (strikes.resolving != null ? strikes.resolving.settled : strikes.settled).add(victim);
        }
        if (attacker instanceof MakesBlows m && victim instanceof ServerPlayer player) {
            m.onAnswered(player, false);
        }
    }

    /** Every player who dashed out of it at the last moment. The first may cut the blow, and the others count too. */
    private void rewardSteps(Blow blow) {
        List<? extends Player> near = blow.sweeping() ? mob.level().players()
                : target instanceof Player player ? List.of(player) : List.of();
        List<ServerPlayer> steps = new ArrayList<>();
        for (Player player : near) {
            if (player instanceof ServerPlayer stepped && !settled.contains(stepped) && dodged(blow, stepped)) {
                steps.add(stepped);
            }
        }
        reward(blow, steps, settled);
    }

    private void reward(Blow blow, List<ServerPlayer> stepped, Set<LivingEntity> settled) {
        List<ServerPlayer> steps = stepped.stream().filter(p -> p.isAlive() && p.level() == mob.level() && !settled.contains(p)).toList();
        settled.addAll(steps);
        steps.forEach(player -> {
            DefenseRewards.stepped(player, mob, blow);
            if (mob instanceof MakesBlows m) {
                m.onAnswered(player, true);
            }
        });
    }

    private boolean dodged(Blow blow, ServerPlayer player) {
        Vec3 from = CombatAttachments.data(player).dashFrom;
        long dashed = CombatAttachments.data(player).dashStart(MobilityAttachments.state(player).lastDashStart());
        return from != null && PerfectStep.dodged(dashed, now(),
                blow.shape(), spot(from, player), mob.getBbHeight()) && sees(from.add(0, player.getEyeHeight(), 0));
    }

    private boolean sees(Vec3 point) {
        return mob.level().clip(new ClipContext(mob.getEyePosition(), point, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, mob)).getType() == HitResult.Type.MISS;
    }

    private List<LivingEntity> within(Blow blow) {
        if (blow.shape().kind() == BlowShape.Kind.NONE) {
            return List.of();
        }
        if (!blow.sweeping()) {
            return target.isAlive() ? List.of(target) : List.of();
        }
        List<LivingEntity> out = new ArrayList<>(mob.level().getEntitiesOfClass(Player.class,
                mob.getBoundingBox().inflate(blow.shape().reach() + 1), p -> p.isAlive() && !p.isSpectator()));
        if (target.isAlive() && !out.contains(target)) {
            out.add(target);
        }
        return out;
    }

    private boolean reaches(Blow blow, LivingEntity victim) {
        if (blow.shape().kind() == BlowShape.Kind.CONTACT) {
            return mob.getBoundingBox().inflate(blow.shape().reach()).intersects(victim.getBoundingBox());
        }
        return blow.shape().catches(spot(victim.position(), victim), mob.getBbHeight()) && mob.hasLineOfSight(victim);
    }

    /** Rolling is worth something when a blow goes over whoever does it. */
    private void goesOver(Blow blow, ServerPlayer player) {
        if (player.isAlive() && player.level() == mob.level() && blow.shape().kind() != BlowShape.Kind.CONTACT
                && blow.shape().goesOver(spot(player.position(), player), mob.getBbHeight(), player.getDimensions(Pose.STANDING).height())
                && mob.hasLineOfSight(player)) {
            Doing.ducks(player, mob);
            if (mob instanceof MakesBlows m) {
                m.onDucked(player);
            }
        }
    }

    /** Where somebody is for this blow if they stand at {@code at}. */
    private BlowShape.Spot spot(Vec3 at, LivingEntity who) {
        Vec3 ahead = ahead();
        double dx = at.x - mob.getX();
        double dz = at.z - mob.getZ();
        return new BlowShape.Spot(dx * ahead.x + dz * ahead.z, dx * ahead.z - dz * ahead.x, at.y - mob.getY(),
                who.getBbHeight(), who.getBbWidth() / 2);
    }

    /**
     * Hurts somebody with a blow, now: it never waits for anybody's connection. The attack under way does it by
     * itself; call it for what a blow leaves behind: a shot, a wave.
     *
     * @return whether it took damage
     */
    public static boolean harm(Mob mob, Blow blow, LivingEntity target) {
        return harm(mob, blow, target, null);
    }

    private static boolean harm(Mob mob, Blow blow, LivingEntity target, @Nullable Defended seen) {
        Landing outer = landing;
        landing = new Landing(mob, blow, target, seen);
        try {
            if (blow.damage() == Blow.OWN_DAMAGE && blow.power().steel()) {
                return ownAttack(mob, blow.factor(), target);
            }
            float amount = blow.damage() == Blow.OWN_DAMAGE
                    ? (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * blow.factor() : blow.damage();
            DamageSource source = source(mob, blow.power());
            boolean hurt = target.hurt(source, amount);
            if (hurt) {
                mob.setLastHurtMob(target);
                if (mob.level() instanceof ServerLevel level) {
                    EnchantmentHelper.doPostAttackEffects(level, target, source);
                }
            }
            return hurt;
        } finally {
            landing = outer;
        }
    }

    /** The mob's own attack, with its weapon, its enchantments and whatever else it does to whom it hits. */
    private static boolean ownAttack(Mob mob, float factor, LivingEntity target) {
        AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage == null || factor == 1) {
            return mob.doHurtTarget(target);
        }
        damage.addOrUpdateTransientModifier(
                new AttributeModifier(FACTOR, factor - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        try {
            return mob.doHurtTarget(target);
        } finally {
            damage.removeModifier(FACTOR);
        }
    }

    private static DamageSource source(Mob mob, BlowPower power) {
        return switch (power) {
            case NORMAL, STRONG -> mob.damageSources().mobAttack(mob);
            case UNSTOPPABLE -> mob.damageSources().source(UNSTOPPABLE, mob);
            case MAGIC -> SorceryDamage.arcane(mob.level(), mob);
        };
    }

    private void end(boolean cut) {
        cycle.cut();
        struck.clear();
        settled.clear();
        Root.STRIKING.release(mob);
        mob.removeData(FoeAttachments.MOVE);
        freeAt = mob.tickCount + (mob instanceof MakesBlows m ? m.pause() : PAUSE);
        if (target instanceof ServerPlayer player) {
            Turns.ended(mob, player, cut);
        }
        target = null;
        if (mob instanceof MakesBlows m) {
            m.onBlowsOver(cut);
        }
    }
}
