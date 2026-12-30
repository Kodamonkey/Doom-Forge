package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.Forms;
import dev.doomforge.combat.client.ClientCombat;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.combat.core.twinblades.SecondEdge;
import dev.doomforge.combat.net.ComboPressPayload;
import dev.doomforge.combat.net.ComboRejectedPayload;
import dev.doomforge.combat.net.FormPayload;
import dev.doomforge.combat.net.GuardPayload;
import dev.doomforge.combat.server.ServerCombat;
import dev.doomforge.combat.server.ServerForms;
import dev.doomforge.combat.server.ServerGuard;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.server.ServerMobility;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import dev.doomforge.sorcery.server.ServerSorcery;
import dev.doomforge.stamina.Stamina;
import dev.doomforge.twinblades.WindCut;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/** What the review of the twin blades branch found broken: each scene failed before its fix. */
final class TwinBladesFaultScenes {
    /** No press of the player gets this far. */
    private static final int FORGED = 9000;

    private final Playtest t;
    private final Options keys;
    private final TwinBladesScenes forms;
    private final List<LivingEntity> pushed = new ArrayList<>();
    private final Consumer<LivingKnockBackEvent> pushes = event -> pushed.add(event.getEntity());
    private Mob foe;

    TwinBladesFaultScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
        forms = new TwinBladesScenes(t);
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        for (boolean core : new boolean[] {false, true}) {
            all.addAll(List.of(
                    breaks("slot", core, 5, () -> t.player().getInventory().selected = 1),
                    spellInCrossing(core), earlySpell(core),
                    stopsInCrossing("swap", core, () -> t.player().getInventory().selected = 3),
                    stopsInCrossing("refused", core, () -> ClientCombat.onRejected(new ComboRejectedPayload(forms.mine().form.seq()))),
                    formAndHit(core), combatOff(core), stormWithKnockback(core), chainWithKnockback(core), busyGolem(core)));
            all.addAll(List.of(heldInCrossing(core), earlyCharge(core, Spell.CONVERGENCE), oneBehind("husk", core, EntityType.HUSK),
                    oneBehind("golem", core, EntityType.IRON_GOLEM)));
        }
        all.add(earlyCharge(false, Spell.BOLT)); // With the new core it does not take the hands.
        all.add(screenInCrossing());
        all.add(villagerBefore());
        all.add(friendBefore());
        all.add(throwerGone());
        all.add(formLetGo());
        all.add(dashClaimed());
        all.add(breaks("offhand", false, 5, () -> t.tap(keys.keySwapOffhand)));
        all.add(breaks("empty", false, 5, () -> t.player().getInventory().selected = 2));
        all.add(breaks("held", false, 5, () -> { }));
        return Scene.tagged("core", "c0", all);
    }

    private static ItemStack worn() {
        ItemStack daggers = new ItemStack(GearItems.VESPERITE_DAGGERS.get());
        daggers.setDamageValue(daggers.getMaxDamage() - 1);
        return daggers;
    }

    private boolean flying() {
        return t.server(p -> !p.serverLevel().getEntitiesOfClass(WindCut.class, p.getBoundingBox().inflate(40)).isEmpty());
    }

    /** The daggers have one use left, and it is the cut of air that spends it, with something else in the hand by then. */
    private Scene breaks(String name, boolean core, int diamonds, Runnable changes) {
        return forms.scene("wind-breaks-" + name, core, Ability.DOUBLE_EDGE, Ability.WIND_BLADE).at(-10, () -> {
            t.pitch = 0;
            foe = forms.husk(9, 0);
            t.give(0, worn());
            t.give(1, new ItemStack(Items.DIAMOND, diamonds));
            forms.on(p -> p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.EMERALD, diamonds)));
        }).at(0, () -> t.press(keys.keyUse)).at(4, () -> t.tap(keys.keyAttack))
                .until(8, "the cut leaves", 20, this::flying).at(8, changes).at(10, () -> t.shot("changed"))
                .until(12, "the cut is over", 40, () -> !flying()).at(18, () -> {
                    t.shot("after");
                    t.check("it cut", t.server(p -> foe.getHealth()) < foe.getMaxHealth(), t.server(p -> foe.getHealth()));
                    t.check("and they are heard to break", t.heard(SoundEvents.ITEM_BREAK), "");
                    for (boolean own : new boolean[] {false, true}) {
                        String side = own ? ", as the player sees it" : "";
                        t.check("the daggers are spent" + side, count(own, GearItems.VESPERITE_DAGGERS.get()) == 0,
                                count(own, GearItems.VESPERITE_DAGGERS.get()));
                        t.check("the diamonds are still there" + side, count(own, Items.DIAMOND) == diamonds, count(own, Items.DIAMOND));
                        t.check("and the emeralds" + side, count(own, Items.EMERALD) == diamonds, count(own, Items.EMERALD));
                    }
                    t.release(keys.keyUse);
                });
    }

    private int count(boolean own, Item item) {
        return own ? t.player().getInventory().countItem(item) : t.server(p -> p.getInventory().countItem(item));
    }

    /** Parries somebody four blocks away and goes through them. */
    private Scene crossing(String name, boolean core) {
        List<Ability> known = new ArrayList<>(List.of(TwinBladesScenes.ALL));
        known.addAll(List.of(Ability.REPULSION, Ability.BOLT, Ability.CONVERGENCE));
        return forms.scene("crossing-" + name, core, known.toArray(Ability[]::new)).at(-10, () -> foe = forms.husk(4, 0)).at(-9, () ->
                t.film(new Vec3(t.x + 7, t.y + 3, t.z + 3), new Vec3(t.x, t.y + 1, t.z + 3))).at(-2, () -> t.press(keys.keyUse))
                .at(0, () -> forms.on(p -> {
                    p.invulnerableTime = 0;
                    foe.doHurtTarget(p);
                })).at(5, () -> {
                    t.holdLook = false;
                    t.tap(keys.keyAttack);
                }).at(7, () -> t.check("the counter begins", forms.form() == Form.COUNTER_EDGE && forms.serverActive(), forms.form()))
                .shots(t, 6, 7, 8, 9, 10, 11, 12, 14, 16, 18);
    }

    /** A screen that opens while the player crosses gives up the bolt that they were holding, as it does at any time. */
    private Scene screenInCrossing() {
        float[] essence = new float[1];
        return crossing("screen", true).at(2, () -> t.press(SorceryKeys.BOLT)).at(7, () -> {
            t.check("the bolt is held", t.server(p -> SorceryAttachments.charge(p).spell()) == Spell.BOLT, "");
            essence[0] = t.essence();
            t.mc.setScreen(new InventoryScreen(t.player()));
        }).at(8, () -> {
            t.release(SorceryKeys.BOLT);
            t.mc.setScreen(null);
        }).at(20, () -> {
            t.check("no bolt goes out by itself", t.server(p -> SorceryAttachments.state(p).castCount()) == 0 && t.essence() >= essence[0],
                    essence[0] + " and then " + t.essence());
            t.check("the cut lands", t.server(p -> foe.getHealth() < foe.getMaxHealth()), "");
            t.release(keys.keyUse);
        });
    }

    /** A spell asked for while the player crosses waits for the blow, and then goes out. */
    private Scene spellInCrossing(boolean core) {
        float[] essence = new float[1];
        return crossing("spell", core).at(7, () -> {
            essence[0] = t.essence();
            t.tap(SorceryKeys.REPULSION);
        }).at(8, () -> t.check("the crossing goes on", forms.form() == Form.COUNTER_EDGE && t.essence() == essence[0], forms.form()))
                .at(20, () -> {
                    float took = t.server(p -> foe.getMaxHealth() - foe.getHealth());
                    float blow = 1.8F * t.server(p -> (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    t.check("the cut lands", took >= blow - 0.05F, took + " of " + blow);
                    t.check("on the other side", t.player().getZ() > foe.getZ() + 0.8, t.player().position());
                    t.check("the spell went out", t.server(p -> SorceryAttachments.state(p).castCount()) == 1
                            && t.essence() < essence[0], t.essence());
                    t.check("nothing is left", forms.form() == null && !forms.serverActive(), forms.form());
                    t.release(keys.keyUse);
                });
    }

    /** The server may hear of that spell a little before its own side of the crossing is over: the blow lands all the same. */
    private Scene earlySpell(boolean core) {
        return crossing("early-spell", core).at(7, () -> forms.on(p -> {
            t.check("the server is still crossing", CombatAttachments.data(p).form.crosses(p.level().getGameTime()), "");
            ServerSorcery.cast(p, Spell.REPULSION, 0, new Vec(0, 0, 1));
        })).at(9, () -> t.check("the spell ends it there", !forms.serverActive(), "")).at(20, () -> {
            forms.lost("but the cut has landed", foe, 1.8F + t.server(p -> ServerConfig.sorcery().repulsionDamage()
                    / (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE)));
            t.release(keys.keyUse);
        });
    }

    /** One that is held begins after the blow. */
    private Scene heldInCrossing(boolean core) {
        return crossing("held", core).at(7, () -> t.press(SorceryKeys.CONVERGENCE)).at(8, () -> t.check("the crossing goes on",
                forms.form() == Form.COUNTER_EDGE && charging() == null, charging())).at(16, () -> {
                    forms.lost("the cut lands", foe, 1.8F);
                    t.check("on the other side", t.player().getZ() > foe.getZ() + 0.8, t.player().position());
                    t.check("the spell is in the hand", charging() == Spell.CONVERGENCE, charging());
                    t.check("and the form is over", forms.form() == null && !forms.serverActive(), forms.form());
                    t.release(SorceryKeys.CONVERGENCE);
                    t.release(keys.keyUse);
                });
    }

    private Spell charging() {
        return t.server(p -> SorceryAttachments.charge(p).spell());
    }

    /** The same a little early: a spell held takes the hands without having gone out. */
    private Scene earlyCharge(boolean core, Spell spell) {
        return crossing("early-" + spell.name().toLowerCase(Locale.ROOT), core).at(7, () -> forms.on(p -> {
            t.check("the server is still crossing", CombatAttachments.data(p).form.crosses(p.level().getGameTime()), "");
            ServerSorcery.onRequest(p, new SorceryRequestPayload(SorceryAction.START_CHARGE, spell, 0, 0, 0, 0));
        })).at(9, () -> t.check("the spell ends it there", !forms.serverActive() && charging() == spell, charging())).at(20, () -> {
            forms.lost("but the cut has landed", foe, 1.8F);
            forms.on(p -> ServerSorcery.onRequest(p, new SorceryRequestPayload(SorceryAction.CANCEL_CHARGE, spell, 0, 0, 0, 0)));
            t.release(keys.keyUse);
        });
    }

    /** Something ends it half way: the player stays there, and does not slide on at the speed of the crossing. */
    private Scene stopsInCrossing(String name, boolean core, Runnable happens) {
        Vec3[] stopped = new Vec3[1];
        float[] looked = new float[1];
        return crossing(name, core).at(4, () -> looked[0] = t.player().getYRot()).at(7, happens).during(8, 24, () -> {
            if (stopped[0] == null && forms.form() == null) {
                stopped[0] = t.player().position();
            }
        }).at(25, () -> {
            t.check("it ends", stopped[0] != null, forms.form());
            double slid = stopped[0] == null ? -1 : t.player().position().subtract(stopped[0]).horizontalDistance();
            t.check("and the player stays there", slid >= 0 && slid < 0.2, slid);
            t.check("before the enemy", t.player().getZ() < foe.getZ(), t.player().getZ());
            float away = Mth.wrapDegrees(t.player().getYRot() - looked[0]);
            t.check("whom they still look at", Math.abs(away) < 1, away);
            t.release(keys.keyUse);
        });
    }

    /** Whoever threw it leaves the world while it flies: it goes on, and hurts nobody. */
    private Scene throwerGone() {
        Mob[] villager = new Mob[1];
        return forms.scene("wind-orphan", true, TwinBladesScenes.ALL).at(-10, () -> {
            t.orbit(90, 15, 9);
            villager[0] = t.spawn(EntityType.VILLAGER, 6, 0, false);
        }).at(0, () -> forms.on(p -> {
            FakePlayer thrower = forms.joins(p, 1.5);
            thrower.moveTo(t.x, t.y, t.z + 1.5, 0, 0);
            thrower.setYHeadRot(0);
            WindCut.launch(thrower, new ServerForms.Edge(new ItemStack(GearItems.VESPERITE_DAGGERS.get()), 6, 0, 0, p.level().getGameTime()));
            TwinBladesScenes.leaves(p, thrower);
        })).at(1, () -> t.check("it is on its way", flying(), "")).shots(t, 1, 3, 5, 7).at(14, () -> {
            float health = t.server(p -> villager[0].getHealth());
            t.check("it hurts nobody that its thrower could not", health == villager[0].getMaxHealth(), health);
            t.check("and it is over", !flying(), "");
        });
    }

    /** All in one tick of the server, with a hit in progress: a form, and the guard that cut it on the player's side. */
    private Scene formLetGo() {
        boolean[] began = new boolean[1];
        return forms.scene("let-go", true, TwinBladesScenes.ALL).at(-10, () -> foe = forms.husk(2, 0)).at(0, () -> t.tap(keys.keyAttack))
                .until(1, "a hit near its end", 20, () -> t.server(p -> {
                    CombatData data = CombatAttachments.data(p);
                    if (!data.combo.active() || p.level().getGameTime() - data.combo.hitStart() != data.combo.hit().durationTicks() - 1) {
                        return false;
                    }
                    ServerGuard.onButton(p, new GuardPayload(GuardPayload.Change.HOLD, 0));
                    ServerForms.onPress(p, new FormPayload(FORGED, Form.STEEL_CROSS));
                    t.check("it waits for the hit", data.asked != null, "");
                    ServerGuard.onButton(p, new GuardPayload(GuardPayload.Change.RELEASE, 0));
                    ServerGuard.onButton(p, new GuardPayload(GuardPayload.Change.PRESS, 0));
                    return true;
                })).during(1, 20, () -> began[0] |= forms.serverActive())
                .at(21, () -> t.check("it never comes out under that guard", !began[0], began[0]));
    }

    /** What only a client that lies can send: a dash right behind the counter, to have its blow before its time. */
    private Scene dashClaimed() {
        long[] at = {-1, -1};
        float[] had = new float[1];
        return forms.scene("dash-claimed", true, TwinBladesScenes.ALL).at(-10, () -> foe = forms.husk(2, 0)).at(-2, () -> t.press(keys.keyUse))
                .at(0, () -> forms.on(p -> {
                    p.invulnerableTime = 0;
                    foe.doHurtTarget(p);
                })).at(3, () -> forms.on(p -> {
                    had[0] = foe.getHealth();
                    at[0] = p.level().getGameTime();
                    ServerForms.onPress(p, new FormPayload(FORGED, Form.COUNTER_EDGE));
                    t.check("the counter begins", CombatAttachments.data(p).form.active(), "");
                    ServerMobility.request(p, MobilityMove.DASH, new Dir(0, -1), MobilityAttachments.state(p).flight());
                    t.check("the dash takes its place", !CombatAttachments.data(p).form.active(), "");
                    t.check("and does not bring its blow forward", foe.getHealth() == had[0], had[0] - foe.getHealth());
                })).during(4, 16, () -> forms.on(p -> {
                    if (at[1] < 0 && foe.getHealth() < had[0]) {
                        at[1] = p.level().getGameTime();
                    }
                })).at(17, () -> {
                    t.check("it lands in its own time", at[1] - at[0] >= 4 && at[1] - at[0] <= 7, at[1] - at[0]);
                    t.release(keys.keyUse);
                });
    }

    /** What only a client that lies can send: a hit and a form, asked for while something keeps both waiting. */
    private Scene formAndHit(boolean core) {
        boolean[] both = new boolean[1];
        return forms.scene("and-hit", core, TwinBladesScenes.ALL).at(-10, () -> foe = forms.husk(2, 0)).at(0, () -> t.press(keys.keyUse))
                .at(6, () -> forms.on(p -> {
                    CombatAttachments.data(p).combo.interrupt(p.level().getGameTime(), 3);
                    ServerCombat.onPress(p, new ComboPressPayload(FORGED, true));
                    ServerForms.onPress(p, new FormPayload(FORGED + 1, Form.STEEL_CROSS));
                })).during(6, 34, () -> forms.on(p -> {
                    CombatData data = CombatAttachments.data(p);
                    both[0] |= data.form.active() && data.combo.active();
                })).at(35, () -> {
                    t.check("never both at once", !both[0], both[0]);
                    float share = t.server(p -> foe.getMaxHealth() - foe.getHealth());
                    t.check("one of them comes out", share > 0, share);
                    t.release(keys.keyUse);
                });
    }

    /** The setting is turned off half way through a storm. */
    private Scene combatOff(boolean core) {
        float[] had = new float[1];
        return forms.scene("combat-off", core, TwinBladesScenes.ALL).at(-10, () -> {
            foe = forms.husk(2, 0);
            forms.charge();
        }).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(9, () -> {
            t.check("a storm in progress", forms.form() == Form.EDGE_STORM && forms.serverActive(), forms.form());
            ArenaSettings.combat(false);
        }).at(12, () -> {
            t.check("it ends on both sides", forms.form() == null && !forms.serverActive(), forms.form());
            had[0] = t.server(p -> foe.getHealth());
        }).at(24, () -> {
            t.check("and cuts nobody else", t.server(p -> foe.getHealth()) == had[0], t.server(p -> foe.getHealth()) - had[0]);
            forms.on(p -> {
                CombatAttachments.data(p).guard.hold(true);
                ServerForms.onPress(p, new FormPayload(FORGED, Form.STEEL_CROSS));
            });
        }).at(26, () -> {
            t.check("nor does one begin for a client that lies", !forms.serverActive(), "");
            ArenaSettings.combat(true);
            t.release(keys.keyUse);
        });
    }

    private void knocking() {
        forms.on(p -> p.getMainHandItem().enchant(p.registryAccess().holderOrThrow(Enchantments.KNOCKBACK), 2));
        pushed.clear();
        NeoForge.EVENT_BUS.addListener(LivingKnockBackEvent.class, pushes);
    }

    private void pushed(int times) {
        NeoForge.EVENT_BUS.unregister(pushes);
        t.check("pushed " + times + " times", pushed.stream().filter(one -> one == foe).count() == times, pushed.size());
    }

    /** Against somebody who can be pushed, or the test would say nothing. */
    private Scene stormWithKnockback(boolean core) {
        return forms.scene("storm-knockback", core, TwinBladesScenes.ALL).at(-10, () -> {
            foe = t.spawn(EntityType.HUSK, 2, 0, true);
            forms.on(p -> {
                foe.goalSelector.removeAllGoals(g -> true);
                foe.targetSelector.removeAllGoals(g -> true);
                TwinBladesScenes.stout(foe);
            });
            knocking();
            forms.charge();
        }).at(-9, () -> t.orbit(90, 8, 5)).at(0, () -> t.press(keys.keyUse)).at(4, () -> t.tap(keys.keyAttack))
                .shots(t, 6, 9, 12, 15, 18, 21, 24, 27, 30, 33, 36, 38, 40, 42).at(48, () -> {
                    forms.lost("every cut reaches", foe, FormSpec.of(Form.EDGE_STORM).damage());
                    pushed(1);
                    t.release(keys.keyUse);
                });
    }

    private Scene chainWithKnockback(boolean core) {
        return forms.scene("chain-knockback", core, Ability.DOUBLE_EDGE).at(-10, () -> {
            foe = forms.husk(2, 0);
            knocking();
        }).at(0, () -> t.tap(keys.keyAttack)).at(3, () -> t.tap(keys.keyAttack)).at(8, () -> t.tap(keys.keyAttack)).at(30, () -> {
            var tuning = t.server(p -> CombatWeapons.tuning(p));
            float sum = (float) tuning.hits().stream().mapToDouble(h -> h.damageFraction()).sum();
            forms.lost("the three hits and the other blade", foe, sum * (1 + SecondEdge.SHARE));
            pushed(3);
        });
    }

    /** A golem busy with somebody else, to a side: the player sees somebody who fights, and the cross comes out. */
    private Scene busyGolem(boolean core) {
        return forms.scene("busy-golem", core, TwinBladesScenes.ALL).at(-10, () -> {
            foe = t.spawn(EntityType.IRON_GOLEM, 2.6, 1.6, false);
            forms.on(p -> foe.setAggressive(true));
        }).at(-9, () -> t.orbit(150, 8, 4)).at(0, () -> t.press(keys.keyUse)).at(4, () -> t.tap(keys.keyAttack)).shots(t, 6, 8, 10, 12)
                .at(7, () -> t.check("the cross comes out on both sides", forms.form() == Form.STEEL_CROSS && forms.serverActive(),
                        forms.form() + " " + forms.serverActive()))
                .at(24, () -> {
                    float health = t.server(p -> foe.getHealth());
                    t.check("and does not touch the golem", health == foe.getMaxHealth(), health);
                    t.check("paid once", t.stamina() < t.server(p -> Stamina.tuning(p).max()), t.stamina());
                    t.release(keys.keyUse);
                });
    }

    /** The cross, with somebody else just out of the reach of the look of the player, and within that of the server. */
    private Scene crossBefore(String name, boolean core, Runnable around) {
        return forms.scene("cross-before-" + name, core, TwinBladesScenes.ALL).at(-10, around).at(-9, () -> t.orbit(150, 25, 6))
                .at(0, () -> t.press(keys.keyUse)).at(4, () -> t.tap(keys.keyAttack)).shots(t, 6, 8, 10, 12)
                .at(7, () -> t.check("the cross comes out on both sides", forms.form() == Form.STEEL_CROSS && forms.serverActive(),
                        forms.form() + " " + forms.serverActive()))
                .at(24, () -> {
                    t.check("paid for", t.stamina() < t.server(p -> Stamina.tuning(p).max()), t.stamina());
                    t.release(keys.keyUse);
                });
    }

    private Mob far(EntityType<? extends Mob> type, double ahead, double left) {
        Mob mob = t.spawn(type, ahead, left, false);
        forms.on(p -> {
            TwinBladesScenes.stout(mob);
            mob.setAggressive(true);
            double away = Forms.away(p, mob);
            t.check("the far one is between both reaches", away > 4 && away < 4.5, away);
        });
        return mob;
    }

    private Scene oneBehind(String name, boolean core, EntityType<? extends Mob> type) {
        Mob[] behind = new Mob[1];
        return crossBefore(name, core, () -> {
            foe = forms.husk(2.9, 1.05);
            behind[0] = far(type, 4.2 + type.getWidth() / 2, 0);
        }).at(22, () -> {
            forms.lost("it cuts the near one", foe, 1.6F);
            forms.lost("and not the far one", behind[0], 0);
        });
    }

    /** Whoever is aimed at counts while nobody else does: the server sees one more who does. */
    private Scene villagerBefore() {
        return crossBefore("villager", false, () -> {
            t.spawn(EntityType.VILLAGER, 3.1, 0.45, false);
            far(EntityType.HUSK, 4.5, -1.1);
        });
    }

    /** Only the server knows that this one may not be harmed. */
    private Scene friendBefore() {
        FakePlayer[] friend = new FakePlayer[1];
        boolean[] before = new boolean[1];
        return crossBefore("friend", false, () -> {
            forms.on(p -> {
                before[0] = p.server.isPvpAllowed();
                p.server.setPvpAllowed(false);
                friend[0] = forms.joins(p, 2.4);
            });
            foe = far(EntityType.HUSK, 4.5, 0);
        }).at(26, () -> forms.on(p -> {
            t.check("and does not touch the friend", friend[0].getHealth() == friend[0].getMaxHealth(), friend[0].getHealth());
            TwinBladesScenes.leaves(p, friend[0]);
            p.server.setPvpAllowed(before[0]);
        }));
    }
}
