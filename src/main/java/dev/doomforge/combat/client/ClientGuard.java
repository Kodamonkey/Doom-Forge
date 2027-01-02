package dev.doomforge.combat.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.GuardPose;
import dev.doomforge.combat.GuardPress;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.GuardTuning;
import dev.doomforge.combat.core.ImpactKind;
import dev.doomforge.combat.core.UnheardParries;
import dev.doomforge.combat.core.UseOrder;
import dev.doomforge.combat.core.UseTap;
import dev.doomforge.combat.net.GuardOutcomePayload;
import dev.doomforge.combat.net.GuardPayload;
import dev.doomforge.combat.net.ParryHeardPayload;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.folk.FolkBody;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.sorcery.client.ClientSorcery;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Takes the use button for the guard while a combo weapon is held, unless Minecraft has something to do with it.
 * That is decided when it is pressed and holds until it is let go. {@link ClientCombat} drives it, so that both
 * buttons are read in the same order on every tick.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientGuard {
    /** Just under what Minecraft asks for to start running (LocalPlayer.hasEnoughImpulseToStartSprinting). */
    private static final float WALKING_IMPULSE = 0.79F;
    /** What is left of the steps of someone whose hit was parried. */
    private static final float HELD_IMPULSE = 0.15F;
    /** As long as any other press. */
    private static final int KEPT_TICKS = 6;

    /** The press belongs to the guard until the button is let go. */
    private static boolean claimed;
    private static boolean pendingPress;
    /** How long the feet have held that press back. */
    private static int waited;
    /** A press on a neighbour, until it is known whether it talks or guards. */
    private static final UseTap tap = new UseTap();
    /** The button was down at the end of the last tick. */
    private static boolean useWasDown;
    /** The hands were busy at the end of the last tick. */
    private static boolean wasBusy;
    /** What the server was last told. */
    private static boolean toldDown;
    /** A parried hit keeps the player in place until then. */
    private static long heldUntil;
    /** With the new core: parries that the server has told of since the last tick. */
    private static final List<News> parries = new ArrayList<>();

    /** @param begun the last strike or form that had begun here when the news came: what is refused later in that tick was one */
    private record News(GuardOutcomePayload parry, int begun) {}

    private ClientGuard() {
    }

    /** True when a press of the use button now would raise the guard and not do something of Minecraft's. */
    static boolean claimsUse(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (!canGuard(mc, player)) {
            return false;
        }
        if (ServerConfig.newCore()) {
            return choice(mc, player) == UseOrder.Does.GUARD;
        }
        return !player.isSecondaryUseActive() && !usesOffHand(player) && !isForMinecraft(mc);
    }

    private static boolean canGuard(Minecraft mc, LocalPlayer player) {
        return player != null && mc.level != null && mc.gameMode != null && mc.screen == null
                && GuardConfig.guard().enabled() && CombatWeapons.isComboWeapon(player.getMainHandItem())
                && !player.isSpectator() && !player.isPassenger() && !player.isUnderWater() && !player.isUsingItem();
    }

    private static UseOrder.Does choice(Minecraft mc, LocalPlayer player) {
        return UseOrder.choose(UseFacts.read(mc, player, usesOffHand(player), isForMinecraft(mc)));
    }

    /** With the new core, a press on a neighbour waits to be a tap or the guard: Minecraft does not get it. */
    private static boolean claimsTap(Minecraft mc) {
        if (!ServerConfig.newCore() || !canGuard(mc, mc.player) || choice(mc, mc.player) != UseOrder.Does.NEIGHBOUR) {
            return false;
        }
        tap.begin(((EntityHitResult) mc.hitResult).getEntity().getId());
        pendingPress = false; // One that the feet were holding back.
        waited = 0;
        claimed = true;
        return true;
    }

    /** Whether the crosshair is on something that the button uses. */
    private static boolean isForMinecraft(Minecraft mc) {
        HitResult hit = mc.hitResult;
        if (hit instanceof EntityHitResult entityHit) {
            return !(entityHit.getEntity() instanceof LivingEntity living && ClientCombat.isRival(living));
        }
        return hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockState(blockHit.getBlockPos()).is(CombatWeapons.USE_WITH_WEAPON);
    }

    private static boolean usesOffHand(LocalPlayer player) {
        ItemStack stack = player.getOffhandItem();
        if (stack.isEmpty()) {
            return false;
        }
        FoodProperties food = stack.getFoodProperties(player);
        return food != null ? player.canEat(food.canAlwaysEat()) : stack.is(CombatWeapons.OFFHAND_OVER_GUARD);
    }

    /** Before Minecraft reads its keys. */
    static void takeClicks(Minecraft mc) {
        if (!claimed && mc.options.keyUse.isDown() && !useWasDown && claimsTap(mc)) {
            while (mc.options.keyUse.consumeClick()) {
                // It is the one that waits.
            }
        }
        if (tap.waiting()) {
            return;
        }
        if (claimed || claimsUse(mc)) {
            while (mc.options.keyUse.consumeClick()) {
                pendingPress = true;
            }
        }
        claimed |= pendingPress;
    }

    /** Minecraft repeats the use of a button that is held. */
    static void onUse(Minecraft mc, InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        if (!claimed && !useWasDown && claimsUse(mc)) {
            // A new click that this tick's hotbar change hid from takeClicks.
            claimed = true;
            pendingPress = true;
        }
        if (claimed) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** Before the combo moves on: raising the guard cuts the hit in progress and the click that was waiting. */
    static void readButton(Minecraft mc, LocalPlayer player, CombatData data, long now) {
        GuardTuning tuning = GuardConfig.guard();
        useWasDown = mc.options.keyUse.isDown();
        if (tap.waiting()) {
            switch (tap.tick(useWasDown)) {
                case WAITS -> {
                    return;
                }
                case TALK -> {
                    claimed = false;
                    talk(mc, player);
                    return;
                }
                case GUARD -> pendingPress = true;
            }
        }
        boolean pressed = pendingPress;
        pendingPress = false;
        boolean down = claimed && useWasDown && CombatWeapons.isComboWeapon(player.getMainHandItem());
        boolean newCore = ServerConfig.newCore();
        // The first moment of a roll, or a plunge: the press waits, and tells the server nothing yet.
        boolean waits = pressed && (newCore && data.feet.holds(Action.GUARD, now) || !ClientForms.lets(player));
        waited = waits ? waited + 1 : 0;
        if (waited > KEPT_TICKS) {
            pressed = false; // The guard still goes up later, if the button is down.
            waited = 0;
        }
        pendingPress = waits && pressed;
        if (pressed && newCore && !waits) {
            ClientSorcery.giveWay(player);
        }
        boolean busy = waits || GuardState.busy(flags(player, now), tuning);
        data.guard.hold(down);
        if (pressed && !busy) {
            ClientCombat.aboutToCut(data, now);
            ClientForms.cut(player);
            GuardPress.apply(player, data, now, now);
            data.guard.hold(down);
            // Minecraft only reports a hotbar change next tick, and the server would judge the press by the old item.
            player.connection.send(new ServerboundSetCarriedItemPacket(player.getInventory().selected));
            tell(GuardPayload.Change.PRESS);
        } else if (down && !busy && (wasBusy || !toldDown)) {
            tell(GuardPayload.Change.HOLD);
        }
        if (!down) {
            claimed = false;
            if (toldDown) {
                tell(GuardPayload.Change.RELEASE);
            }
        }
        wasBusy = busy;
    }

    private static void talk(Minecraft mc, LocalPlayer player) {
        Entity to = mc.level.getEntity(tap.whom());
        if (to instanceof FolkBody && mc.gameMode != null) {
            mc.gameMode.interact(player, to, InteractionHand.MAIN_HAND);
        }
    }

    private static void tell(GuardPayload.Change change) {
        toldDown = change != GuardPayload.Change.RELEASE;
        PacketDistributor.sendToServer(new GuardPayload(change, AnimClock.ticks()));
    }

    /** Once the combo has moved on. */
    static void update(LocalPlayer player, CombatData data, long now) {
        GuardPress.tick(player, data, now);
        data.guard.update(now, flags(player, now), data.striking(), GuardConfig.guard());
        data.pose.update(now, data.guard.stance(), data.striking(), data.seenKind, screen(player));
    }

    private static Set<ComboFlag> flags(LocalPlayer player, long now) {
        return CombatFacts.readForGuard(player, ClientSorcery.holdingSpell(), now);
    }

    private static GuardPose.Stage screen(LocalPlayer player) {
        return new GuardPose.Stage() {
            @Override
            public void play(String clip) {
                PlayerAnimations.play(player.getId(), clip, false);
            }

            @Override
            public void stop(String clip) {
                PlayerAnimations.stop(player.getId(), clip);
            }
        };
    }

    /** After the dash has read the direction, and before the step on the ground is worked out. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        Input input = event.getInput();
        if (AnimClock.ticks() < heldUntil) {
            input.leftImpulse *= HELD_IMPULSE;
            input.forwardImpulse *= HELD_IMPULSE;
            player.setSprinting(false);
        } else if (CombatAttachments.data(player).guard.stance()) {
            input.forwardImpulse = Math.min(input.forwardImpulse, WALKING_IMPULSE);
            player.setSprinting(false);
        }
    }

    /**
     * With the new core, once per tick before the clicks are looked at: the hands are free, and the server is told right
     * before what they do with it. Told as soon as the news comes, the answer could get there a tick before the strike.
     */
    static void hearParries(LocalPlayer player, CombatData data, long now) {
        for (News news : parries) {
            ParrySight.heard(player, data, news.parry.by(), now);
            UnheardParries.frees(now, news.parry.seq(), news.begun, data.combo);
            PacketDistributor.sendToServer(new ParryHeardPayload(news.parry.parry()));
        }
        parries.clear();
    }

    /** Network handler. Runs on the main thread, on a client only. */
    public static void onOutcome(GuardOutcomePayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        CombatData data = CombatAttachments.data(player);
        long now = AnimClock.ticks();
        GuardPose.Stage screen = screen(player);
        if (payload.outcome() != GuardOutcomePayload.Outcome.PARRIED) {
            hearParries(player, data, now); // In the order in which they happened.
        }
        if (payload.outcome() == GuardOutcomePayload.Outcome.BLOCKED || payload.outcome() == GuardOutcomePayload.Outcome.BROKEN) {
            data.parryGuess.wrong();
        }
        switch (payload.outcome()) {
            case BLOCKED -> data.pose.moment(now, GuardPose.Moment.BLOCK, data.seenKind, screen);
            case PARRIED -> {
                data.defended(now, payload.by());
                data.guard.markParried();
                // News that come late find them striking already, and the strike is what is seen.
                if (!ServerConfig.newCore() || !data.combo.active()) {
                    data.pose.moment(now, GuardPose.Moment.PARRY, data.seenKind, screen);
                }
                if (ServerConfig.newCore()) {
                    parries.add(new News(payload, data.strikesBegun.last()));
                    Impact.landed(ImpactKind.PARRY, player.level().getEntity(payload.by()));
                }
            }
            case DODGED -> data.defended(now, payload.by());
            case STEPPED -> {
                data.defended(now, payload.by());
                MobilityAttachments.state(player).steppedPerfectly();
                data.feet.steppedPerfectly();
            }
            case BROKEN -> {
                data.guard.shatterFor(now, payload.ticks());
                data.pose.forget(screen);
                PlayerAnimations.play(player.getId(), CombatClips.REELING, false);
            }
            case BOUNCED -> {
                ClientForms.thrownBack(data, now, payload.ticks(), payload.seq());
                PlayerAnimations.play(player.getId(), CombatClips.BOUNCE, false);
            }
            case CUT -> {
                ClientForms.thrownBack(data, now, payload.ticks(), payload.seq());
                data.guard.breakFor(now, payload.ticks());
                heldUntil = now + payload.ticks();
                data.pose.forget(screen);
                PlayerAnimations.play(player.getId(), CombatClips.REELING, false);
            }
        }
    }

    /** Static state must not leak into the next world. */
    static void forget() {
        claimed = false;
        pendingPress = false;
        waited = 0;
        tap.forget();
        useWasDown = false;
        wasBusy = false;
        toldDown = false;
        heldUntil = 0;
        parries.clear();
    }
}
