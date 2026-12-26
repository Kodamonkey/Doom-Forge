package dev.doomforge.deep;

import dev.doomforge.config.DeepConfig;
import dev.doomforge.deep.core.EndingScript;
import dev.doomforge.deep.core.HallPlan;
import dev.doomforge.deep.core.HallState;
import dev.doomforge.deep.net.MomentPayload;
import dev.doomforge.murk.Murk;
import dev.doomforge.progress.EmberFlaskItem;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.core.EmberSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Looks after the hall while somebody is in it: builds it, puts the smith at his anvil, opens and closes the way back,
 * and plays the ending. There is only one hall, and nothing of a fight outlives those who were in it.
 */
public final class DeepHall {
    private static final int RESCUE_EVERY = 10;
    /** Ticks standing in the light until it takes them. */
    private static final int IN_LIGHT = 16;
    private static final double LIGHT_WIDTH = 1.3;

    @Nullable
    private static DeepHall running;

    private final ServerLevel level;
    private final HallState state = new HallState();
    private final Map<UUID, Integer> inLight = new HashMap<>();
    /** What each one's flask held when the fight began. */
    private final Map<UUID, Integer> flasks = new HashMap<>();
    private final Set<UUID> winners = new HashSet<>();
    @Nullable
    private Vhal smith;
    @Nullable
    private FloorMark light;
    @Nullable
    private FloorMark blade;
    private int ending;
    private int echo;

    private DeepHall(ServerLevel level) {
        this.level = level;
    }

    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !Hall.is(level)) {
            return;
        }
        if (running == null || running.level != level) {
            if (level.players().isEmpty()) {
                return;
            }
            running = new DeepHall(level);
        }
        running.tick();
    }

    static void onServerStopped(ServerStoppedEvent event) {
        running = null;
    }

    /** Nobody else goes down for now. */
    static boolean busy() {
        return running != null && running.state.busy(running.ending);
    }

    /**
     * Somebody is about to come down. If the end has been told and there is somebody left in the hall, the light takes
     * them home: he has to be at his anvil again, and as strong as whoever comes down has earned.
     */
    static void makeRoom(ServerPlayer coming) {
        if (running == null || running.state.now() != HallState.Now.ENDING) {
            return;
        }
        for (ServerPlayer player : List.copyOf(running.level.players())) {
            if (player != coming && player.isAlive() && !player.isSpectator()) {
                DeepDoor.goBack(player);
                player.displayClientMessage(Component.translatable("notice.doomforge.deep_taken_back"), true);
            }
        }
        running.state.again();
    }

    static boolean ending() {
        return running != null && running.state.now() == HallState.Now.ENDING;
    }

    /** The way back is open. */
    public static boolean open() {
        return running != null && running.light != null && !running.light.isRemoved();
    }

    @Nullable
    public static Vhal smith() {
        return running == null ? null : running.smith;
    }

    static void onWoken(Vhal vhal) {
        if (running != null && running.smith == vhal) {
            running.flasks.clear();
            for (ServerPlayer player : running.level.players()) {
                running.flasks.put(player.getUUID(), EmberFlaskItem.charges(player));
            }
        }
    }

    static void onFallen(Vhal vhal) {
        if (running != null && running.smith == vhal) {
            running.won();
        }
    }

    private void tick() {
        boolean people = false;
        boolean fighters = false;
        for (ServerPlayer player : level.players()) {
            people |= player.isAlive();
            fighters |= player.isAlive() && !player.isCreative() && !player.isSpectator();
        }
        fighters &= level.getDifficulty() != Difficulty.PEACEFUL;
        boolean there = smith != null && !smith.isRemoved();
        switch (state.tick(people, fighters, there, there && smith.awake())) {
            case PREPARE -> prepare();
            case CLOSE -> close();
            case CLEAR -> clear();
            case NOTHING -> { }
        }
        if (state.now() == HallState.Now.ENDING) {
            playEnding();
        }
        if (light != null) {
            guideBack();
        }
        if (level.getGameTime() % RESCUE_EVERY == 0 && state.now() != HallState.Now.EMPTY) {
            rescueItems();
        }
    }

    // One attempt after another.

    private void prepare() {
        clear();
        Hall.build(level);
        echo = 0;
        for (ServerPlayer player : level.players()) {
            echo = Math.max(echo, DeepConfig.echo().level(DeepAttachments.of(player).victories()));
        }
        smith = Vhal.place(level, Hall.MIDDLE, Hall.SMITH, Hall.SMITH_YAW, echo);
        openLight();
    }

    private void openLight() {
        light = FloorMark.harmless(level, FloorMark.Kind.LIGHT, Hall.LIGHT, 1, 0);
        level.addFreshEntity(light);
        level.playSound(null, Hall.LIGHT.x, Hall.LIGHT.y, Hall.LIGHT.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.2F, 0.8F);
    }

    private void close() {
        if (light != null) {
            light.discard();
            light = null;
            level.playSound(null, Hall.LIGHT.x, Hall.LIGHT.y, Hall.LIGHT.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2, 0.6F);
        }
        inLight.clear();
    }

    /** Everything that lived for the fight goes with it. What people have dropped stays. */
    private void clear() {
        List<Entity> gone = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof FloorMark || entity instanceof VhalShadow || entity instanceof Enemy) {
                gone.add(entity);
            }
        }
        gone.forEach(Entity::discard);
        smith = null;
        light = null;
        blade = null;
        ending = 0;
        winners.clear();
        inLight.clear();
    }

    /** Things that fall from the hall come back to where people come in. */
    private void rescueItems() {
        AABB under = new AABB(Hall.MIDDLE, Hall.MIDDLE).inflate(HallPlan.SHAFT + 2, 0, HallPlan.SHAFT + 2)
                .expandTowards(0, HallPlan.BOTTOM, 0).move(0, -4, 0);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, under)) {
            item.setDeltaMovement(Vec3.ZERO);
            item.setPos(Hall.ARRIVAL.add(-2, 0.5, 0));
            item.hasImpulse = true;
        }
    }

    private void guideBack() {
        for (ServerPlayer player : List.copyOf(level.players())) {
            boolean inside = player.isAlive() && !player.isSpectator()
                    && Math.hypot(player.getX() - Hall.LIGHT.x, player.getZ() - Hall.LIGHT.z) < LIGHT_WIDTH
                    && Math.abs(player.getY() - Hall.LIGHT.y) < 3;
            if (!inside) {
                inLight.remove(player.getUUID());
            } else if (inLight.merge(player.getUUID(), 1, Integer::sum) >= IN_LIGHT) {
                inLight.remove(player.getUUID());
                DeepDoor.goBack(player);
            }
        }
    }

    // The end.

    private void won() {
        state.won();
        ending = 0;
        winners.clear();
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            DeepDeeds deeds = DeepAttachments.of(player);
            deeds.won();
            DeepAttachments.sync(player);
            Progress.award(player, EmberSource.VHAL);
            winners.add(player.getUUID());
            boolean drank = EmberFlaskItem.charges(player) < flasks.getOrDefault(player.getUUID(), 0);
            new DeepVictory(player, echo, drank).tell();
        }
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Enemy && entity != smith) {
                entity.kill();
            }
        }
    }

    private void playEnding() {
        ending++;
        switch (EndingScript.at(ending)) {
            case BLADE_RISES -> {
                blade = FloorMark.harmless(level, FloorMark.Kind.BLADE, Hall.OVER_ANVIL, 1, 0);
                level.addFreshEntity(blade);
                sound(SoundEvents.BEACON_POWER_SELECT, 2, 0.6F);
            }
            case HAMMERED -> {
                Vec3 at = Hall.OVER_ANVIL.add(0, 1.6, 0);
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 20, 0.3, 0.9, 0.3, 0);
                level.sendParticles(ProgressRegistry.EMBER.get(), at.x, at.y, at.z, 80, 0.3, 1, 0.3, 0.2);
                float done = EndingScript.finished(ending);
                if (blade != null) {
                    blade.setDone(done);
                }
                sound(SoundEvents.ANVIL_LAND, 3, 0.6F + 0.2F * done);
                MomentPayload.shake(level, at, 0.6F);
            }
            case BLADE_GIVEN -> giveBlade();
            case FORGE_BURNS -> {
                Hall.stoke(level, HallBlock.BURNING);
                Hall.heat(level, -1, HallBlock.BURNING);
                sound(SoundEvents.BLAZE_SHOOT, 4, 0.4F);
                sound(SoundEvents.ENDER_DRAGON_GROWL, 1.5F, 0.5F);
                MomentPayload.shake(level, Hall.MIDDLE, 1);
            }
            case WORDS -> {
                Murk.turnGolden(level.getServer());
                MomentPayload.words(level, Component.translatable(echo == 0 ? "ending.doomforge.words" : "ending.doomforge.echo_words"));
                sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 2, 0.7F);
            }
            case LIGHT -> openLight();
            case NONE -> { }
        }
        if (blade != null && ending > EndingScript.LEAVES) {
            carryBlade();
        }
        if (ending > EndingScript.BURNS && ending < EndingScript.LIGHT && ending % 3 == 0) {
            shower();
        }
    }

    /** From the anvil to the hands of one of those who have won. */
    private void carryBlade() {
        for (UUID id : winners) {
            if (level.getPlayerByUUID(id) instanceof ServerPlayer player) {
                float share = (ending - EndingScript.LEAVES) / (float) (EndingScript.GIVEN - EndingScript.LEAVES);
                Vec3 to = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(1.1));
                Vec3 at = Hall.OVER_ANVIL.lerp(to, share * share).add(0, 2 * share * (1 - share), 0);
                blade.setPos(at);
                return;
            }
        }
    }

    /** Sparks out of the great mouth, over everybody. */
    private void shower() {
        double x = Hall.MIDDLE.x + (level.random.nextDouble() - 0.5) * 34;
        double z = Hall.MIDDLE.z - 18 + level.random.nextDouble() * 34;
        level.sendParticles(ProgressRegistry.EMBER.get(), x, Hall.MIDDLE.y + 5, z, 14, 5, 3, 5, 0.05);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level.playSound(null, Hall.OVER_ANVIL.x, Hall.OVER_ANVIL.y, Hall.OVER_ANVIL.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    private void giveBlade() {
        if (blade != null) {
            blade.discard();
            blade = null;
        }
        for (UUID id : winners) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.isAlive()) {
                LastBlade.pay(player);
                player.serverLevel().sendParticles(ProgressRegistry.EMBER.get(), player.getX(), player.getY(0.4), player.getZ(), 50, 0.5, 0.5, 0.5, 0.1);
                player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RETURN,
                        SoundSource.PLAYERS, 1.5F, 0.6F);
            }
        }
    }
}
