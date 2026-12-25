package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.RivalConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.rival.core.Hit;
import dev.doomforge.rival.core.KnightMind;
import dev.doomforge.rival.core.Stance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** The post of the arena: it stands there, never falls, and says over the hotbar what each blow was worth. */
final class ArenaPost extends Sparring {
    /** No single blow of the arena takes this much. */
    private static final double HEALTH = 1000;
    /** Blows further apart than this are not counted from one another. */
    private static final int IN_A_ROW = 60;

    private final Scales scales = new Scales();
    private long lastContact = Long.MIN_VALUE / 2;
    /** The hit of the combo that touched it last: when it began and when it would have been over. */
    private long hitStart = Long.MIN_VALUE / 2;
    private long hitEnd = Long.MIN_VALUE / 2;

    ArenaPost(Level level) {
        super(level);
        setNoAi(true);
        setSilent(true);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        setHealth(getMaxHealth());
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            setHealth(getMaxHealth());
        }
    }

    @Override
    public BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit) {
        long now = level().getGameTime();
        boolean onBeat = kind == BlowKind.COMBO && onBeat(attacker);
        boolean inARow = now - lastContact <= IN_A_ROW;
        MutableComponent reading = Component.literal(inARow ? now - lastContact + " ticks" : "primer golpe");
        if (onBeat) {
            reading.append(Component.literal(" · A COMPÁS").withStyle(ChatFormatting.GREEN));
        }
        reading.append(" · postura " + Math.round(scales.weigh(new Hit(kind, weapon, hit, true, 0))));
        attacker.displayClientMessage(reading, true);
        lastContact = now;
        return super.onBlow(attacker, kind, weapon, hit);
    }

    /** It began before the last one was over, and no dash had cut that one short. */
    private boolean onBeat(ServerPlayer attacker) {
        ComboState combo = CombatAttachments.data(attacker).combo;
        boolean early = combo.hitStart() > hitStart && combo.hitStart() < hitEnd;
        boolean dashed = MobilityAttachments.state(attacker).lastDashStart() >= hitStart;
        hitStart = combo.hitStart();
        hitEnd = hitStart + combo.hit().durationTicks();
        return ServerConfig.newCore() && early && !dashed;
    }

    /** A knight with its guard always up: what a blow takes from it is what the blow weighs. */
    private static final class Scales extends KnightMind {
        private Scales() {
            super(RivalConfig.knight(), () -> 0, 0);
        }

        private float weigh(Hit hit) {
            rest(0);
            take(Stance.GUARD, 0, 1);
            answer(hit, 0);
            return (1 - posture()) * tuning().posture().max();
        }
    }
}
