package dev.doomforge.playtest;

import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatDamage;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.DamageTags;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.combat.server.DefenseListener;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.stamina.Stamina;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;

/** Guard, parry, streak and critical. */
final class GuardScenes {
    private final Playtest t;
    private final Options keys;
    private Mob foe;
    private Sparring rival;
    private float before;
    private Vec3 from;

    GuardScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        List<Scene> out = new ArrayList<>();
        for (WeaponKind kind : WeaponKind.values()) {
            // The tags that tell the kinds apart are not loaded yet.
            Item weapon = switch (kind) {
                case NORMAL -> Items.IRON_SWORD;
                case HEAVY -> GearItems.VESPERITE_GREATSWORD.get();
                case LIGHT -> GearItems.VESPERITE_DAGGERS.get();
            };
            String name = kind.name().toLowerCase(java.util.Locale.ROOT);
            out.add(pose("guard-" + name, weapon).tags("cuerpo"));
            out.add(view("guard-" + name + "-1st", weapon).tags("cuerpo"));
            out.add(parry("parry-" + name, weapon).at(-9, () -> t.orbit(150, 10, 3.6)));
        }
        out.addAll(List.of(rules(), table(), block(), blockOutside(), breaks(), breaksOutside(), parry("parry-1st", Items.IRON_SWORD),
                mashing(), hands(), cutsTheCombo(), dashAndBack(), underSpells(), walks(), leavesMinecraftAlone(), sneaking(),
                critical("critical", Items.IRON_SWORD).at(-9, () -> t.orbit(150, 14, 4.2)),
                critical("critical-1st", Items.IRON_SWORD), critical("critical-heavy", GearItems.VESPERITE_GREATSWORD.get())
                        .at(-9, () -> t.orbit(210, 14, 5)), criticalWithoutStamina(), criticalCutByDash(), streakLost(),
                bounces("blow-bounces", -1), bounces("blow-bounces-outside", 150), parried(), spellsAsk(), late(), slack()));
        return Scene.tagged("core", "c0", out);
    }

    // Helpers.

    private CombatData mine() {
        return CombatAttachments.data(t.player());
    }

    private int streak() {
        return CombatAttachments.streak(t.player());
    }

    private String playing() {
        return PlayerAnimations.get(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }

    private float playerHealth() {
        return t.server(p -> p.getHealth());
    }

    /** One blow by hand from the mob, now. True if it hurt. */
    private boolean blow(Mob by) {
        return t.server(p -> {
            p.invulnerableTime = 0;
            return by.doHurtTarget(p);
        });
    }

    private void armed(Item weapon) {
        t.give(0, new ItemStack(weapon));
    }

    private void charge() {
        t.server(p -> {
            CombatAttachments.data(p).streak.charge(p.level().getGameTime(), CriticalTuning.defaults());
            return null;
        });
    }

    private Sparring sparring(double ahead) {
        return t.server(p -> {
            Sparring mob = new Sparring(p.serverLevel());
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            mob.moveTo(t.x, t.y, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    /** What the guard costs for a blow of this much damage. */
    private float cost(float damage) {
        return Math.max(1, damage / 2 * (t.server(p -> Abilities.has(p, Ability.FIRM_GUARD)) ? 0.7F : 1));
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.02F;
    }

    // Poses.

    private Scene pose(String name, Item weapon) {
        return new Scene(name).at(-10, () -> armed(weapon)).at(-9, () -> t.orbit(180, 8, 3.4)).at(0, () -> t.press(keys.keyUse))
                .shots(t, 1, 2, 4, 12).at(13, () -> t.orbit(110, 8, 3.4)).shots(t, 15).at(16, () -> t.orbit(250, 8, 3.4)).shots(t, 18)
                .at(19, () -> t.orbit(20, 12, 3.4)).shots(t, 21).at(22, () -> {
                    String wanted = CombatClips.guard(CombatWeapons.kind(new ItemStack(weapon)));
                    t.check("the guard of this weapon is up", playing().equals(wanted) && mine().guard.stance(), playing());
                    t.release(keys.keyUse);
                    t.orbit(150, 8, 3.4);
                }).shots(t, 26).at(30, () -> t.check("and down once the button is let go", playing().equals("none"), playing()));
    }

    private Scene view(String name, Item weapon) {
        return new Scene(name).at(-10, () -> {
            armed(weapon);
            foe = t.spawn(EntityType.HUSK, 2.5, 0, false);
        }).at(0, () -> t.press(keys.keyUse)).shots(t, 0, 1, 2, 3, 6, 12).at(14, () -> blow(foe)).shots(t, 15, 16, 18, 20, 23)
                .at(24, () -> t.release(keys.keyUse)).shots(t, 26);
    }

    // The table of what is stopped, all at once on the server.

    private String answer(int sincePress, DamageSource blow) {
        return t.server(p -> {
            p.removeData(CombatAttachments.DATA);
            CombatData data = CombatAttachments.data(p);
            long now = p.level().getGameTime();
            data.guard.press(now - sincePress, GuardConfig.guard(), true);
            data.guard.update(now - sincePress, java.util.Set.of(), false, GuardConfig.guard());
            return DefenseListener.choose(p, blow).toString();
        });
    }

    private void expect(String what, int sincePress, DamageSource blow, Defense expected) {
        String got = answer(sincePress, blow);
        t.check(what, got.equals(expected.toString()), got);
    }

    private Scene rules() {
        return new Scene("guard-window").at(-10, () -> {
            armed(Items.IRON_SWORD);
            foe = t.spawn(EntityType.HUSK, 2, 0, false);
        }).at(0, () -> {
            DamageSource blow = t.server(p -> p.damageSources().mobAttack(foe));
            int window = 5 + (t.server(p -> Abilities.has(p, Ability.STEADY_PULSE)) ? 2 : 0);
            expect("a blow one tick after the press is parried", 1, blow, Defense.PARRY);
            expect("and up to tick " + window, window, blow, Defense.PARRY);
            expect("the next tick is only guard", window + 1, blow, Defense.GUARD);
        });
    }

    private Scene table() {
        return new Scene("guard-table").at(-10, () -> {
            armed(Items.IRON_SWORD);
            foe = t.spawn(EntityType.HUSK, 2, 0, false);
        }).at(0, () -> {
            DamageSource front = t.server(p -> p.damageSources().mobAttack(foe));
            expect("the front is covered", 20, front, Defense.GUARD);
            t.server(p -> {
                foe.setPos(t.x + 2, t.y, t.z + 1.4);
                return null;
            });
            expect("55 degrees to a side is still the front", 20, front, Defense.GUARD);
            t.server(p -> {
                foe.setPos(t.x + 2, t.y, t.z + 0.9);
                return null;
            });
            expect("66 is not", 20, front, Defense.NONE);
            expect("nor can it be parried", 2, front, Defense.NONE);
            t.server(p -> {
                foe.setPos(t.x, t.y, t.z + 2);
                return null;
            });
            Arrow arrow = t.server(p -> new Arrow(p.level(), foe, new ItemStack(Items.ARROW), null));
            t.server(p -> {
                arrow.setPos(t.x, t.y + 1, t.z + 1);
                return null;
            });
            for (int since : new int[] {2, 20}) {
                String when = since == 2 ? " (parry)" : " (guard)";
                expect("not arrows" + when, since, t.server(p -> p.damageSources().arrow(arrow, foe)), Defense.NONE);
                expect("not explosions" + when, since, t.server(p -> p.damageSources().explosion(foe, foe)), Defense.NONE);
                expect("not magic" + when, since, t.server(p -> p.damageSources().indirectMagic(foe, foe)), Defense.NONE);
                expect("not a sonic boom" + when, since, t.server(p -> p.damageSources().sonicBoom(foe)), Defense.NONE);
                expect("not a fall" + when, since, t.server(p -> p.damageSources().fall()), Defense.NONE);
            }
            t.check("the tags are loaded", t.server(p -> {
                var types = p.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
                return types.getTag(DamageTags.UNPARRYABLE).isPresent()
                        && Blocks.OAK_DOOR.defaultBlockState().is(CombatWeapons.USE_WITH_WEAPON)
                        && new ItemStack(Items.SHIELD).is(CombatWeapons.OFFHAND_OVER_GUARD);
            }), "");
        }).at(2, () -> {
            t.server(p -> {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
                return null;
            });
            expect("nothing without a combo weapon", 20, t.server(p -> p.damageSources().mobAttack(foe)), Defense.NONE);
        });
    }

    // What a blow does to the guard.

    private Scene block() {
        return new Scene("guard-block").at(-10, () -> {
            armed(Items.IRON_SWORD);
            foe = t.spawn(EntityType.HUSK, 2, 0, false);
        }).at(0, () -> t.press(keys.keyUse)).at(20, () -> {
            float got = t.stamina();
            boolean hurt = blow(foe);
            t.check("a blow on the guard does nothing", !hurt && playerHealth() == 20, hurt + " " + playerHealth());
            t.check("and costs half its damage in stamina", near(got - t.stamina(), cost(3)), got - t.stamina());
            boolean again = t.server(p -> {
                p.invulnerableTime = 15;
                p.lastHurt = 3;
                boolean landed = foe.doHurtTarget(p);
                p.invulnerableTime = 0;
                return landed;
            });
            t.check("one that Minecraft would have ignored is free", !again && near(got - t.stamina(), cost(3)), got - t.stamina());
        }).shots(t, 21, 22, 24, 27).at(24, () -> {
            t.check("the block is seen", playing().equals("doomforge:guard_normal_block"), playing());
            t.check("and heard", t.heard(CombatSounds.GUARD.sound()), "");
            before = t.stamina();
        }).at(60, () -> t.check("no stamina comes back behind the guard", t.stamina() == before && t.staminaShown() == before,
                before + " " + t.stamina() + " " + t.staminaShown())).at(61, () -> t.release(keys.keyUse))
                .at(80, () -> t.check("and it does once it is down", t.stamina() > before, t.stamina()));
    }

    private Scene blockOutside() {
        return new Scene("guard-block-outside").at(-10, () -> {
            armed(Items.IRON_SWORD);
            foe = t.spawn(EntityType.HUSK, 2, 0, false);
            t.orbit(120, 8, 3.6);
        }).at(0, () -> t.press(keys.keyUse)).at(16, () -> blow(foe)).shots(t, 16, 17, 18, 19, 21, 24, 28, 40);
    }

    private Scene breaks() {
        return new Scene("guard-break").at(-10, () -> {
            armed(Items.IRON_SWORD);
            foe = t.spawn(EntityType.HUSK, 2, 0, false);
        }).at(0, () -> t.press(keys.keyUse)).at(10, () -> {
            t.server(p -> Stamina.spend(p, 14.5F));
            boolean hurt = blow(foe);
            t.check("the blow that breaks it is still stopped", !hurt && playerHealth() == 20, hurt + " " + playerHealth());
            t.check("and takes what was left", t.stamina() == 0, t.stamina());
        }).shots(t, 11, 12, 14, 18).at(14, () -> {
            t.check("it is seen and heard", playing().equals(CombatClips.REELING) && t.heard(CombatSounds.GUARD_BREAK.sound()), playing());
            t.release(keys.keyUse);
        }).at(16, () -> t.press(keys.keyUse)).at(19, () -> {
            boolean hurt = blow(foe);
            t.check("a new press gives neither guard nor parry", hurt, playerHealth());
        }).at(46, () -> {
            t.check("after a second and a half it is up again", mine().guard.stance(), playing());
            before = playerHealth();
        }).at(48, () -> t.check("and stops nothing it cannot pay, but stops it", !blow(foe) && playerHealth() >= before,
                playerHealth() + " after " + before));
    }

    private Scene breaksOutside() {
        return new Scene("guard-break-outside").at(-10, () -> {
            armed(Items.IRON_SWORD);
            foe = t.spawn(EntityType.HUSK, 2, 0, false);
            t.orbit(140, 8, 3.8);
        }).at(0, () -> t.press(keys.keyUse)).at(10, () -> {
            t.server(p -> Stamina.spend(p, 14.5F));
            blow(foe);
        }).shots(t, 10, 11, 12, 14, 17, 20, 24, 29);
    }

    // Parry.

    private Scene parry(String name, Item weapon) {
        return new Scene(name).at(-10, () -> {
            armed(weapon);
            rival = sparring(2);
        }).at(0, () -> t.press(keys.keyUse)).at(3, () -> {
            float got = t.stamina();
            boolean hurt = blow(rival);
            t.check("a parried blow does nothing and is free", !hurt && playerHealth() == 20 && t.stamina() == got,
                    hurt + " " + playerHealth() + " " + t.stamina());
            t.check("its attacker is told", rival.parried == 1, rival.parried);
            // The first one reels and strikes no more for now: the second blow is someone else's.
            Sparring other = sparring(1.8);
            t.check("a second one in the same window is parried too", !blow(other) && other.parried == 1, other.parried);
        }).shots(t, 3, 4, 5, 6, 8, 10, 13, 18).at(7, () -> {
            t.check("the streak is full", streak() == 3, streak());
            t.check("the parry is seen and heard", playing().endsWith("_parry") && t.heard(CombatSounds.PARRY.get(0).sound()), playing());
            t.check("and the full streak too", t.heard(CombatSounds.CHARGED.sound()), "");
        }).at(20, () -> t.check("the guard is still up while the button is down", mine().guard.stance(), playing()));
    }

    private Scene mashing() {
        Scene s = new Scene("parry-mashed").at(-10, () -> {
            armed(Items.IRON_SWORD);
            rival = sparring(2);
        });
        for (int i = 0; i < 40; i += 5) {
            s.at(i, () -> t.press(keys.keyUse)).at(i + 3, () -> t.release(keys.keyUse));
        }
        return s.at(37, () -> {
            blow(rival);
            t.check("pressing over and over parries nothing", rival.parried == 0, rival.parried);
        });
    }

    private Scene hands() {
        return new Scene("guard-off-hand").at(-10, () -> {
            t.server(p -> {
                p.getInventory().offhand.set(0, new ItemStack(Items.TORCH));
                return null;
            });
            armed(Items.IRON_SWORD);
            t.pitch = 40;
        }).at(0, () -> t.press(keys.keyUse)).at(4, () -> {
            t.check("a torch in the other hand does not get in the way", mine().guard.stance()
                    && t.server(p -> p.getOffhandItem().getCount()) == 1, playing());
            t.release(keys.keyUse);
        }).at(8, () -> off(Items.COOKED_BEEF)).at(12, () -> t.press(keys.keyUse)).at(16, () -> {
            t.check("food that cannot be eaten now does not either", mine().guard.stance(), playing());
            t.release(keys.keyUse);
        }).at(18, () -> t.server(p -> {
            p.getFoodData().setFoodLevel(10);
            return null;
        })).at(24, () -> t.press(keys.keyUse)).at(28, () -> {
            t.check("and when it can, it is eaten", !mine().guard.stance() && t.player().isUsingItem(), playing());
            t.release(keys.keyUse);
        }).at(30, () -> off(Items.SHIELD)).at(34, () -> t.press(keys.keyUse)).at(38, () -> {
            t.check("a shield is raised as always", !mine().guard.stance() && t.player().isUsingItem(), playing());
            t.release(keys.keyUse);
        });
    }

    private void off(Item item) {
        t.server(p -> {
            p.getInventory().offhand.set(0, new ItemStack(item));
            return null;
        });
    }

    private Scene cutsTheCombo() {
        return new Scene("guard-cuts-hit").at(-10, () -> {
            armed(Items.IRON_SWORD);
            foe = t.spawn(EntityType.HUSK, 2, 0, false);
        }).at(0, () -> t.tap(keys.keyAttack)).at(1, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(5, () -> {
            t.check("the guard cuts the hit", t.health(foe) == 20 && mine().guard.stance(), t.health(foe) + " " + playing());
            t.check("and the next one waits for what was left", !mine().combo.active(), mine().combo.active());
        }).at(10, () -> t.check("then a click lowers the guard and strikes", mine().combo.active() && !mine().guard.stance()
                && mine().combo.hitIndex() == 0, mine().combo.active() + " " + playing())).shots(t, 1, 4, 10, 12, 20)
                .at(20, () -> {
                    t.check("the hit landed", t.health(foe) < 20, t.health(foe));
                    t.check("and the guard came back by itself", mine().guard.stance() && playing().equals("doomforge:guard_normal"), playing());
                    before = playerHealth();
                }).at(21, () -> {
                    blow(foe);
                    t.check("covering again", playerHealth() == before && streak() < 3, streak());
                });
    }

    private Scene dashAndBack() {
        return new Scene("guard-dash").at(-10, () -> armed(Items.IRON_SWORD)).at(0, () -> t.press(keys.keyUse))
                .at(6, () -> t.tap(MobilityKeys.DASH)).at(8, () -> t.check("the dash lowers the guard",
                        !mine().guard.stance() && playing().equals(MobilityClips.DASH_FORWARD), playing()))
                .shots(t, 5, 8, 13, 16, 20, 26).at(26, () -> t.check("and it comes back after it",
                        mine().guard.stance() && playing().equals("doomforge:guard_normal")
                                && t.server(p -> CombatAttachments.data(p).guard.stance()), playing()));
    }

    private Scene underSpells() {
        return new Scene("guard-spells").at(-10, () -> armed(Items.IRON_SWORD)).at(0, () -> t.press(keys.keyUse))
                .at(6, () -> t.tap(SorceryKeys.AEGIS)).at(10, () -> t.check("the aegis leaves the guard up",
                        mine().guard.stance() && t.server(p -> CombatAttachments.data(p).guard.stance()), playing()))
                .shots(t, 9, 14).at(40, () -> t.press(SorceryKeys.BOLT)).at(46, () -> t.check("charging a bolt lowers it",
                        !mine().guard.stance() && !t.server(p -> CombatAttachments.data(p).guard.stance()), playing()))
                .shots(t, 45).at(60, () -> t.release(SorceryKeys.BOLT)).at(75, () -> t.check("and it comes back",
                        mine().guard.stance() && t.server(p -> CombatAttachments.data(p).guard.stance()), playing())).shots(t, 75);
    }

    private Scene walks() {
        return new Scene("guard-walk").at(-10, () -> {
            armed(Items.IRON_SWORD);
            t.orbit(130, 8, 4);
        }).at(-5, () -> t.press(keys.keySprint)).at(-4, () -> t.press(keys.keyUp)).at(0, () -> t.press(keys.keyUse))
                .at(6, () -> from = t.player().position()).at(16, () -> {
                    double speed = t.player().position().subtract(from).horizontalDistance() / 10;
                    t.check("the guard walks, it does not run", !t.player().isSprinting() && speed > 0.12 && speed < 0.23, speed);
                }).shots(t, 6, 9, 12, 15).at(17, () -> t.release(keys.keyUse)).at(24, () ->
                        t.check("and runs again afterwards", t.player().isSprinting(), t.player().isSprinting()));
    }

    private BlockPos ahead(int distance, int up) {
        return BlockPos.containing(t.x, t.y + up, t.z + distance);
    }

    private Scene leavesMinecraftAlone() {
        return new Scene("guard-yields").at(-10, () -> {
            armed(Items.IRON_SWORD);
            t.pitch = 0;
            t.server(p -> {
                p.level().setBlockAndUpdate(ahead(2, 1), Blocks.CHEST.defaultBlockState());
                return null;
            });
        }).at(0, () -> t.tap(keys.keyUse)).at(8, () -> {
            t.check("a chest still opens", t.mc.screen instanceof ContainerScreen, String.valueOf(t.mc.screen));
            t.player().closeContainer();
            t.server(p -> {
                p.level().setBlockAndUpdate(ahead(2, 1), Blocks.AIR.defaultBlockState());
                BlockPos door = ahead(2, 0);
                p.level().setBlockAndUpdate(door, Blocks.OAK_DOOR.defaultBlockState());
                p.level().setBlockAndUpdate(door.above(), Blocks.OAK_DOOR.defaultBlockState()
                        .setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
                return null;
            });
        }).at(14, () -> t.tap(keys.keyUse)).at(20, () -> {
            t.check("and a door", t.server(p -> p.level().getBlockState(ahead(2, 0)).getValue(DoorBlock.OPEN)), "");
            t.server(p -> {
                p.level().setBlockAndUpdate(ahead(2, 0), Blocks.AIR.defaultBlockState());
                return null;
            });
            Villager villager = t.spawn(EntityType.VILLAGER, 2, 0, false);
            t.server(p -> {
                villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(2));
                return null;
            });
            foe = villager;
        }).at(30, () -> t.tap(keys.keyUse)).at(38, () -> {
            t.check("a villager still trades", t.mc.screen instanceof MerchantScreen, String.valueOf(t.mc.screen));
            t.player().closeContainer();
            t.server(p -> {
                foe.discard();
                p.level().setBlockAndUpdate(ahead(2, 1), Blocks.STONE.defaultBlockState());
                return null;
            });
        }).at(44, () -> t.press(keys.keyUse)).at(48, () -> {
            t.check("a plain wall does not get in the way", mine().guard.stance(), playing() + ", screen " + t.mc.screen);
            t.release(keys.keyUse);
            t.server(p -> {
                p.level().setBlockAndUpdate(ahead(2, 1), Blocks.AIR.defaultBlockState());
                return null;
            });
            foe = t.spawn(EntityType.HUSK, 2, 0, false);
        }).at(52, () -> t.press(keys.keyUse)).at(56, () -> {
            t.check("nor a monster", mine().guard.stance(), playing() + ", screen " + t.mc.screen);
            t.release(keys.keyUse);
        });
    }

    private Scene sneaking() {
        return new Scene("guard-sneak").at(-10, () -> {
            armed(Items.IRON_SWORD);
            off(Items.TORCH);
            t.pitch = 60;
        }).at(-4, () -> t.press(keys.keyShift)).at(0, () -> t.tap(keys.keyUse)).at(5, () -> t.check(
                "crouched, the button places the torch", !mine().guard.stance() && t.server(p -> p.getOffhandItem().isEmpty()), playing()));
    }

    // Streak and critical.

    private Scene critical(String name, Item weapon) {
        return new Scene(name).at(-10, () -> {
            armed(weapon);
            foe = t.spawn(EntityType.HUSK, 2.2, 0, false);
            t.server(p -> {
                foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
                foe.setHealth(200);
                return null;
            });
        }).at(-2, this::charge).at(0, () -> t.press(keys.keyAttack)).during(1, 40, () -> {
            if (mine().combo.active() && mine().combo.hitIndex() == ComboState.CRITICAL) {
                criticalTick++;
                if (criticalTick == 1) {
                    before = t.health(foe);
                    t.release(keys.keyAttack);
                }
                if (List.of(1, 2, 3, 4, 5, 6, 7, 8, 10, 12, 14, 16).contains(criticalTick)) {
                    t.shot(String.format("c%02d", criticalTick));
                }
            }
        }).at(-1, () -> criticalTick = 0).at(45, () -> {
            t.check("holding the click after a full streak gives the critical", criticalTick > 10, criticalTick);
            WeaponKind kind = CombatWeapons.kind(new ItemStack(weapon));
            float wanted = t.server(p -> {
                float amount = (float) p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                        * GuardConfig.critical(kind).hit().damageFraction()
                        * (Abilities.has(p, Ability.DEEP_FINISH) ? 1.5F : 1);
                return net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(foe, amount,
                        CombatDamage.strike(p.level(), p), foe.getArmorValue(), 0);
            });
            t.check("with twice the damage", Math.abs(before - t.health(foe) - wanted) < 0.1F, before - t.health(foe) + " of " + wanted);
            t.check("the streak is spent", streak() == 0, streak());
            t.check("it was heard", t.heard(CombatSounds.CRITICAL_HIT.sound()), "");
        });
    }

    private int criticalTick;

    private Scene criticalWithoutStamina() {
        return new Scene("critical-tired").at(-10, () -> {
            armed(Items.IRON_SWORD);
            t.server(p -> Stamina.spend(p, 14));
        }).at(-2, this::charge).at(0, () -> t.press(keys.keyAttack)).at(1, () -> criticalTick = 0).during(2, 30, () -> {
            if (mine().combo.active() && mine().combo.hitIndex() == ComboState.CRITICAL) {
                criticalTick++;
            }
        }).shots(t, 6).at(31, () -> t.check("without stamina there is no critical", criticalTick == 0 && streak() == 3,
                criticalTick + " " + streak()));
    }

    private Scene criticalCutByDash() {
        return new Scene("critical-dash").at(-10, () -> armed(Items.IRON_SWORD)).at(-2, this::charge)
                .at(0, () -> t.press(keys.keyAttack)).at(11, () -> {
                    t.check("the critical is on its way", mine().combo.hitIndex() == ComboState.CRITICAL && mine().combo.active(), playing());
                    t.release(keys.keyAttack);
                    t.tap(MobilityKeys.DASH);
                }).at(14, () -> t.check("a dash cuts it, and it is not given back", !mine().combo.active() && streak() == 0
                        && playing().equals(MobilityClips.DASH_FORWARD) && t.stamina() < 10, playing() + " " + t.stamina()));
    }

    private Scene streakLost() {
        return new Scene("streak").at(-10, () -> {
            armed(Items.IRON_SWORD);
            foe = t.spawn(EntityType.HUSK, 2, 0, false);
            t.server(p -> {
                foe.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 3));
                return Stamina.spend(p, 6);
            });
        }).at(0, () -> t.tap(keys.keyAttack)).shots(t, 6).at(7, () -> t.check("a hit that connects counts", streak() == 1, streak()))
                .at(8, () -> t.tap(keys.keyAttack)).shots(t, 14).at(16, () -> t.tap(keys.keyAttack)).at(25, () -> {
                    t.check("three charge it", streak() == 3, streak());
                    t.check("and it is heard", t.heard(CombatSounds.CHARGED.sound()), "");
                }).shots(t, 25).at(26, () -> t.server(p -> {
                    p.hurt(p.damageSources().fall(), 1);
                    return null;
                })).at(30, () -> {
                    t.check("a fall does not take it away", streak() == 3, streak());
                    blow(foe);
                }).at(33, () -> t.check("a blow does", streak() == 0, streak())).at(34, this::charge)
                .at(70, () -> t.check("it lasts two seconds", streak() == 3, streak()))
                .at(82, () -> t.check("and no more", streak() == 0, streak())).at(83, () -> {
                    t.orbit(150, 10, 3.6);
                    charge();
                }).shots(t, 88, 92, 96);
    }

    // Blows that someone stops.

    private Scene bounces(String name, float camera) {
        return new Scene(name).at(-10, () -> {
            armed(Items.IRON_SWORD);
            rival = sparring(2);
            rival.answer = BlowResult.BLOCKED;
            if (camera >= 0) {
                t.orbit(camera, 10, 3.8);
            }
        }).at(0, () -> t.tap(keys.keyAttack)).shots(t, 3, 4, 5, 6, 8, 10, 13, 18).at(7, () -> {
            t.check("a guard stops the hit", t.health(rival) == 20 && streak() == 0, t.health(rival));
            t.check("the blade bounces", playing().equals(CombatClips.BOUNCE) && t.heard(CombatSounds.BOUNCE.sound()), playing());
            t.check("it was asked about the first hit", rival.asked.equals(List.of("COMBO NORMAL 0")), rival.asked);
            t.tap(keys.keyAttack);
        }).at(12, () -> t.check("the next hit takes longer", !mine().combo.active(), mine().combo.active()))
                .at(16, () -> t.check("and is the first one again", mine().combo.active() && mine().combo.hitIndex() == 0,
                        mine().combo.active() + " " + mine().combo.hitIndex()));
    }

    private Scene parried() {
        return new Scene("blow-parried").at(-10, () -> {
            armed(Items.IRON_SWORD);
            rival = sparring(2);
            rival.answer = BlowResult.PARRIED;
            t.orbit(140, 10, 3.8);
        }).at(0, () -> t.tap(keys.keyAttack)).shots(t, 3, 4, 6, 9, 12, 16, 20, 24).at(6, () -> {
            t.check("a parry cuts the hit", !mine().combo.active() && playing().equals(CombatClips.REELING) && t.health(rival) == 20, playing());
            t.press(keys.keyUse);
        }).at(9, () -> t.check("without guard for a moment", !mine().guard.stance(), mine().guard.stance()))
                .at(15, () -> t.check("which passes", mine().guard.stance(), mine().guard.stance()));
    }

    private Scene spellsAsk() {
        return new Scene("blow-spells").at(-10, () -> {
            rival = sparring(4);
            rival.answer = BlowResult.BLOCKED;
        }).at(0, () -> t.tap(SorceryKeys.BOLT)).at(12, () -> t.check("a bolt asks and is stopped",
                rival.asked.equals(List.of("BOLT NORMAL 0")) && t.health(rival) == 20, rival.asked + " " + t.health(rival)))
                .shots(t, 4, 6).at(20, () -> t.press(SorceryKeys.BOLT)).at(60, () -> t.release(SorceryKeys.BOLT)).at(72, () -> {
                    t.check("so does a charged one", rival.asked.contains("CHARGED_BOLT NORMAL 0"), rival.asked);
                    t.server(p -> {
                        rival.setPos(t.x, t.y, t.z + 2);
                        return null;
                    });
                }).at(80, () -> t.tap(SorceryKeys.REPULSION)).at(90, () -> t.check("and the repulsion",
                        rival.asked.contains("REPULSION NORMAL 0") && t.health(rival) == 20, rival.asked));
    }

    /** The guard with a real press, far from the edge: a parry too late is a block. */
    private Scene late() {
        return new Scene("parry-late").at(-10, () -> {
            armed(Items.IRON_SWORD);
            rival = sparring(2);
        }).at(0, () -> t.press(keys.keyUse)).at(12, () -> {
            blow(rival);
            t.check("too late to parry, in time to block", rival.parried == 0 && playerHealth() == 20 && t.stamina() < 15,
                    rival.parried + " " + t.stamina());
        });
    }

    /** The client counts a few ticks more than the server: what it asks for is still granted. */
    private Scene slack() {
        return new Scene("stamina-slack").at(0, () -> {
            // Only the server's: the client still sees enough.
            t.server(p -> Stamina.state(p).spend(13.75F, dev.doomforge.config.ServerConfig.stamina()));
            t.tap(MobilityKeys.DASH);
        }).at(8, () -> t.check("a dash a moment short of stamina is granted", t.stamina() == 0
                && playing().equals(MobilityClips.DASH_FORWARD), t.stamina() + " " + playing()));
    }
}
