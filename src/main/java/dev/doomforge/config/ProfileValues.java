package dev.doomforge.config;

import dev.doomforge.combat.core.WeaponProfile;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The config entries of one kind of weapon, in the combat section. */
record ProfileValues(ModConfigSpec.DoubleValue time, ModConfigSpec.DoubleValue damage,
                     ModConfigSpec.DoubleValue knockback, ModConfigSpec.DoubleValue reach,
                     ModConfigSpec.DoubleValue arc) {
    /** {@code name} starts the keys ("heavy"); {@code tag} is the item tag of those weapons. */
    static ProfileValues define(ModConfigSpec.Builder b, String name, String tag, WeaponProfile d) {
        return new ProfileValues(
                b.comment("Weapons tagged " + tag + ": ticks of each hit, times this.")
                        .defineInRange(name + "Time", d.time(), 0.25, 4.0),
                b.comment("Same weapons: damage of each hit, times this.")
                        .defineInRange(name + "Damage", d.damage(), 0.0, 10.0),
                b.comment("Same weapons: knockback of each hit, times this.")
                        .defineInRange(name + "Knockback", d.knockback(), 0.0, 10.0),
                b.comment("Same weapons: blocks added to the reach. Negative shortens it.")
                        .defineInRange(name + "Reach", d.reach(), -2.0, 4.0),
                b.comment("Same weapons: width of the arc of each hit, times this.")
                        .defineInRange(name + "Arc", d.arc(), 0.0, 4.0));
    }

    WeaponProfile read() {
        return new WeaponProfile(time.get(), damage.get(), knockback.get(), reach.get(), arc.get());
    }
}
