package dev.doomforge.playtest;

import dev.doomforge.combat.DamageTags;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.server.DefenseListener;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorcerySounds;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Vec;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/** Which defence answers a hit when several are up. */
final class DefenseScenes {
    private final Playtest t;
    private Mob front;
    private Mob back;
    private boolean hurt;

    DefenseScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return List.of(order(), aegisBlow());
    }

    private Scene order() {
        return new Scene("defense-order").at(-10, () -> {
            front = t.spawn(EntityType.HUSK, 2, 0, false);
            back = t.spawn(EntityType.HUSK, -2, 0, false);
        }).at(0, () -> {
            expect("farness goes before everything", true, true, true, () -> front, Defense.FARNESS);
            expect("the aegis goes before the dash", false, true, true, () -> front, Defense.AEGIS);
            expect("the dash covers the back", false, true, true, () -> back, Defense.DASH);
            expect("the aegis alone does not", false, true, false, () -> back, Defense.NONE);
            t.check("a monster has no defences yet", t.server(p ->
                    DefenseListener.choose(front, p.damageSources().playerAttack(p))) == Defense.NONE, "");
            t.check("the damage tags are loaded", t.server(p -> {
                var types = p.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
                return types.getTag(DamageTags.BYPASS_DODGE).isPresent() && types.getTag(DamageTags.UNBLOCKABLE).isPresent();
            }), "");
        });
    }

    /** All in one go on the server, so that no tick changes what is up. */
    private void expect(String what, boolean farness, boolean aegis, boolean dash, java.util.function.Supplier<Mob> from,
            Defense expected) {
        String got = t.server(p -> {
            set(p, farness, aegis, dash);
            DamageSource blow = p.damageSources().mobAttack(from.get());
            Defense chosen = DefenseListener.choose(p, blow);
            boolean landed = p.hurt(blow, 4);
            set(p, false, false, false);
            return chosen + " " + landed;
        });
        t.check(what, got.equals(expected + " " + (expected == Defense.NONE)), got);
    }

    private static void set(ServerPlayer p, boolean farness, boolean aegis, boolean dash) {
        SorceryState state = SorceryState.full(ServerConfig.sorcery());
        if (farness) {
            state.raiseFarness();
        }
        if (aegis) {
            state.startAegis(new Vec(0, 0, 1), ServerConfig.sorcery());
        }
        p.setData(SorceryAttachments.STATE, state);
        p.setData(SorceryAttachments.FARNESS, farness);
        p.removeData(MobilityAttachments.STATE);
        if (dash) {
            MobilityAttachments.state(p).record(MobilityMove.DASH, p.level().getGameTime(), ServerConfig.tuning(), true);
        }
    }

    /** A blow, not an arrow: arrows are turned away before they do damage and show the signal by another way. */
    private Scene aegisBlow() {
        return new Scene("aegis-blow").at(-10, () -> {
            t.orbit(70, 10, 4);
            front = t.spawn(EntityType.HUSK, 2, 0, false);
        }).at(0, () -> t.tap(SorceryKeys.AEGIS)).at(4, () -> hurt = t.server(p -> front.doHurtTarget(p)))
                .shots(t, 3, 5, 6, 7, 9).at(10, () -> t.check("a blow from the front does nothing",
                        !hurt && t.health(t.server(p -> p)) == 20, hurt + " " + t.server(p -> p.getHealth())))
                .at(10, () -> t.check("and the shield is heard to stop it", t.heard(SorcerySounds.AEGIS_BLOCK), ""));
    }
}
