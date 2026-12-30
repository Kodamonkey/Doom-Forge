package dev.doomforge.mobility.client;

import com.google.common.collect.MapMaker;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.LowBody;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.Stance;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * With the new core: the body of every player in sight does what their {@link Stance} says, also for whoever comes later
 * and was told of no gesture. The glide is seen to by {@link GlideLook}.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class StanceLook {
    private static final int DUST = 3;
    /** The gesture comes right before or after the stance. This long without it, nobody will tell. */
    private static final int PATIENCE = 2;
    private static final int NEVER = 1000;

    private static final Map<Player, Seen> SEEN = new MapMaker().weakKeys().makeMap();

    private static final class Seen {
        private Stance stance = Stance.NONE;
        private int age;
        /** Ticks since the last one of a slide. */
        private int afterSlide = NEVER;
    }

    private StanceLook() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused() || !ServerConfig.newCore()) {
            return;
        }
        for (Player player : mc.level.players()) {
            if (player == mc.player) {
                MobilityAttachments.stand(player, MobilityAttachments.count(player, AnimClock.ticks()));
            }
            Stance stance = MobilityAttachments.stance(player);
            Seen seen = SEEN.computeIfAbsent(player, p -> new Seen());
            seen.age = seen.stance == stance ? seen.age + 1 : 0;
            seen.stance = stance;
            seen.afterSlide = stance == Stance.SLIDE ? 0 : Math.min(NEVER, seen.afterSlide + 1);
            pose(player, stance, seen.age);
            hands(player, stance);
            if (stance != Stance.SLIDE && seen.afterSlide <= PATIENCE + 1 && player.isVisuallySwimming()) {
                // Minecraft takes eleven ticks to lay somebody down who stood, half of them under the ground.
                player.swimAmount = player.swimAmountO = 1;
                PlayerAnimations.drop(player.getId());
            }
            if (stance == Stance.SLIDE && player.onGround() && !player.isInvisible()) {
                dust(player);
            }
        }
    }

    /** The edge tells what the hands do and for how long: nobody has to send these gestures. */
    private static void hands(Player player, Stance stance) {
        String clip = switch (stance) {
            case LEDGE -> MobilityClips.LEDGE;
            case CLIMB_UP -> MobilityClips.CLIMB_UP;
            case VAULT -> MobilityClips.VAULT;
            default -> null;
        };
        String playing = PlayerAnimations.feet(player.getId()).map(PlayerAnimations.Playing::id).orElse(null);
        if (clip != null && !clip.equals(playing)) {
            PlayerAnimations.play(player.getId(), clip, false);
        } else if (clip == null && MobilityClips.LEDGE.equals(playing)) {
            PlayerAnimations.stop(player.getId(), playing);
        }
    }

    private static void pose(Player player, Stance stance, int age) {
        PlayerAnimations.Playing playing = PlayerAnimations.feet(player.getId())
                .filter(p -> !p.clip().ending(AnimClock.ticks())).orElse(null);
        if (stance == Stance.SLIDE) {
            String clip = LowBody.is(player) && LowBody.inGap(player) ? MobilityClips.SLIDE_LOW : MobilityClips.SLIDE;
            if (playing == null || !playing.id().equals(clip)) {
                PlayerAnimations.play(player.getId(), clip, false);
            }
            return;
        }
        if (playing != null && MobilityClips.isSlide(playing.id())) {
            if (player.onGround() && !player.isVisuallySwimming()) {
                PlayerAnimations.play(player.getId(), MobilityClips.SLIDE_UP, false); // A fade would put the feet under the ground.
            } else {
                PlayerAnimations.stop(player.getId(), playing.id());
            }
        }
        if (playing == null && age == PATIENCE && !player.isLocalPlayer()) {
            String clip = switch (stance) {
                case ROLL -> MobilityClips.ROLL_FORWARD;
                case PLUNGE -> CombatClips.PLUNGE;
                case PLUNGE_LANDING -> CombatClips.PLUNGE_LANDING;
                default -> null;
            };
            if (clip != null) {
                PlayerAnimations.play(player.getId(), clip, false);
            }
        }
    }

    private static void dust(Player player) {
        BlockPos below = player.getOnPos();
        BlockState floor = player.level().getBlockState(below);
        if (floor.getRenderShape() == RenderShape.INVISIBLE) {
            return;
        }
        RandomSource random = player.getRandom();
        for (int i = 0; i < DUST; i++) {
            player.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, floor).setPos(below),
                    player.getX() + 0.5 * (random.nextDouble() - 0.5), player.getY() + 0.1,
                    player.getZ() + 0.5 * (random.nextDouble() - 0.5),
                    -2 * player.getDeltaMovement().x, 0.8, -2 * player.getDeltaMovement().z);
        }
    }
}
