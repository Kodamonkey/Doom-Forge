package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.bestiary.BestiaryEntities;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.rival.GormEntities;
import dev.doomforge.rival.RivalEntities;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** The forms of the twin blades branch against each one that answers blows, still, and against the knight as he fights. */
final class TwinBladesFoeScenes {
    private final Playtest t;
    private final Options keys;
    private final TwinBladesScenes forms;
    private Mob foe;

    TwinBladesFoeScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
        forms = new TwinBladesScenes(t);
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        for (boolean core : new boolean[] {false, true}) {
            all.add(each("knight", RivalEntities.RUNE_KNIGHT, core));
            all.add(each("arcanist", RivalEntities.RENEGADE_ARCANIST, core));
            all.add(each("oren", RivalEntities.OREN, core).tags("jefes"));
            all.add(each("ysra", RivalEntities.YSRA, core).tags("jefes"));
            all.add(each("gorm", GormEntities.GORM, core).tags("jefes"));
            all.add(each("sentinel", BestiaryEntities.SLAG_SENTINEL, core, true));
            all.add(each("stalker", BestiaryEntities.STALKER, core));
            all.add(duel(core));
        }
        return Scene.tagged("enemigos", "c0", all);
    }

    private Scene each(String name, Supplier<? extends EntityType<? extends Mob>> type, boolean core) {
        return each(name, type, core, false);
    }

    /** The four of them, one after the other, on somebody who stands there, with a shield ahead or not. */
    private Scene each(String name, Supplier<? extends EntityType<? extends Mob>> type, boolean core, boolean shield) {
        Scene scene = forms.scene("foe-" + name, core, TwinBladesScenes.ALL).at(-10, () -> {
            foe = t.spawn(type.get(), 0, 0, false);
            stood = 0;
            near();
        });
        four(scene, t, forms, () -> foe, apart -> {
            t.holdLook = true;
            forms.on(p -> {
                p.connection.teleport(t.x, t.y, t.z, 0, 0);
                foe.moveTo(t.x, t.y, t.z + apart + foe.getBbWidth() / 2, 180, 0);
            });
            stood++;
            camera(apart);
        }, 0, shield);
        return scene;
    }

    /** How many of the four forms have begun. */
    private int stood;

    /** Close by the player; from the side and with both in the picture if the enemy is far from them, or so big that it would cover them. */
    private void camera(double apart) {
        double wide = foe.getBbWidth();
        if (apart < 3 && wide < 1.5) {
            t.orbit(110, 12, 5);
            return;
        }
        double middle = (apart + wide) / 2;
        if (stood == 3) { // The counter goes through to their back.
            t.film(new Vec3(t.x - 3.6, t.y + 2.6, t.z + apart + wide + 3), new Vec3(t.x, t.y + 1.3, t.z + apart + wide / 2 + 0.5));
            return;
        }
        t.film(new Vec3(t.x - 4 - wide, t.y + 2.2, t.z + middle), new Vec3(t.x, t.y + 1.3, t.z + middle));
    }

    private void near() {
        forms.on(p -> foe.moveTo(t.x, t.y, t.z + 1.8 + foe.getBbWidth() / 2, 180, 0));
    }

    /**
     * From this tick on: the cross, the storm, the counter and the wind, each one with the blood it draws.
     *
     * @param stands puts both in their places, the enemy so far from the player
     * @param shield only what comes from behind draws any
     */
    static void four(Scene scene, Playtest t, TwinBladesScenes forms, Supplier<? extends LivingEntity> foe, DoubleConsumer stands, int from,
            boolean shield) {
        float[] had = new float[1];
        Options keys = t.mc.options;
        Runnable readies = () -> {
            forms.refill();
            had[0] = t.server(p -> {
                foe.get().setHealth(foe.get().getMaxHealth());
                return foe.get().getHealth();
            });
        };
        scene.at(from, () -> {
            stands.accept(1.8);
            readies.run();
            t.press(keys.keyUse);
        }).at(from + 4, () -> t.tap(keys.keyAttack)).at(from + 6, () -> begins(t, forms, Form.STEEL_CROSS)).at(from + 9, () -> t.shot("cross"))
                .at(from + 11, () -> t.shot("cross2")).at(from + 20, () -> bleeds(t, foe, had, "the cross", shield));
        int storm = from + 24;
        scene.at(storm, () -> {
            stands.accept(1.8);
            readies.run();
            forms.charge();
        }).at(storm + 4, () -> t.tap(keys.keyAttack)).at(storm + 6, () -> begins(t, forms, Form.EDGE_STORM)).at(storm + 16, () -> t.shot("storm"))
                .at(storm + 27, () -> t.shot("storm2")).at(storm + 37, () -> t.shot("storm3")).at(storm + 48, () -> bleeds(t, foe, had, "the storm", shield));
        int counter = storm + 52;
        scene.at(counter, () -> {
            stands.accept(1.8);
            readies.run();
        }).at(counter + 4, () -> {
            int id = foe.get().getId();
            forms.on(p -> CombatAttachments.data(p).defended(p.level().getGameTime(), id));
            forms.mine().defended(AnimClock.ticks(), id);
            t.holdLook = false;
            t.tap(keys.keyAttack);
        }).at(counter + 6, () -> begins(t, forms, Form.COUNTER_EDGE)).at(counter + 7, () -> t.shot("counter")).at(counter + 9, () -> t.shot("counter2"))
                .at(counter + 11, () -> t.shot("counter3")).at(counter + 18, () -> {
                    bleeds(t, foe, had, "the counter", false);
                    Vec3 one = t.server(p -> foe.get().position());
                    double apart = t.player().position().subtract(one).horizontalDistance();
                    double bodies = (t.player().getBbWidth() + foe.get().getBbWidth()) / 2;
                    t.check("it leaves the player out of its body", apart > bodies - 0.05, apart + " of " + bodies);
                });
        int wind = counter + 24;
        scene.at(wind, () -> {
            stands.accept(6);
            readies.run();
        }).at(wind + 5, () -> t.tap(keys.keyAttack)).at(wind + 7, () -> begins(t, forms, Form.WIND_BLADE)).at(wind + 12, () -> t.shot("wind"))
                .at(wind + 14, () -> t.shot("wind2")).at(wind + 26, () -> {
                    bleeds(t, foe, had, "the wind", shield);
                    t.release(keys.keyUse);
                });
    }

    private static void begins(Playtest t, TwinBladesScenes forms, Form form) {
        t.check("it begins on both sides: " + form, forms.form() == form && forms.serverActive(), forms.form());
    }

    private static void bleeds(Playtest t, Supplier<? extends LivingEntity> foe, float[] had, String what, boolean shield) {
        float lost = had[0] - t.server(p -> foe.get().getHealth());
        t.check(what + (shield ? " meets the shield" : " hurts it"), shield ? lost == 0 : lost > 0, lost);
    }

    /** The knight fights and the player answers: a parry, the counter, and the storm once the streak is full. */
    private Scene duel(boolean core) {
        Map<Form, Integer> out = new EnumMap<>(Form.class);
        Map<Form, Float> drew = new EnumMap<>(Form.class);
        List<String> parries = new ArrayList<>();
        Form[] now = new Form[1];
        long[] seen = {-1, 0};
        float[] had = {-1};
        int[] shots = new int[2];
        return forms.scene("duel-knight", core, TwinBladesScenes.ALL).at(-10, () -> {
            out.clear();
            drew.clear();
            parries.clear();
            now[0] = null;
            had[0] = -1;
            shots[0] = 0;
            t.holdLook = false;
        }).at(-9, () -> t.orbit(75, 14, 5.5)).at(0, () -> foe = t.spawn(RivalEntities.RUNE_KNIGHT.get(), 6, 0, true)).during(1, 700, () -> {
            float health = t.server(p -> {
                p.setHealth(p.getMaxHealth());
                p.getFoodData().setFoodLevel(20);
                return foe.getHealth();
            });
            if (health <= 0) {
                t.release(keys.keyUse);
                t.release(keys.keyUp);
                return;
            }
            Form doing = forms.form();
            if (doing != null && doing != now[0]) {
                out.merge(doing, 1, Integer::sum);
                shots[1] = 0;
            }
            if (now[0] != null && had[0] > health) {
                drew.merge(now[0], had[0] - health, Float::sum);
            }
            had[0] = health;
            if (doing != null) {
                now[0] = doing;
                shots[1]++;
                boolean wanted = doing == Form.COUNTER_EDGE ? shots[1] % 2 == 0 : doing == Form.EDGE_STORM && shots[1] % 6 == 2;
                if (wanted && shots[0] < 26) {
                    t.shot((doing == Form.COUNTER_EDGE ? "counter" : "storm") + (shots[0] < 9 ? "0" : "") + ++shots[0]);
                }
                return; // The hands are busy.
            }
            if (!forms.mine().combo.owes(AnimClock.ticks()) && shots[1] > 0) {
                shots[1] = 0;
                now[0] = null;
            }
            Vec3 way = foe.position().subtract(t.player().position());
            t.player().setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
            double away = way.horizontalDistance();
            boolean fresh = AnimClock.ticks() - forms.mine().defendedAt <= 20 && forms.mine().defendedBy == foe.getId();
            int left = t.server(p -> {
                Strikes blows = Strikes.of(foe);
                return blows.busy() && blows.phase() == StrikePhase.WINDUP && blows.blow().parryable() ? blows.blow().windup() - blows.elapsed() : 99;
            });
            if (fresh && seen[0] != forms.mine().defendedAt) {
                seen[0] = forms.mine().defendedAt;
                parries.add("" + AnimClock.ticks());
            }
            if (fresh && forms.mine().guard.held()) {
                t.tap(keys.keyAttack);
            } else if (left <= 3) {
                if (AnimClock.ticks() - seen[1] > 12) {
                    t.release(keys.keyUse);
                    t.press(keys.keyUse);
                    seen[1] = AnimClock.ticks();
                }
            } else if (left == 99 && CombatAttachments.streak(t.player()) >= 3 && away < 3.5) {
                if (!keys.keyUse.isDown()) {
                    t.press(keys.keyUse);
                } else {
                    t.tap(keys.keyAttack);
                }
            } else if (AnimClock.ticks() - seen[1] > 12) {
                t.release(keys.keyUse);
            }
            if (away > 2.6 && left == 99) {
                KeyMapping.set(keys.keyUp.getKey(), true);
            } else {
                t.release(keys.keyUp);
            }
        }).at(702, () -> {
            t.release(keys.keyUse);
            t.release(keys.keyUp);
            t.check("his blows were parried", parries.size() >= 2, parries);
            t.check("after a parry, the counter", out.getOrDefault(Form.COUNTER_EDGE, 0) >= 2, out);
            t.check("and the storm with the streak it left", out.getOrDefault(Form.EDGE_STORM, 0) >= 1, out);
            t.check("the counters draw blood", drew.getOrDefault(Form.COUNTER_EDGE, 0F) > 2, drew);
            t.check("the storms too", drew.getOrDefault(Form.EDGE_STORM, 0F) > 2, drew);
        });
    }
}
