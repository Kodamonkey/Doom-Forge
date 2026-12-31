package dev.doomforge.combat.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.AirStrikes;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.Forms;
import dev.doomforge.combat.Openings;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.AirString;
import dev.doomforge.combat.core.Click;
import dev.doomforge.combat.core.ComboEvent;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.ImpactKind;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.PressResult;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.combat.net.ComboCorrectedPayload;
import dev.doomforge.combat.net.ComboPressPayload;
import dev.doomforge.combat.net.ComboRejectedPayload;
import dev.doomforge.combat.net.CriticalPayload;
import dev.doomforge.combat.net.StrikeLandedPayload;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.ClientMobility;
import dev.doomforge.sorcery.client.ClientSorcery;
import dev.doomforge.sorcery.client.EdgeGlow;
import dev.doomforge.stamina.Stamina;
import dev.doomforge.twinblades.TwinBladesSounds;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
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
    /** How many ticks it has been down since its last click. */
    private static int heldFor;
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
    static int nextSeq() {
        return ++nextSeq;
    }

    /** The button that is down has already given something else. */
    static void forgetHold() {
        heldSinceHit = false;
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
        if (mc.player != null && !mc.isPaused()) {
            tellBeforeWeapon(mc.player, CombatAttachments.data(mc.player)); // The wheel turns between two ticks.
        }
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
        heldFor = attackWasDown && !pressed ? heldFor + 1 : 0;
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) {
            return;
        }
        long now = AnimClock.ticks();
        ComboTuning tuning = CombatWeapons.tuning(player);
        CombatData data = CombatAttachments.data(player);
        applyCuts(player, data, now);
        ClientGuard.hearParries(player, data, now);
        ClientGuard.readButton(mc, player, data, now);
        ParrySight.look(player, data, now);
        Set<ComboFlag> flags = CombatFacts.read(player, ClientSorcery.holdingSpell(), now);
        ClientForms.tick(player, data, flags, now);
        pressed = ClientForms.press(player, data, flags, pressed, now);
        boolean asksCritical = false;
        ClientSilence.forget();
        if (ServerConfig.newCore()) {
            data.keepPlace(now);
            asksCritical = choose(player, data, flags, tuning, pressed, now);
        } else if (pressed && ClientPlunge.tryStart(player, data, flags)) {
            heldSinceHit = false;
        } else if (pressed) {
            int seq = nextSeq();
            if (data.combo.press(now, seq, flags, tuning, false) != PressResult.IGNORED) {
                tell(player, new ComboPressPayload(seq, data.combo.startsOver()));
            }
        }
        wantCritical(mc, player, data, asksCritical, now);
        List<ComboEvent> events = data.combo.tick(now, flags, tuning, false);
        for (ComboEvent e : events) {
            switch (e.type()) {
                case STARTED -> {
                    data.strikesBegun.begins(e.seq());
                    if (!ComboEvent.cancelled(events, e.seq())) {
                        MobilityAttachments.state(player).endIFrames(player.level().getGameTime());
                    }
                    if (e.critical()) {
                        startCritical(player, data, events, e.seq());
                    } else {
                        heldSinceHit = attackWasDown && e.move() != Move.SILENT;
                    }
                    if (e.move() == Move.SILENT) {
                        ClientSilence.starts(data);
                    }
                    data.feet.struck(e.move(), now);
                    if (e.move() == Move.SLAM) {
                        setFall(player, Math.min(player.getDeltaMovement().y, -AirString.SLAM_FALL));
                    }
                    HitSpec spec = data.combo.hit();
                    data.shownStrike = Forms.strikeClip(player, data, e.move(), e.hit());
                    PlayerAnimations.play(player.getId(), data.shownStrike, spec.impactTick(),
                            spec.durationTicks());
                    if (e.move() == Move.DASH && mc.options.keyUp.isDown()) {
                        ClientMobility.lunge(player, data.combo.spec().push());
                    } else if (e.critical() && ServerConfig.newCore()
                            && player.level().getEntity(data.openFoe) instanceof LivingEntity open) {
                        ClientMobility.lungeAt(player, open, data.combo.spec().push());
                    } else if ((e.move() == Move.CHAIN || e.move() == Move.ANSWER) && ServerConfig.newCore()) {
                        ClientMobility.advance(player, data.combo.spec());
                    } else if (e.move() == Move.SILENT) {
                        ClientSilence.moves(player, data, now);
                    }
                    if (e.move() == Move.ANSWER) {
                        ParrySight.spent(data);
                    }
                }
                case IMPACT -> {
                    if (Forms.doubled(player, data, e.move())) {
                        data.second.follow(now, e.hit(), data.combo.hit(), data.combo.hitStart());
                    }
                    if (e.move() == Move.SILENT) {
                        ClientSilence.touch(player, data);
                    } else if (ServerConfig.newCore()) {
                        touch(player, data, tuning);
                        ClientSorcery.edgeLands(player);
                    } else {
                        slash(player, e.hit(), data);
                    }
                }
                case ACTIVE -> touch(player, data, tuning);
                case CANCELLED -> {
                    PlayerAnimations.stop(player.getId(), data.shownStrike);
                    data.second.cancel();
                    ClientMobility.stopLunge();
                    EdgeGlow.noGlint();
                }
                case ENDED -> lastEnd = now;
                case DROPPED -> {
                }
            }
        }
        data.second.due(now).forEach(echo -> TwinBladesSounds.play(player, TwinBladesSounds.ECHO));
        if (CombatSounds.whistles(data.combo, now)) {
            slash(player, data.combo.move().likeHit(data.combo.hitIndex()), data);
        }
        if (data.combo.active() && data.combo.spec().hasBeat() && now - data.combo.hitStart() == data.combo.spec().beatFrom()) {
            EdgeGlow.glint(now);
        }
        ClientGuard.update(player, data, now);
        if (data.striking() || data.guard.stance() || data.feet.plunges(now)) {
            data.feet.fought(now);
        }
    }

    private static void applyCuts(LocalPlayer player, CombatData data, long now) {
        WeaponKind kind = CombatWeapons.kind(player.getMainHandItem());
        tellBeforeWeapon(player, data); // One of the keys of the hotbar was read in this tick, after the wheel.
        if (data.cutsForm(ClientSorcery.castCount(), kind)) {
            ClientForms.stop(player, data, now);
        }
        if (ServerConfig.newCore()) {
            data.applyCuts(now, ClientSorcery.castCount(), kind, CombatWeapons.moves(player).spellGrace());
        } else {
            data.applyCuts(MobilityAttachments.state(player).lastDashStart(), ClientSorcery.castCount(),
                    ClientSorcery.chargeCount(), kind);
        }
    }

    /**
     * With the new core: what a click gives, and what a kept one will, depends on what the body is doing.
     *
     * @return whether it asks for a critical on somebody open
     */
    private static boolean choose(LocalPlayer player, CombatData data, Set<ComboFlag> flags, ComboTuning tuning,
            boolean pressed, long now) {
        boolean clicked = pressed || data.combo.buffered();
        LivingEntity open = clicked || attackWasDown ? Openings.aimed(player, ClientCombat::isRival) : null;
        data.openFoe = open == null ? CriticalPayload.NOBODY : open.getId();
        data.openSince = open == null ? 0 : Openings.since(open);
        MoveTable table = CombatWeapons.moves(player);
        StrikeChoice.Facts facts = AirStrikes.facts(player, data, table, open != null,
                Stamina.state(player).covers(GuardConfig.critical(data.seenKind).cost()), 0, now);
        facts.sinceParry = data.parryGuess.since(now);
        ClientSilence.read(player, data, facts, table, pressed, now);
        boolean slams = !pressed && slams(data, now);
        facts.held = slams || !pressed && data.combo.buffered() && data.combo.waitingSeq() == data.slamSeq;
        Click click = Click.of(facts);
        if (!pressed && !slams) {
            data.combo.choose(click.strike().move());
        } else if (!click.critical() && (click.strike().move() == Move.CHAIN || click.strike().move() == Move.AIR)
                && !data.combo.air().struck() && ClientPlunge.tryStart(player, data, flags)) {
            heldSinceHit = false;
        } else {
            int seq = nextSeq();
            if (slams) {
                data.slamSeq = seq;
            }
            if (click.press(data.combo, now, seq, flags, table, tuning)) {
                tell(player, new ComboPressPayload(seq, data.combo.order(), click.strike().row(), now, data.combo.follows(),
                        ClientSilence.asks(data, click.strike().move())));
            }
        }
        return clicked && click.critical();
    }

    /** The button is still down after a strike of the air, and it is time for what comes next. */
    private static boolean slams(CombatData data, long now) {
        return heldFor >= AirString.HOLD_TICKS && data.combo.active() && data.combo.move() == Move.AIR && !data.combo.buffered()
                && data.combo.spec().onBeat(now - data.combo.hitStart(), 0);
    }

    private static void setFall(LocalPlayer player, double y) {
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, y, v.z);
    }

    /** Before a guard, a dash or a spell cuts the strike in progress, and before the server is told of it. */
    public static void aboutToCut(CombatData data, long now) {
        if (data.combo.lands(now)) {
            tellLanded(data);
        }
    }

    /** Another kind of weapon, or none, cuts the strike too. Minecraft tells the server of it at the beginning of the next tick. */
    private static void tellBeforeWeapon(LocalPlayer player, CombatData data) {
        ItemStack held = player.getMainHandItem();
        if (data.combo.landed() && data.seenKind.cutBy(CombatWeapons.kind(held), CombatWeapons.isComboWeapon(held))) {
            tellLanded(data);
        }
    }

    private static void tellLanded(CombatData data) {
        PacketDistributor.sendToServer(new StrikeLandedPayload(data.combo.activeSeq()));
    }

    private static void tell(LocalPlayer player, ComboPressPayload press) {
        holdSameWeapon(player);
        PacketDistributor.sendToServer(press);
    }

    /**
     * Minecraft only reports a hotbar change next tick, and the server would judge the press by the old item: refuse
     * it, or start a hit of another kind of weapon and then cut it.
     */
    private static void holdSameWeapon(LocalPlayer player) {
        player.connection.send(new ServerboundSetCarriedItemPacket(player.getInventory().selected));
    }

    /** With the new core: the blade cuts, and whoever it reaches for the first time is felt at once. */
    private static void touch(LocalPlayer player, CombatData data, ComboTuning tuning) {
        ComboState combo = data.combo;
        ImpactKind kind = ImpactKind.of(data.seenKind, combo.move().likeHit(combo.hitIndex()));
        boolean first = !combo.connected();
        for (LivingEntity e : StrikeTargets.reached(player, combo.spec(), combo.move().taller(), tuning, ClientCombat::isRival)) {
            if (combo.strikes(e.getId())) {
                Impact.landed(kind, e);
            }
        }
        if (first && combo.connected()) {
            data.feet.hit();
            if (combo.move() == Move.AIR) {
                setFall(player, AirString.lift(combo.hitIndex(), player.getDeltaMovement().y));
                player.resetFallDistance();
            }
        }
    }

    /** As far as the client knows. */
    public static boolean isRival(LivingEntity e) {
        return Forms.looksLikeRival(e);
    }

    private static void slash(LocalPlayer player, int hit, CombatData data) {
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), CombatSounds.SLASH,
                SoundSource.PLAYERS, CombatSounds.SLASH_VOLUME, CombatSounds.slashPitch(hit, data.seenKind), false);
    }

    /**
     * The attack button, still down from the click of this hit or pressed again during it, asks for the critical
     * when the hit ends. The streak may fill up a little after, if the server is far away.
     *
     * @param asks a click asks for one already, on somebody open
     */
    private static void wantCritical(Minecraft mc, LocalPlayer player, CombatData data, boolean asks, long now) {
        if (!attackWasDown) {
            heldSinceHit = false;
        } else if (data.combo.active()) {
            // In the air the button that stays down is for the slam.
            heldSinceHit = data.combo.hitIndex() != ComboState.CRITICAL && !data.combo.move().ofTheAir() && data.combo.move() != Move.SILENT;
        }
        CriticalTuning critical = GuardConfig.critical(data.seenKind);
        boolean full = streakFull(player, data, now);
        boolean wanted = asks || heldSinceHit && (data.combo.active() || now - lastEnd <= CRITICAL_GRACE_TICKS)
                && claimsAttack(mc) && full
                && Stamina.state(player).covers(critical.cost());
        int seq = wanted ? nextSeq + 1 : ComboState.NO_PRESS;
        if (ServerConfig.newCore()) {
            data.combo.awaitCritical(wanted ? CombatWeapons.moves(player).spec(Move.CRITICAL, 0) : null, seq, asks);
        } else {
            data.combo.requestCritical(wanted ? critical.hit() : null, seq);
        }
    }

    /** The streak is worth a critical, or a storm, and nothing has taken it yet that the server has still to tell of. */
    static boolean streakFull(LocalPlayer player, CombatData data, long now) {
        return data.spentStreak.full(CombatAttachments.streak(player), GuardConfig.critical(data.seenKind).streakHits(), now);
    }

    private static void startCritical(LocalPlayer player, CombatData data, List<ComboEvent> events, int seq) {
        nextSeq = seq;
        heldSinceHit = false;
        int instead = 0;
        for (ComboEvent e : events) {
            // With the new core one kept during another critical is told too.
            if (e.type() == ComboEvent.Type.DROPPED && (ServerConfig.newCore() ? e.move() != Move.CRITICAL : !e.critical())) {
                instead = e.seq();
            }
        }
        if (ServerConfig.newCore()) {
            data.askedOpenings.ask(data.openFoe, data.openSince, seq);
            if (data.openFoe == data.parryGuess.foe()) {
                ParrySight.spent(data);
            }
            holdSameWeapon(player);
        }
        data.spentStreak.spend(AnimClock.ticks(), seq);
        PacketDistributor.sendToServer(new CriticalPayload(seq, instead, data.openFoe, data.openSince));
        // Shown now; the server says the same a moment later.
        Stamina.state(player).spend(GuardConfig.critical(data.seenKind).cost(),
                Stamina.tuning(player));
    }

    /** Network handler for a refused press. Runs on the main thread, on a client only. */
    public static void onRejected(ComboRejectedPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            CombatData data = CombatAttachments.data(player);
            data.combo.cancelSeq(payload.seq());
            data.askedOpenings.refused(payload.seq());
            data.spentStreak.refused(payload.seq());
            data.strikesBegun.refused(payload.seq());
            ClientForms.refused(player, data, payload.seq());
        }
    }

    /**
     * Network handler, with the new core: the server made another strike of a press. The gesture changes in this tick and
     * keeps the contact of a strike that began when this one did; once it has landed there is no point in another one, and
     * only its times change. Runs on the main thread, on a client only.
     */
    public static void onCorrected(ComboCorrectedPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || payload.move() == null) {
            return;
        }
        CombatData data = CombatAttachments.data(player);
        boolean critical = data.combo.hitIndex() == ComboState.CRITICAL;
        Move was = data.combo.move();
        if (!data.combo.correct(payload.seq(), payload.move(), payload.place(), CombatWeapons.moves(player))) {
            return;
        }
        data.feet.corrected(was, payload.move(), AnimClock.ticks());
        ClientMobility.stopLunge();
        if (critical) { // The parry that it was for opened nobody. The server says what stamina there is.
            data.askedOpenings.refused(payload.seq());
            data.spentStreak.refused(payload.seq());
        }
        if (payload.move() == Move.ANSWER) {
            ParrySight.spent(data);
        }
        if (data.combo.landed()) {
            return;
        }
        HitSpec spec = data.combo.hit();
        int gone = (int) (AnimClock.ticks() - data.combo.hitStart());
        int contact = Math.max(1, spec.impactTick() - gone);
        data.shownStrike = Forms.strikeClip(player, data, payload.move(), payload.place());
        PlayerAnimations.play(player.getId(), data.shownStrike, contact, Math.max(contact + 1, spec.durationTicks() - gone));
    }

    /** Static state must not leak into the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        pendingPresses = 0;
        attackWasDown = false;
        heldSinceHit = false;
        ClientGuard.forget();
        ClientSilence.forget();
        ClientForms.forget();
        ClientPlunge.forget();
        ClientLift.forget();
    }
}
