package dev.doomforge.combat.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.ComboEvent;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.PressResult;
import dev.doomforge.combat.net.ComboPressPayload;
import dev.doomforge.combat.net.ComboRejectedPayload;
import dev.doomforge.combat.net.CriticalPayload;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.sorcery.client.ClientSorcery;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import java.util.Set;
import dev.doomforge.murk.MurkHeartBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Takes the attack button while a combo weapon is held, runs the combo at once and tells the server,
 * which runs the same rules and deals the damage (design 6 and 11.1).
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientCombat {
    /** How long after the hit the critical may still come, if the streak fills up late. */
    private static final int CRITICAL_GRACE_TICKS = 5;

    /** Presses taken from Minecraft at the start of this tick. */
    private static int pendingPresses;
    private static int nextSeq;
    /** The attack button was down at the end of the last tick. */
    private static boolean attackWasDown;
    /** The button is still down since the last hit, which was not a critical. */
    private static boolean heldSinceHit;
    /** When the last hit ran its course. */
    private static long lastEnd;

    private ClientCombat() {
    }

    /** True when the attack button belongs to the combo and not to Minecraft. */
    static boolean claimsAttack(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null
                || !ServerConfig.combat().enabled()
                || !CombatWeapons.isComboWeapon(player.getMainHandItem())
                || player.isSpectator() || player.isPassenger() || player.isUnderWater()) {
            return false;
        }
        HitResult hit = mc.hitResult;
        if (hit instanceof EntityHitResult entityHit) {
            // Boats, frames, crystals and armor stands still break with a vanilla attack.
            return entityHit.getEntity() instanceof LivingEntity living && !(living instanceof ArmorStand);
        }
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = mc.level.getBlockState(pos);
            // In creative a sword breaks nothing, and in adventure mode it may not be allowed to.
            boolean canBreak = player.getMainHandItem().getItem().canAttackBlock(state, mc.level, pos, player)
                    && !player.blockActionRestricted(mc.level, pos, mc.gameMode.getPlayerMode());
            boolean breaksAtOnce = !state.isAir() && state.getDestroyProgress(player, mc.level, pos) >= 1.0F;
            // A heart of the fog is broken with whatever won the fight for it; while it is guarded, the blows are for its guards.
            boolean heart = state.getBlock() instanceof MurkHeartBlock && state.getValue(MurkHeartBlock.LOOK) != MurkHeartBlock.Look.AWAKE;
            return !(canBreak && (breaksAtOnce || heart || state.is(CombatWeapons.WEAPON_BREAKABLE)));
        }
        return true;
    }

    /** Counts presses and criticals alike. */
    private static int nextSeq() {
        return ++nextSeq;
    }

    /** Before Minecraft reads its keys: the clicks it never gets to see. */
    @SubscribeEvent
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (claimsAttack(mc)) {
            while (mc.options.keyAttack.consumeClick()) {
                pendingPresses++;
            }
        }
        ClientGuard.takeClicks(mc);
    }

    /**
     * Holding the button on a block makes Minecraft attack it every tick without a click. High priority,
     * so that other mods find it already cancelled.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        ClientGuard.onUse(mc, event);
        if (event.isAttack() && claimsAttack(mc)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (!attackWasDown) {
                // A new click that this tick's hotbar change hid from onClientTickPre.
                pendingPresses++;
            }
            if (mc.gameMode.isDestroying()) {
                mc.gameMode.stopDestroyBlock(); // Mining with another tool when the sword came out.
            }
        }
    }

    /** Low priority, to run after ClientSorcery: a spell cast this tick already cuts the hit. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onClientTickPost(ClientTickEvent.Post event) {
        boolean pressed = pendingPresses > 0;
        pendingPresses = 0;
        Minecraft mc = Minecraft.getInstance();
        attackWasDown = mc.options.keyAttack.isDown();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) {
            return;
        }
        long now = AnimClock.ticks();
        ComboTuning tuning = CombatWeapons.tuning(player);
        CombatData data = CombatAttachments.data(player);
        data.applyCuts(MobilityAttachments.state(player).lastDashStart(), ClientSorcery.castCount(),
                ClientSorcery.chargeCount(), CombatWeapons.kind(player.getMainHandItem()));
        Set<ComboFlag> flags = CombatFacts.read(player, ClientSorcery.holdingSpell());
        ClientGuard.readButton(mc, player, data, flags, now);
        if (pressed && DirectCritical.tryStart(player, data, flags, nextSeq + 1, now)) {
            nextSeq();
        } else if (pressed && ClientPlunge.tryStart(player, data, flags)) {
            heldSinceHit = false;
        } else if (pressed) {
            int seq = nextSeq();
            if (data.combo.press(now, seq, flags, tuning, false) != PressResult.IGNORED) {
                // Minecraft only reports a hotbar change next tick, and the server would judge the press by the
                // old item: refuse it, or start a hit of another kind of weapon and then cut it.
                player.connection.send(new ServerboundSetCarriedItemPacket(player.getInventory().selected));
                PacketDistributor.sendToServer(new ComboPressPayload(seq, data.combo.startsOver()));
            }
        }
        wantCritical(mc, player, data, now);
        List<ComboEvent> events = data.combo.tick(now, flags, tuning, false);
        for (ComboEvent e : events) {
            switch (e.type()) {
                case STARTED -> {
                    if (!ComboEvent.cancelled(events, e.seq())) {
                        MobilityAttachments.state(player).endIFrames(player.level().getGameTime());
                    }
                    if (e.critical()) {
                        startCritical(player, events, e.seq());
                    } else {
                        heldSinceHit = attackWasDown;
                    }
                    HitSpec spec = data.combo.hit();
                    PlayerAnimations.play(player.getId(), CombatClips.hit(e.hit()), spec.impactTick(),
                            spec.durationTicks());
                }
                case IMPACT -> {
                    if (!ServerConfig.newCore()) {
                        slash(player, e.hit(), data);
                    }
                }
                case CANCELLED -> PlayerAnimations.stop(player.getId(), CombatClips.hit(e.hit()));
                case ENDED -> lastEnd = now;
                case DROPPED -> {
                }
            }
        }
        if (CombatSounds.whistles(data.combo, now)) {
            slash(player, data.combo.hitIndex(), data);
        }
        ClientGuard.update(player, data, CombatFacts.read(player, ClientSorcery.holdingSpell()), now);
    }

    private static void slash(LocalPlayer player, int hit, CombatData data) {
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), CombatSounds.SLASH,
                SoundSource.PLAYERS, CombatSounds.SLASH_VOLUME, CombatSounds.slashPitch(hit, data.seenKind), false);
    }

    /**
     * The attack button, still down from the click of this hit or pressed again during it, asks for the critical
     * when the hit ends. The streak may fill up a little after, if the server is far away.
     */
    private static void wantCritical(Minecraft mc, LocalPlayer player, CombatData data, long now) {
        if (!attackWasDown) {
            heldSinceHit = false;
        } else if (data.combo.active()) {
            heldSinceHit = data.combo.hitIndex() != ComboState.CRITICAL;
        }
        CriticalTuning critical = GuardConfig.critical(data.seenKind);
        boolean wanted = heldSinceHit && (data.combo.active() || now - lastEnd <= CRITICAL_GRACE_TICKS)
                && claimsAttack(mc) && CombatAttachments.streak(player) >= critical.streakHits()
                && Stamina.state(player).covers(critical.cost());
        data.combo.requestCritical(wanted ? critical.hit() : null, wanted ? nextSeq + 1 : 0);
    }

    private static void startCritical(LocalPlayer player, List<ComboEvent> events, int seq) {
        nextSeq = seq;
        heldSinceHit = false;
        int instead = 0;
        for (ComboEvent e : events) {
            if (e.type() == ComboEvent.Type.DROPPED && !e.critical()) {
                instead = e.seq();
            }
        }
        PacketDistributor.sendToServer(new CriticalPayload(seq, instead));
        // Shown now; the server says the same a moment later.
        Stamina.state(player).spend(GuardConfig.critical(CombatAttachments.data(player).seenKind).cost(),
                Stamina.tuning(player));
    }

    /** Network handler for a refused press. Runs on the main thread, on a client only. */
    public static void onRejected(ComboRejectedPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            CombatAttachments.data(player).combo.cancelSeq(payload.seq());
        }
    }

    /** Static state must not leak into the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        pendingPresses = 0;
        attackWasDown = false;
        heldSinceHit = false;
        ClientGuard.forget();
        ClientPlunge.forget();
        DirectCritical.forget();
    }
}
