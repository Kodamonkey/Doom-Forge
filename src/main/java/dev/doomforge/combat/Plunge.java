package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.PlungeConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.MobilityState;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What both sides share of the plunge: a blow with the weapon ahead that falls on whoever is below. */
public final class Plunge {
    public static final CombatSounds.Cue DIVE = new CombatSounds.Cue(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.5F, 1.35F);
    /** Steel, stone and weight. */
    public static final List<CombatSounds.Cue> LANDING = List.of(new CombatSounds.Cue(SoundEvents.ANVIL_LAND, 0.35F, 0.6F),
            new CombatSounds.Cue(SoundEvents.MACE_SMASH_GROUND, 0.9F, 0.8F));
    private static final int DUST = 32;
    private static final int SPARKS = 14;
    private static final Set<ComboFlag> BUSY = EnumSet.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE,
            ComboFlag.USING_ITEM, ComboFlag.HOLDING_SPELL, ComboFlag.LOCKED);

    private Plunge() {
    }

    /** Hands that can do nothing with a weapon now. A hit in progress is no obstacle: the plunge cuts it. */
    public static boolean busy(Set<ComboFlag> flags) {
        return flags.stream().anyMatch(BUSY::contains);
    }

    /** Nothing to stand on for this many blocks under the player's feet. */
    public static boolean clearBelow(Player player, double blocks) {
        AABB box = player.getBoundingBox();
        return player.level().noCollision(player, new AABB(box.minX, box.minY - blocks, box.minZ, box.maxX, box.minY, box.maxZ));
    }

    /**
     * The player touches the ground, on either side: when the hands and the feet are free again.
     *
     * @param now by the clock of the combo on this side
     */
    public static void land(Player player, CombatData data, long now) {
        int recovery = PlungeConfig.tuning().recoveryTicks();
        MobilityState state = MobilityAttachments.state(player);
        long gameTime = player.level().getGameTime();
        state.endPlunge();
        if (ServerConfig.newCore()) {
            int slack = player.level().isClientSide() ? 0 : ServerConfig.combat().serverSlackTicks();
            data.feet.plungeLands(now, recovery, slack, CombatWeapons.kind(player.getMainHandItem()) == WeaponKind.HEAVY);
            state.recoverUntil(gameTime + data.feet.rootedTicks());
        } else {
            data.feet.endStance(); // The new core may have been on when it began.
            state.recoverUntil(gameTime + recovery);
            data.combo.interrupt(now, recovery);
            data.guard.breakFor(now, recovery);
        }
    }

    /**
     * The ground jumps: pieces of it in a ring that opens, and a few sparks where the point went in. Each side draws it for its
     * own: the player's client, when their body is seen on the ground, and the server, for all the others.
     */
    public static void dust(Level level, Vec3 at, double radius, Mote mote) {
        RandomSource random = level.random;
        BlockState floor = level.getBlockState(BlockPos.containing(at.x, at.y - 0.2, at.z));
        for (int i = 0; i < DUST; i++) {
            double angle = 2 * Math.PI * (i + random.nextDouble()) / DUST;
            double x = Math.cos(angle);
            double z = Math.sin(angle);
            double out = radius * (0.35 + 0.25 * random.nextDouble());
            if (floor.getRenderShape() != RenderShape.INVISIBLE) {
                mote.draw(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x + x * out, at.y + 0.1, at.z + z * out,
                        x * 0.24, 0.15 * (1.4 + random.nextDouble()), z * 0.24);
            }
            if (i % 4 == 0) {
                mote.draw(ParticleTypes.POOF, at.x + x * radius * 0.7, at.y + 0.05, at.z + z * radius * 0.7, x * 0.12, 0.006, z * 0.12);
            }
        }
        for (int i = 0; i < SPARKS; i++) {
            mote.draw(CombatParticles.SPARK.get(), at.x + 0.15 * random.nextGaussian(), at.y + 0.15 + 0.05 * random.nextGaussian(),
                    at.z + 0.15 * random.nextGaussian(), 0.3 * random.nextGaussian(), 0.3 * random.nextGaussian(), 0.3 * random.nextGaussian());
        }
    }

    /** Draws one of them: where it is and how fast it goes. */
    public interface Mote {
        void draw(ParticleOptions what, double x, double y, double z, double dx, double dy, double dz);
    }

    /** It ends in the air. */
    public static void giveUp(Player player) {
        MobilityAttachments.state(player).endPlunge();
        CombatAttachments.data(player).feet.endStance();
    }

    /** Whatever ends a plunge before the ground, without a blow. */
    public static boolean broken(Player player) {
        return !player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping()
                || player.getAbilities().flying || player.isFallFlying() || player.isInWater() || player.isInLava()
                || player.onClimbable();
    }
}
