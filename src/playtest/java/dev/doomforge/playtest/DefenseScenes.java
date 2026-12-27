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
import dev.doomforge.sorcery.server.SpellEffects;
import java.util.List;
import net.minecraft.client.particle.DustParticle;
import net.minecraft.client.particle.FlyTowardsPositionParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Which defence answers a hit when several are up. */
final class DefenseScenes {
    private final Playtest t;
    private Mob front;
    private Mob back;
    private boolean hurt;
    private double widest;
    private double widestSpark;
    private int sparksLeft;

    DefenseScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return List.of(order(), aegisBlow(), aegisView());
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

    /** Many at once, because where each speck goes is up to chance: none may cover the view of whoever holds the aegis. */
    private Scene aegisView() {
        Scene s = new Scene("aegis-view").at(-10, () -> widest = widestSpark = sparksLeft = 0).at(0, () -> t.server(p -> {
            Vec3 look = p.getLookAngle();
            for (int i = 0; i < 40; i++) {
                SpellEffects.aegisArc(p.serverLevel(), p, new Vec(look.x, look.y, look.z), ServerConfig.sorcery().aegisConeDegrees());
            }
            return null;
        })).at(40, () -> t.server(p -> {
            for (int i = 0; i < 20; i++) {
                SpellEffects.aegisBlockSignal(p, p.getEyePosition().add(p.getLookAngle()));
            }
            return null;
        }));
        for (int tick = 1; tick <= 70; tick++) {
            s.at(tick, this::measureSpecks);
        }
        return s.shots(t, 2, 8, 20, 42, 45, 50, 58).at(71, () -> {
            t.check("no glyph covers the view", widest > 0 && widest < 0.1, widest);
            t.check("nor does a spark of what it stops", widestSpark > 0 && widestSpark < 0.08, widestSpark);
            t.check("and they are gone soon", sparksLeft == 0, sparksLeft);
        });
    }

    /** How wide they look: half their size over how far they are from the eyes. */
    private void measureSpecks() {
        Vec3 eyes = t.mc.gameRenderer.getMainCamera().getPosition();
        sparksLeft = 0;
        t.mc.particleEngine.iterateParticles(particle -> {
            if (!(particle instanceof SingleQuadParticle quad)) {
                return;
            }
            double wide = quad.getQuadSize(1) / particle.getPos().distanceTo(eyes);
            if (particle instanceof FlyTowardsPositionParticle) {
                widest = Math.max(widest, wide);
            } else if (particle.getClass() == DustParticle.class) {
                widestSpark = Math.max(widestSpark, wide);
                sparksLeft++;
            }
        });
    }
}
