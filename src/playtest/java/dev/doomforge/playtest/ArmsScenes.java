package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.config.PlungeConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.progress.Tempers;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.ArcaneCut;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import dev.doomforge.sorcery.server.ServerSorcery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Plunge, arcane edge and the guardians' weapons. */
final class ArmsScenes {
    private static final float FULL = 200;
    private static final float IRON = 6;

    private final Playtest t;
    private final Options keys;
    private final List<Mob> mobs = new ArrayList<>();
    private Sparring a;
    private Sparring b;
    private Sparring c;
    private int count;
    private int landed;
    private float before;
    private float most;
    private boolean seen;
    private Vec3 from;
    private FakePlayer other;
    private Mob plain;

    ArmsScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        return Scene.tagged("core", "c0", List.of(plungeFirstPerson(), plungeSeen("plunge-side", 90, 4, GearItems.VESPERITE_GREATSWORD),
                plungeSeen("plunge-front", 150, 8, Items.IRON_SWORD), plungeSeen("plunge-daggers", 40, 8, GearItems.VESPERITE_DAGGERS),
                plungeShoulder(), plungeHeight("plunge-low", 3.6), plungeHeight("plunge-high", 40), plungeAround(), plungeBlocked(),
                plungeNot(), plungeUnknown(), plungeWings(), plungeGetsUp(), plungeWater(),
                edgeFirstPerson(), edgeSeen("edge-front", 155, 6), edgeSeen("edge-side", 235, 6), edgeLeftHanded(), edgeRefused(),
                edgeCombo(), edgeComboSeen(), edgeCritical(), edgeWall(), edgeBlocked(), edgeWithoutBlade(), edgeRunsOut(),
                edgeDeath(), edgeOthers(), edgeDaggers(), cutBySomebodyElse(), cutTurnedBack(),
                held().tags("cuerpo"), heldFirstPerson().tags("cuerpo"), icons().tags("cuerpo"),
                swings("arms-anvilbreaker", GearItems.ANVILBREAKER).tags("cuerpo"),
                swings("arms-last-blade", GearItems.LAST_BLADE).tags("cuerpo"),
                swings("arms-needle", GearItems.VEILED_NEEDLE).tags("cuerpo"),
                facts().tags("poder"), oath().tags("poder"), needle().tags("poder"), waveOnCritical().tags("poder"),
                waveOnPlunge().tags("poder"), lastBlade().tags("poder")));
    }

    // Helpers

    private void arm(ItemLike weapon) {
        t.give(0, new ItemStack(weapon));
    }

    /** A husk that stands still, with a lot of life and no armour, so that damage is read as it is. */
    private Sparring dummy(double ahead, double left) {
        return t.server(p -> {
            Sparring mob = new Sparring(p.serverLevel());
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(FULL);
            mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
            mob.setHealth(FULL);
            mob.moveTo(t.x + left, t.y, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    /** A cow, a villager and a dog of the player's around this place. */
    private void harmless(double ahead) {
        mobs.clear();
        mobs.add(t.spawn(EntityType.COW, ahead, 1.2, false));
        mobs.add(t.spawn(EntityType.VILLAGER, ahead, -1.2, false));
        Wolf dog = t.spawn(EntityType.WOLF, ahead, 0, false);
        t.server(p -> {
            dog.tame(p);
            return null;
        });
        mobs.add(dog);
    }

    private boolean harmlessWhole() {
        return t.server(p -> mobs.stream().allMatch(m -> m.isAlive() && m.getHealth() == m.getMaxHealth()));
    }

    private float lost(Mob mob) {
        return FULL - t.health(mob);
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.06F;
    }

    /** With the pitch the scene holds: the client does not tell again one that it has already told. */
    private void lift(double height) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + height, t.z, 0, t.pitch);
            return null;
        });
    }

    private boolean diving() {
        return MobilityAttachments.state(t.player()).plunging();
    }

    private String playing() {
        return PlayerAnimations.get(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private long staggeredFor(Mob mob) {
        var type = NeoForgeRegistries.ATTACHMENT_TYPES.get(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "staggered"));
        return t.server(p -> (Long) mob.getData(type) - p.level().getGameTime());
    }

    private boolean lit() {
        return SorceryAttachments.edgeLit(t.player());
    }

    private void charge() {
        t.server(p -> {
            CombatAttachments.data(p).streak.charge(p.level().getGameTime(), CriticalTuning.defaults());
            return null;
        });
    }

    private Scene combo(Scene s, int from) {
        return s.during(from, from + 14, () -> t.tap(keys.keyAttack));
    }

    private int cuts() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(ArcaneCut.class, new AABB(p.blockPosition()).inflate(20)).size());
    }

    // Plunge

    /** From this height, attacking looking down on tick 4. {@link #landed} is the tick on which it arrives. */
    private Scene dive(String name, double height, ItemLike weapon) {
        Scene s = new Scene(name).at(-10, () -> {
            arm(weapon);
            t.pitch = 80;
            landed = 0;
            count = 0;
        }).at(-2, () -> lift(height)).at(4, () -> t.tap(keys.keyAttack));
        for (int i = 5; i < 45; i++) {
            int now = i;
            s.at(i, () -> {
                count += diving() ? 1 : 0;
                if (landed == 0 && !diving() && t.player().onGround()) {
                    landed = now;
                }
            });
        }
        return s;
    }

    private Scene plungeFirstPerson() {
        return dive("plunge-1st", 9, Items.IRON_SWORD).at(-9, () -> a = dummy(1.4, 0))
                .shots(t, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 18, 20, 24).at(30, () -> {
                    t.check("falls on a click looking down", count > 2 && count < 7, count + " ticks, down at " + landed);
                    float wanted = IRON * (1.5F + 0.08F * 9);
                    t.check("150 % and 8 % for each block", near(lost(a), wanted), lost(a) + " of " + wanted);
                    t.check("no harm from the fall", t.server(p -> p.getHealth()) == 20, t.server(p -> p.getHealth()));
                    t.check("asked as a plunge", a.asked.equals(List.of("PLUNGE NORMAL 0")), a.asked);
                });
    }

    private Scene plungeSeen(String name, float yaw, float pitch, ItemLike weapon) {
        return dive(name, 9, weapon).at(-9, () -> t.orbit(yaw, pitch, 5)).shots(t, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 18, 20, 24)
                .at(7, () -> t.check("dives", playing().equals(CombatClips.PLUNGE), playing()))
                .at(13, () -> t.check("and lands heavily", playing().equals(CombatClips.PLUNGE_LANDING), playing()))
                .at(30, () -> { });
    }

    private Scene plungeShoulder() {
        return dive("plunge-shoulder", 9, Items.IRON_SWORD).at(-9, () -> {
            t.view(CameraType.THIRD_PERSON_BACK);
            a = dummy(1.2, 0);
        }).shots(t, 3, 6, 8, 10, 12, 14, 18, 24)
                .at(30, () -> t.check("works from the shoulder", lost(a) > 0 && count > 2, lost(a)));
    }

    private Scene plungeHeight(String name, double height) {
        return dive(name, height, Items.IRON_SWORD).at(-9, () -> a = dummy(1.2, 0)).at(44, () -> {
            float wanted = IRON * Math.min(2.5F, 1.5F + 0.08F * (float) height);
            t.check("damage from " + height + " blocks", near(lost(a), wanted), lost(a) + " of " + wanted);
            t.check("and none for whoever falls", t.server(p -> p.getHealth()) == 20, t.server(p -> p.getHealth()));
        });
    }

    private Scene plungeAround() {
        Scene s = dive("plunge-around", 8, Items.IRON_SWORD).at(-9, () -> {
            a = dummy(1.3, 1.3);
            b = dummy(-2.6, 0);
            c = dummy(3.6, 0);
            harmless(1.6);
            plain = t.spawn(EntityType.HUSK, -1.4, 1.2, false);
        });
        s.at(4, () -> most = 0).during(5, 25, () -> most = Math.max(most, staggeredFor(plain)));
        return s.shots(t, 4, 9, 10, 11, 12, 13, 14, 16).at(30, () -> {
            t.check("those within 2.5 blocks are hurt", lost(a) > 0 && lost(a) == lost(b), lost(a) + " " + lost(b));
            t.check("nobody further away", lost(c) == 0, lost(c));
            t.check("no cow, villager or dog of its own", harmlessWhole(), "");
            t.check("they reel for 20 ticks", most >= 18 && most <= 20, most);
        });
    }

    private Scene plungeBlocked() {
        return dive("plunge-blocked", 8, Items.IRON_SWORD).at(-9, () -> {
            a = dummy(1.2, 0);
            a.answer = BlowResult.BLOCKED;
        }).at(30, () -> t.check("whoever stops it is not hurt", lost(a) == 0 && a.asked.size() == 1, lost(a) + " " + a.asked));
    }

    /** All the ways of hitting something below without wanting to fall on it. */
    private Scene plungeNot() {
        return new Scene("plunge-not").at(-10, () -> {
            arm(Items.IRON_SWORD);
            t.pitch = 80;
            seen = false;
            t.server(p -> p.serverLevel().setBlockAndUpdate(BlockPos.containing(t.x, t.y, t.z + 1), Blocks.SHORT_GRASS.defaultBlockState()));
        }).during(1, 118, () -> seen |= diving()).at(0, () -> t.tap(keys.keyAttack)).at(3, () -> {
            t.check("standing it is a hit like any other", CombatAttachments.data(t.player()).combo.active(), playing());
        }).at(25, () -> t.tap(keys.keyJump)).at(33, () -> t.tap(keys.keyAttack)).at(36, () -> {
            t.check("nor after a plain jump", CombatAttachments.data(t.player()).combo.active(), playing());
        }).at(55, () -> lift(9)).at(56, () -> t.pitch = 30).at(61, () -> t.tap(keys.keyAttack)).at(63, () -> {
            t.check("nor looking ahead", CombatAttachments.data(t.player()).combo.active(), playing());
        }).at(85, () -> {
            t.pitch = 80;
            t.give(0, new ItemStack(Items.IRON_PICKAXE));
            lift(9);
        }).at(91, () -> t.tap(keys.keyAttack)).at(119, () -> t.check("never plunged, not with a pickaxe either", !seen, seen));
    }

    private Scene plungeUnknown() {
        return dive("plunge-not-learned", 7, Items.IRON_SWORD).at(-9, () -> t.knowOnly())
                .at(12, () -> t.check("not before it is learned", count == 0, count));
    }

    private Scene plungeWings() {
        return new Scene("plunge-wings").at(-10, () -> {
            arm(Items.IRON_SWORD);
            t.orbit(60, 8, 6);
        }).at(-2, () -> lift(12)).at(4, () -> t.press(keys.keyJump)).at(20, () -> {
            t.check("gliding", MobilityAttachments.state(t.player()).gliding(), "");
            t.pitch = 75;
        }).at(22, () -> t.tap(keys.keyAttack)).at(24, () -> t.check("the wings close and it falls",
                !MobilityAttachments.state(t.player()).gliding() && diving() && playing().equals(CombatClips.PLUNGE), playing()))
                .shots(t, 20, 22, 23, 24, 25, 26, 27, 28).at(40, () -> {
                    t.release(keys.keyJump);
                    t.check("unharmed", t.server(p -> p.getHealth()) == 20, "");
                });
    }

    private Scene plungeGetsUp() {
        Scene s = dive("plunge-gets-up", 7, Items.IRON_SWORD).at(8, () -> t.press(keys.keyUp));
        for (int i = 9; i < 40; i++) {
            int now = i;
            s.at(i, () -> {
                if (landed == now) {
                    from = t.player().position();
                } else if (from != null && landed > 0 && now == landed + 10) {
                    double gone = t.player().position().distanceTo(from);
                    t.check("still for its 12 ticks", gone < 0.05, f(gone));
                } else if (from != null && landed > 0 && now == landed + 18) {
                    double gone = t.player().position().distanceTo(from);
                    t.check("and then walks", gone > 0.4, f(gone));
                    t.release(keys.keyUp);
                }
            });
        }
        return s.at(40, () -> t.check("it got down", landed > 0, landed));
    }

    private Scene plungeWater() {
        return dive("plunge-water", 9, Items.IRON_SWORD).at(-9, () -> {
            a = dummy(1.8, 0);
            t.server(p -> {
                BlockPos.betweenClosed(BlockPos.containing(t.x, t.y, t.z).offset(-1, 0, -1), BlockPos.containing(t.x, t.y, t.z).offset(1, 1, 0))
                        .forEach(b -> p.serverLevel().setBlock(b, Blocks.WATER.defaultBlockState(), 2 | 16));
                return null;
            });
        }).at(25, () -> t.check("water puts an end to it, without a blow", !diving() && lost(a) == 0 && !playing().equals(CombatClips.PLUNGE),
                lost(a) + " " + playing()));
    }

    // Arcane edge

    private Scene edge(String name, ItemLike weapon) {
        return new Scene(name).at(-10, () -> arm(weapon)).at(0, () -> t.tap(SorceryKeys.ARCANE_EDGE));
    }

    private Scene edgeFirstPerson() {
        return edge("edge-1st", Items.IRON_SWORD).shots(t, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12, 14, 17, 40).at(5, () -> {
            t.check("lit on both sides", lit() && t.server(SorceryAttachments::edgeLit), lit());
            t.check("40 of essence", t.essence() == 60, t.essence());
            int wait = t.server(p -> SorceryAttachments.state(p).cooldown(Spell.ARCANE_EDGE));
            t.check("15 seconds to the next", wait > 290 && wait <= 300, wait);
        });
    }

    private Scene edgeSeen(String name, float yaw, float pitch) {
        return edge(name, Items.IRON_SWORD).at(-9, () -> t.orbit(yaw, pitch, 3.6))
                .shots(t, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 16, 20);
    }

    private Scene edgeLeftHanded() {
        return edge("edge-left", Items.IRON_SWORD).at(-9, () -> t.mainHand(HumanoidArm.LEFT)).shots(t, 2, 4, 6, 8, 12)
                .at(20, () -> t.orbit(155, 6, 3.6)).shots(t, 22);
    }

    private Scene edgeRefused() {
        return new Scene("edge-refused").at(0, () -> t.tap(SorceryKeys.ARCANE_EDGE)).shots(t, 4).at(6, () -> {
            t.check("not with empty hands", !lit() && t.essence() == 100, t.essence());
            arm(Items.IRON_SWORD);
            t.knowOnly(Ability.PLUNGE);
        }).at(10, () -> t.tap(SorceryKeys.ARCANE_EDGE)).at(15, () -> t.check("nor before it is learned", !lit() && t.essence() == 100, t.essence()));
    }

    /** Four in a row: at arm's length, at 5 blocks, at the end of the range and beyond it. */
    private Scene edgeCombo() {
        return combo(edge("edge-combo", Items.IRON_SWORD).at(-9, () -> {
            a = dummy(2, 0);
            b = dummy(7.2, 0);
            c = dummy(9.6, 0);
            harmless(4.5);
        }), 16).at(20, () -> t.check("the first hit takes 3 more", near(lost(a), 0.75F * IRON + 3), lost(a)))
                .shots(t, 18, 32, 34, 36, 37, 38, 39, 40, 41, 42, 43, 44, 46).at(52, () -> {
                    float wanted = (0.75F + 0.75F + 1.1F) * IRON + 9 + 6;
                    t.check("three hits, 3 more each, and the cut", near(lost(a), wanted), lost(a) + " of " + wanted);
                    t.check("the cut gets to 8 blocks", lost(b) == 6, lost(b));
                    t.check("and no further", lost(c) == 0, lost(c));
                    t.check("no cow, villager or dog of its own", harmlessWhole(), "");
                    t.check("asked as a cut, once", b.asked.size() == 1 && b.asked.getFirst().startsWith("ARCANE_CUT"), b.asked);
                });
    }

    private Scene edgeComboSeen() {
        return combo(edge("edge-combo-3rd", Items.IRON_SWORD).at(-9, () -> t.orbit(70, 14, 6)), 16)
                .shots(t, 18, 22, 26, 30, 34, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46);
    }

    private Scene edgeCritical() {
        Scene s = edge("edge-critical", Items.IRON_SWORD).at(-9, () -> {
            a = dummy(2.2, 0);
            b = dummy(6, 0);
            most = 0;
        }).at(14, this::charge).at(16, () -> t.press(keys.keyAttack)).during(17, 50, () -> {
            most = Math.max(most, cuts());
            if (CombatAttachments.data(t.player()).combo.active() && CombatAttachments.data(t.player()).combo.hitIndex() == ComboState.CRITICAL) {
                t.release(keys.keyAttack);
            }
        }).shots(t, 22, 24, 26, 28, 30, 31, 32, 33, 34, 35, 36, 38);
        return s.at(55, () -> {
            t.check("the critical throws one too", lost(b) == 6 && most == 1, lost(b) + " " + most);
            // The hit from which it comes, the critical and its cut.
            float crit = 0.75F * IRON + 3 + 2 * IRON * 1.5F + 3 + 6;
            t.check("and takes 3 more itself", near(lost(a), crit), lost(a) + " of " + crit);
        });
    }

    private Scene edgeWall() {
        return combo(edge("edge-wall", Items.IRON_SWORD).at(-9, () -> {
            a = dummy(5.5, 0);
            t.server(p -> {
                BlockPos.betweenClosed(BlockPos.containing(t.x - 2, t.y, t.z + 4), BlockPos.containing(t.x + 2, t.y + 2, t.z + 4))
                        .forEach(q -> p.serverLevel().setBlockAndUpdate(q, Blocks.GLASS.defaultBlockState()));
                return null;
            });
        }), 16).shots(t, 37, 38, 39, 40, 41, 42).at(50, () -> t.check("a wall stops it", lost(a) == 0 && cuts() == 0, lost(a)));
    }

    private Scene edgeBlocked() {
        return combo(edge("edge-blocked", Items.IRON_SWORD).at(-9, () -> {
            a = dummy(4.5, 0);
            a.answer = BlowResult.BLOCKED;
            b = dummy(6.5, 0);
        }), 16).at(50, () -> t.check("whoever blocks it breaks it", lost(a) == 0 && lost(b) == 0 && a.asked.size() == 1
                && a.asked.getFirst().startsWith("ARCANE_CUT"), lost(a) + " " + lost(b) + " " + a.asked));
    }

    private Scene edgeWithoutBlade() {
        return edge("edge-no-blade", Items.IRON_SWORD).at(-9, () -> {
            a = dummy(2, 0);
            t.give(1, new ItemStack(Items.STICK));
        }).at(16, () -> t.player().getInventory().selected = 1).shots(t, 18).at(20, () -> t.tap(keys.keyAttack)).at(26, () -> {
            t.check("a stick gets nothing from it", lost(a) > 0 && lost(a) < 3, lost(a));
            t.check("but it is not lost", lit(), lit());
            t.player().getInventory().selected = 0;
        }).at(32, () -> before = lost(a)).at(40, () -> t.tap(keys.keyAttack)).at(48,
                () -> t.check("it is there again with the sword", near(lost(a) - before, 0.75F * IRON + 3), lost(a) - before)).shots(t, 36);
    }

    private Scene edgeRunsOut() {
        return edge("edge-runs-out", Items.IRON_SWORD).at(155, () -> t.check("8 seconds", lit(), lit())).shots(t, 80, 150)
                .at(157, t::forgetSounds).at(166, () -> t.check("and no more", !lit() && !t.server(SorceryAttachments::edgeLit), lit())).shots(t, 166)
                .at(168, () -> t.tap(SorceryKeys.ARCANE_EDGE)).at(172, () -> t.check("nor again so soon", !lit(), lit()));
    }

    private Scene edgeDeath() {
        return edge("edge-death", Items.IRON_SWORD).at(10, () -> t.server(p -> {
            p.kill();
            return null;
        })).at(14, () -> t.check("dies with whoever lit it", !t.server(SorceryAttachments::edgeLit), "")).at(18, () -> t.player().respawn())
                .at(30, () -> {
                    t.mc.setScreen(null);
                    t.check("and is not there afterwards", !lit() && !t.server(SorceryAttachments::edgeLit), lit());
                });
    }

    private Scene edgeOthers() {
        return new Scene("edge-others").at(-10, () -> t.server(p -> {
            t.pitch = 5;
            other = new FakePlayer(p.serverLevel(), new GameProfile(UUID.fromString("0d00f0a6-0000-4000-8000-000000000002"), "Other"));
            Playtest.teachUsual(other);
            other.moveTo(t.x, t.y, t.z + 3.2, 160, 0);
            other.setYHeadRot(160);
            other.getInventory().setItem(0, new ItemStack(GearItems.VESPERITE_GREATSWORD.get()));
            p.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(other)));
            p.serverLevel().addNewPlayer(other);
            return null;
        })).during(-9, 24, () -> t.server(p -> NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(other)))).at(0, () -> t.server(p -> {
            Vec3 look = other.getLookAngle();
            ServerSorcery.onRequest(other, new SorceryRequestPayload(SorceryAction.CAST, Spell.ARCANE_EDGE, 0, (float) look.x, (float) look.y,
                    (float) look.z));
            return null;
        })).shots(t, 1, 3, 5, 7, 9, 12, 16, 22).at(23, () -> t.check("others see it lit",
                t.mc.level.getEntity(other.getId()) instanceof net.minecraft.world.entity.player.Player seen && SorceryAttachments.edgeLit(seen), ""))
                .at(25, () -> t.server(p -> {
                    other.discard();
                    p.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(other.getUUID())));
                    return null;
                }));
    }

    private Scene edgeDaggers() {
        return edge("edge-daggers", GearItems.VESPERITE_DAGGERS).shots(t, 5, 16).at(17, () -> t.orbit(155, 6, 3.6)).shots(t, 19)
                .at(20, () -> {
                    arm(Items.IRON_AXE);
                    t.view(CameraType.FIRST_PERSON);
                }).shots(t, 32).at(33, () -> t.orbit(155, 6, 3.6)).shots(t, 35);
    }

    /** What the final boss will do: the same cut, from a mob. */
    private Scene cutBySomebodyElse() {
        return new Scene("edge-cut-by-mob").at(-10, () -> {
            a = dummy(6, 0);
            b = dummy(3, 0);
        }).at(0, () -> t.server(p -> ArcaneCut.launch(a, new Vec3(0, 0, -1), 5))).shots(t, 1, 2, 3, 4, 5, 6).at(12, () -> {
            float hp = t.server(p -> p.getHealth());
            t.check("it hurts the player", hp == 15, hp);
            t.check("and not the mobs in between", lost(b) == 0, lost(b));
        });
    }

    private Scene cutTurnedBack() {
        return new Scene("edge-cut-against-aegis").at(-10, () -> a = dummy(6, 0)).at(0, () -> t.tap(SorceryKeys.AEGIS))
                .at(5, () -> t.server(p -> ArcaneCut.launch(a, new Vec3(0, 0, -1), 5))).shots(t, 6, 7, 8, 9, 10, 11, 12, 13, 15, 17, 19, 21).at(30, () -> {
                    float hp = t.server(p -> p.getHealth());
                    t.check("the aegis stops it", hp == 20, hp);
                    t.check("and sends it back", lost(a) == 5, lost(a));
                });
    }

    // The guardians' weapons

    private static List<Item> trophies() {
        return List.of(GearItems.OATH.get(), GearItems.VEILED_NEEDLE.get(), GearItems.ANVILBREAKER.get(), GearItems.LAST_BLADE.get());
    }

    private Scene held() {
        Scene s = new Scene("arms-held");
        for (int i = 0; i < 4; i++) {
            Item one = trophies().get(i);
            int at = i * 16;
            s.at(at - 10, () -> {
                arm(one);
                t.orbit(155, 6, 3.2);
            }).shots(t, at).at(at + 1, () -> t.orbit(270, 4, 3.2)).shots(t, at + 3);
        }
        return s;
    }

    private Scene heldFirstPerson() {
        Scene s = new Scene("arms-held-1st");
        for (int i = 0; i < 4; i++) {
            Item one = trophies().get(i);
            s.at(i * 14 - 11, () -> arm(one)).shots(t, i * 14).at(i * 14 + 1, () -> { });
        }
        return s;
    }

    /** In the inventory, with the pointer on each one, as large as the interface gets. */
    private Scene icons() {
        Scene s = new Scene("arms-icons").at(-10, () -> {
            IntStream.range(0, 4).forEach(i -> t.give(i, new ItemStack(trophies().get(i))));
            t.give(4, new ItemStack(Items.IRON_SWORD));
            t.give(5, new ItemStack(GearItems.VESPERITE_GREATSWORD.get()));
        }).at(-2, () -> t.mc.setScreen(new InventoryScreen(t.player())));
        for (int i = 0; i < 4; i++) {
            int slot = i;
            s.at(i * 4, () -> {
                InventoryScreen screen = (InventoryScreen) t.mc.screen;
                t.point(screen.getGuiLeft() + 16 + 18 * slot, screen.getGuiTop() + 150);
            }).shots(t, i * 4 + 3);
        }
        return s.at(17, () -> t.player().closeContainer());
    }

    private Scene swings(String name, ItemLike weapon) {
        return combo(new Scene(name).at(-10, () -> {
            arm(weapon);
            t.orbit(140, 8, 4.4);
        }), 0).during(15, 24, () -> t.tap(keys.keyAttack)).shots(t, 0, 2, 4, 6, 8, 10, 12, 14, 17, 20, 23, 26, 29, 32, 35, 38);
    }

    private Scene facts() {
        return new Scene("arms-facts").at(0, () -> {
            t.server(p -> {
                for (Item item : trophies()) {
                    ItemStack stack = new ItemStack(item);
                    t.check(item + " is a weapon that burns in no fire", Tempers.canTemper(stack) && stack.has(DataComponents.FIRE_RESISTANT), "");
                    boolean made = p.server.getRecipeManager().getRecipes().stream()
                            .anyMatch(r -> r.value().getResultItem(p.registryAccess()).is(item));
                    t.check("and has no recipe", !made, made);
                }
                p.getInventory().setItem(0, new ItemStack(GearItems.OATH.get()));
                return null;
            });
            t.check("the Last Blade does not break", !new ItemStack(GearItems.LAST_BLADE.get()).isDamageableItem(), "");
        }).at(4, () -> before = attack()).at(5, () -> t.give(0, Tempers.at(new ItemStack(GearItems.OATH.get()), 5))).at(10,
                () -> t.check("tempers like the others", near(attack(), before * 1.4F), before + " " + attack()));
    }

    private float attack() {
        return t.server(p -> (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    private long reels;

    private Scene oath() {
        return new Scene("arms-oath").at(-10, () -> {
            arm(Items.IRON_SWORD);
            a = dummy(2, 0);
            b = dummy(1.8, 0.4);
        }).at(0, () -> t.press(keys.keyUse)).at(3, () -> {
            blow(a);
            reels = staggeredFor(a);
        }).at(5, () -> t.release(keys.keyUse)).at(30, () -> {
            arm(GearItems.OATH);
            t.server(p -> {
                p.setHealth(10);
                p.getFoodData().setFoodLevel(10); // Nothing heals by itself.
                return null;
            });
        }).at(44, () -> t.press(keys.keyUse)).at(47, () -> {
            blow(b);
            float hp = t.server(p -> p.getHealth());
            t.check("its parry gives back a heart", hp == 12, hp);
            t.check("and staggers for 10 ticks more", staggeredFor(b) == reels + 10, staggeredFor(b) + " and " + reels);
        }).shots(t, 48, 49, 51, 54).at(58, () -> t.release(keys.keyUse));
    }

    private void blow(Mob by) {
        t.server(p -> {
            p.invulnerableTime = 0;
            return by.doHurtTarget(p);
        });
    }

    private Scene needle() {
        Scene s = combo(new Scene("arms-needle-essence").at(-10, () -> {
            arm(GearItems.VEILED_NEEDLE);
            a = dummy(1.8, 0);
            t.server(p -> {
                SorceryAttachments.state(p).setEssence(20);
                p.syncData(SorceryAttachments.STATE);
                return null;
            });
            count = 0;
        }).at(-1, () -> before = t.essence()), 0);
        return s.during(0, 30, () -> {
            float now = t.essence();
            count += now - before >= 2.9F ? 1 : 0;
            before = now;
        }).at(31, () -> t.check("3 of essence for each hit that lands", count == t.server(p -> a.asked.size()) && count >= 3, count + " " + a.asked));
    }

    private Scene waveOnCritical() {
        return new Scene("arms-wave-critical").at(-10, () -> {
            arm(GearItems.ANVILBREAKER);
            t.orbit(130, 22, 7);
            a = dummy(2.4, 0);
            b = dummy(-4.2, 0);
            c = dummy(6.4, 2);
            harmless(-3);
        }).at(-2, this::charge).at(0, () -> t.press(keys.keyAttack)).during(1, 45, () -> {
            if (CombatAttachments.data(t.player()).combo.active() && CombatAttachments.data(t.player()).combo.hitIndex() == ComboState.CRITICAL) {
                t.release(keys.keyAttack);
            }
        }).shots(t, 8, 10, 12, 14, 16, 18, 19, 20, 21, 22, 23, 24, 25, 26, 28, 30).at(46, () -> {
            float half = t.server(p -> (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE)) / 2;
            t.check("the critical shakes the ground all around", near(lost(b), half), lost(b) + " of " + half);
            t.check("for 5 blocks", lost(c) == 0, lost(c));
            t.check("no cow, villager or dog of its own", harmlessWhole(), "");
        });
    }

    private Scene waveOnPlunge() {
        return dive("arms-wave-plunge", 8, GearItems.ANVILBREAKER).at(-9, () -> {
            t.orbit(130, 22, 7);
            a = dummy(4.4, 0);
            b = dummy(6.8, 0);
        }).shots(t, 6, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18).at(40, () -> {
            float half = t.server(p -> (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE)) / 2;
            t.check("the plunge too", near(lost(a), half) && lost(b) == 0, lost(a) + " of " + half + " " + lost(b));
        });
    }

    private Scene lastBlade() {
        return combo(new Scene("arms-last-blade-cut").at(-10, () -> {
            arm(GearItems.LAST_BLADE);
            a = dummy(2, 0);
            b = dummy(6, 0);
        }), 0).shots(t, 6, 18, 20, 21, 22, 23, 24, 25, 26, 28).at(36, () -> {
            t.check("its third hit throws a cut", lost(b) == 6, lost(b));
            t.check("for nothing", t.essence() == 100, t.essence());
            t.check("and it does not wear", t.server(p -> p.getMainHandItem().getDamageValue()) == 0, "");
        });
    }
}
