package dev.doomforge.murk;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.foe.Blindness;
import dev.doomforge.murk.core.BreathKey.Action;
import dev.doomforge.murk.core.BreathState;
import dev.doomforge.murk.core.BreathTuning;
import dev.doomforge.murk.core.Puff;
import dev.doomforge.ruin.Fires;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Doing.What;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Act;
import dev.doomforge.saga.core.Gift;
import java.util.List;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/** The gift of the breath: held, nobody hears the feet; blown, it blinds, puts flames out and wakes embers. */
public final class HeldBreath {
    /** Ticks between two blows. */
    public static final int BLOWS_EVERY = 10;
    /** The server may hear of the second one sooner. */
    private static final int SLACK = 3;
    /** What killing somebody in silence costs. */
    private static final int KILL_TICKS = 20;
    private static final int SPECKS = 16;
    private static final double BELOW_THE_EYES = 0.15;

    private HeldBreath() {
    }

    /** What the player's key asks for. */
    public static void asked(ServerPlayer player, Action action) {
        BreathState breath = MurkAttachments.breath(player);
        BreathTuning tuning = Murk.breath(player.level());
        boolean inside = MurkBreath.isLosing(player);
        switch (action) {
            case HOLD -> {
                if (able(player) && !CombatAttachments.data(player).striking() && breath.hold(inside, tuning)) {
                    player.syncData(MurkAttachments.BREATH);
                }
            }
            case LET_GO -> letGo(player);
            case BLOW -> {
                long now = player.level().getGameTime();
                Long last = player.getExistingDataOrNull(MurkAttachments.BLOWN);
                if (able(player) && (last == null || now - last >= BLOWS_EVERY - SLACK || now < last) && breath.blow(inside, tuning)) {
                    player.setData(MurkAttachments.BLOWN, now);
                    player.syncData(MurkAttachments.BREATH);
                    blow(player);
                }
            }
            case NONE -> {
            }
        }
    }

    private static boolean able(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && Gifts.has(player, Gift.BREATH);
    }

    /** Server only. */
    public static boolean holds(ServerPlayer player) {
        BreathState breath = player.getExistingDataOrNull(MurkAttachments.BREATH);
        return breath != null && breath.holding();
    }

    public static void letGo(ServerPlayer player) {
        if (holds(player)) {
            MurkAttachments.breath(player).letGo();
            player.syncData(MurkAttachments.BREATH);
        }
    }

    /** They have killed somebody without a sound: they go on holding it, but it was an effort. */
    public static void killedQuietly(ServerPlayer player) {
        if (holds(player)) {
            MurkAttachments.breath(player).spendHeld(KILL_TICKS, MurkBreath.isLosing(player), Murk.breath(player.level()));
            player.syncData(MurkAttachments.BREATH);
        }
    }

    /** Every tick, before it is spent. A strike ends it, unless it is a silent one. */
    static void check(ServerPlayer player) {
        CombatData data = CombatAttachments.data(player);
        if (holds(player) && (!able(player) || data.striking() && !data.silences())) {
            letGo(player);
        }
    }

    static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !CombatAttachments.data(player).silences()) {
            letGo(player);
        }
    }

    static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.IS_FALL)) {
            // Minecraft hurts before it makes the noise: whoever let go now would be heard, and no fall would be silent.
            player.server.tell(new TickTask(player.server.getTickCount(), () -> letGo(player)));
        } else {
            letGo(player);
        }
    }

    // The blow.

    private static void blow(ServerPlayer player) {
        Vec3 mouth = mouth(player);
        Vec3 look = player.getLookAngle();
        Fires.blown(player, mouth, look);
        Doing.begins(player, What.BURST, Act.Kind.BLOW, false);
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, new AABB(mouth, mouth).inflate(Puff.REACH), Mob::isAlive)) {
            if (reaches(player, mouth, look, mob) && Blindness.blind(mob, player)) {
                Doing.reaches(player, What.BURST, mob);
            }
        }
        Doing.over(player, What.BURST);
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other != player) {
                specks(player, (type, at, way) -> player.serverLevel().sendParticles(other, type, false, at.x, at.y, at.z, 0, way.x, way.y, way.z, 1));
            }
        }
        player.level().playSound(player, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.HORSE_BREATHE, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    private static boolean reaches(ServerPlayer player, Vec3 mouth, Vec3 look, Mob mob) {
        AABB box = mob.getBoundingBox();
        Vec3 nearest = new Vec3(Math.clamp(mouth.x, box.minX, box.maxX), Math.clamp(mouth.y, box.minY, box.maxY),
                Math.clamp(mouth.z, box.minZ, box.maxZ));
        for (Vec3 point : List.of(nearest, mob.getEyePosition(), box.getCenter())) {
            Vec3 way = point.subtract(mouth);
            if (Puff.reaches(look.x, look.y, look.z, way.x, way.y, way.z) && player.level().clip(new ClipContext(mouth, point,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    private static Vec3 mouth(Player player) {
        return player.getEyePosition().subtract(0, BELOW_THE_EYES, 0);
    }

    // How it looks. On the player's own client for them, and on the server for everybody else.

    /** Whoever draws one speck. */
    private interface Speck {
        void draw(SimpleParticleType type, Vec3 at, Vec3 way);
    }

    /** On the client of whoever blows. */
    public static void show(Player player) {
        specks(player, (type, at, way) -> player.level().addParticle(type, at.x, at.y, at.z, way.x, way.y, way.z));
        player.level().playSound(player, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.HORSE_BREATHE, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    private static void specks(Player player, Speck speck) {
        RandomSource random = player.getRandom();
        Vec3 look = player.getLookAngle();
        Vec3 from = mouth(player).add(look.scale(0.5));
        double wide = Math.tan(Math.toRadians(Puff.HALF_ANGLE)) * 0.6;
        for (int i = 0; i < SPECKS; i++) {
            Vec3 way = look.add(new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).scale(2 * wide))
                    .normalize().scale(0.12 + 0.28 * random.nextDouble());
            speck.draw(i % 4 == 3 ? MurkBlocks.ASH.get() : MurkBlocks.WISP.get(), from, way);
        }
    }
}
