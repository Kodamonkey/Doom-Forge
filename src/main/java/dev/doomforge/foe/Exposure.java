package dev.doomforge.foe;

import dev.doomforge.DoomForge;
import dev.doomforge.foe.core.Bulk;
import dev.doomforge.foe.core.Bulk.Posture;
import dev.doomforge.foe.core.Searchers;
import dev.doomforge.mobility.LowBody;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.murk.Murk;
import dev.doomforge.sorcery.SorceryAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** What there is of a player for enemies to see, whoever looks. It is worked out once for all of them. */
final class Exposure {
    /** {@code data/doomforge/tags/block/hides.json}. */
    private static final TagKey<Block> HIDES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "hides"));
    private static final int READS_PLACE_EVERY = 4;
    private static final long NEVER = Long.MIN_VALUE / 2;
    /** Less than this is not leaving their place. */
    private static final double STEP = 0.05;

    /** Who goes around looking for them. */
    final Searchers searchers = new Searchers();
    /** Whether somebody fights them, and when that was last asked. */
    boolean fought;
    long foughtAt = NEVER;
    private final ServerPlayer player;
    private long read = NEVER;
    private long placeRead = NEVER;
    private long quick = NEVER;
    private double light = 1;
    private boolean amongPlants;
    private boolean inFog;
    private Posture posture = Posture.STANDING;
    private double cover = 1;
    private Vec3 chest = Vec3.ZERO;
    private Vec3 stoodAt = Vec3.ZERO;
    private long stoodSince = Long.MAX_VALUE;

    Exposure(ServerPlayer player) {
        this.player = player;
    }

    static Exposure of(ServerPlayer player) {
        return player.getData(FoeAttachments.EXPOSURE);
    }

    /** They have just dashed or jumped off a wall. */
    void moves() {
        quick = player.level().getGameTime();
    }

    /** @param foggy the fog hides them from whoever asks */
    double cover(boolean foggy) {
        update();
        double hidden = amongPlants ? Bulk.plants(posture == Posture.CROUCHING || posture == Posture.LOW) : 1;
        return cover * (foggy && inFog ? Math.min(Bulk.FOG, hidden) : hidden);
    }

    Vec3 chest() {
        update();
        return chest;
    }

    /** Ticks since they last left their place, as far as whoever fights them has noticed. */
    int still() {
        long now = player.level().getGameTime();
        if (stoodSince > now || player.position().distanceToSqr(stoodAt) > STEP * STEP) {
            stoodAt = player.position();
            stoodSince = now;
        }
        return (int) (now - stoodSince);
    }

    private void update() {
        long now = player.level().getGameTime();
        if (read == now) {
            return;
        }
        read = now;
        if (now - placeRead >= READS_PLACE_EVERY || now < placeRead) {
            placeRead = now;
            readPlace();
        }
        posture = posture();
        cover = posture.share() * light * (now - quick < Bulk.QUICK_TICKS && now >= quick ? Bulk.QUICK : 1);
        chest = player.position().add(0, Bulk.chest(player.getBbHeight(), player.isCrouching()), 0);
    }

    private void readPlace() {
        Level level = player.level();
        BlockPos head = BlockPos.containing(player.getEyePosition());
        int bright = level.getMaxLocalRawBrightness(head);
        light = Bulk.light(SorceryAttachments.edgeLit(player) ? Math.max(bright, Bulk.LIT_BLADE) : bright);
        amongPlants = level.getBlockState(player.blockPosition()).is(HIDES) || level.getBlockState(head).is(HIDES);
        inFog = Murk.veil(level, player.getX(), player.getY(), player.getZ()) >= Murk.INSIDE;
    }

    private Posture posture() {
        switch (MobilityAttachments.stance(player)) {
            case LEDGE -> {
                return Posture.HANGING;
            }
            case SLIDE, ROLL -> {
                return Posture.LOW;
            }
            case WALL_LEFT, WALL_RIGHT -> {
                return Posture.RUNNING;
            }
            default -> {
            }
        }
        return LowBody.is(player) ? Posture.LOW : MobilityAttachments.gliding(player) ? Posture.GLIDING
                : player.isCrouching() || player.isVisuallyCrawling() ? Posture.CROUCHING
                : player.isSprinting() ? Posture.RUNNING : Posture.STANDING;
    }
}
