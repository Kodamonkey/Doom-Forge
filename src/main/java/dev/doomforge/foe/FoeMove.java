package dev.doomforge.foe;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowCue;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.StrikeCurve;
import dev.doomforge.foe.core.StrikePhase;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;

/**
 * What a creature is doing with its body, as everybody sees it: a blow, or being staggered. The server sets it and
 * the client poses the model with it. Read it with {@link #of}.
 *
 * @param target id of whoever it is meant for, or -1
 * @param start  the creature's own {@code tickCount} on this side when it began
 * @param late   ticks it had been going on when it was told
 * @param toldAt game time at which it was told
 * @param cue    what is drawn of it while it warns
 * @param firm   a parry does not cut the attack that it belongs to
 */
public record FoeMove(String id, int windup, int active, int recovery, BlowPower power, int target, int start,
        int late, long toldAt, BlowCue cue, boolean firm) {
    /** Drawing a bow for the last ticks before the shot. */
    public static final String BOW = "bow";
    static final String STAGGER = "stagger";
    /** Staggered, and a critical is there for the taking. */
    private static final String OPEN = "open";
    static final FoeMove NONE = new FoeMove("", 0, 1, 0, BlowPower.NORMAL, -1, 0, 0, 0, BlowCue.PLAIN, false);
    private static final int LONGEST_ID = 64;

    /** What this creature is doing now, or null. Both sides. */
    @Nullable
    public static FoeMove of(LivingEntity entity) {
        FoeMove move = entity.getExistingDataOrNull(FoeAttachments.MOVE);
        return move == null || move == NONE || move.elapsed(entity, 0) > move.length() + 1 ? null : move;
    }

    static FoeMove of(Blow blow, int active, int target, Entity by, int elapsed, boolean firm) {
        return new FoeMove(blow.id(), blow.windup(), active, blow.recovery(), blow.power(), target,
                by.tickCount - elapsed, elapsed, by.level().getGameTime(), BlowCue.of(blow), firm);
    }

    static FoeMove stagger(Entity by, int ticks) {
        return new FoeMove(STAGGER, 0, 1, ticks, BlowPower.NORMAL, -1, by.tickCount, 0, by.level().getGameTime(),
                BlowCue.PLAIN, false);
    }

    public boolean staggered() {
        return id.equals(STAGGER) || open();
    }

    /** Defenceless: with the new core a click is a critical. See {@link Stagger#open}. */
    public boolean open() {
        return id.equals(OPEN);
    }

    /** The same stagger, open or no longer. */
    FoeMove opened(boolean open, Entity by) {
        return new FoeMove(open ? OPEN : STAGGER, windup, active, recovery, power, target, start,
                by.tickCount - start, by.level().getGameTime(), cue, firm);
    }

    /** It only pretends: there is nothing to answer. */
    public boolean feint() {
        return cue == BlowCue.FEINT;
    }

    public int length() {
        return windup + active - 1 + recovery;
    }

    /** Ticks since it began. */
    public float elapsed(Entity by, float partialTick) {
        return Math.max(0, by.tickCount - start + partialTick);
    }

    public StrikePhase phase(Entity by, float partialTick) {
        float t = elapsed(by, partialTick);
        if (staggered() || t > length()) {
            return StrikePhase.NONE;
        }
        return t < windup ? StrikePhase.WINDUP : t < windup + active ? StrikePhase.ACTIVE : StrikePhase.RECOVERY;
    }

    /** How far into the pose of the warning the body is, from 0 to about 1. */
    public float raised(Entity by, float partialTick) {
        return staggered() ? 0 : StrikeCurve.raised(elapsed(by, partialTick), windup);
    }

    /** How far into the pose of the blow that has landed the body is, from 0 to 1. */
    public float struck(Entity by, float partialTick) {
        return staggered() ? 0 : StrikeCurve.struck(elapsed(by, partialTick), windup, active, recovery);
    }

    /** How slumped a staggered body is, from 0 to 1. */
    public float slumped(Entity by, float partialTick) {
        return staggered() ? StrikeCurve.slumped(elapsed(by, partialTick), recovery) : 0;
    }

    /** Each side counts the ticks of a creature by itself, so what travels is how long ago it began. */
    static final class Sync implements AttachmentSyncHandler<FoeMove> {
        @Override
        public void write(RegistryFriendlyByteBuf buf, FoeMove move, boolean initialSync) {
            buf.writeUtf(move.id, LONGEST_ID);
            buf.writeVarInt(move.windup);
            buf.writeVarInt(move.active);
            buf.writeVarInt(move.recovery);
            buf.writeEnum(move.power);
            buf.writeVarInt(move.target);
            buf.writeVarInt(move.late);
            buf.writeVarLong(move.toldAt);
            buf.writeBoolean(initialSync);
            buf.writeEnum(move.cue);
            buf.writeBoolean(move.firm);
        }

        /** Somebody who has just come near is told late: the clock of the world says how much. */
        @Override
        public FoeMove read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, @Nullable FoeMove previous) {
            String id = buf.readUtf(LONGEST_ID);
            int windup = buf.readVarInt();
            int active = buf.readVarInt();
            int recovery = buf.readVarInt();
            BlowPower power = buf.readEnum(BlowPower.class);
            int target = buf.readVarInt();
            int late = buf.readVarInt();
            long toldAt = buf.readVarLong();
            Entity by = (Entity) holder;
            if (buf.readBoolean()) {
                late += (int) Math.clamp(by.level().getGameTime() - toldAt, 0, 1000);
            }
            return new FoeMove(id, windup, active, recovery, power, target, by.tickCount - late, late, toldAt, buf.readEnum(BlowCue.class), buf.readBoolean());
        }
    }
}
