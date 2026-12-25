package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.compat.epicfight.EpicFightBridge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.lwjgl.glfw.GLFW;

/** Everything the mod does that a player can see. Add a scene with every new feature. */
final class Scenes {
    private final Playtest t;
    private final Options keys;
    private Mob a;
    private Mob b;
    private Mob c;
    private Arrow arrow;
    private Vec3 from;
    private double peak;
    private float before;

    Scenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        return List.of(epicFightQuiet(), comboFirstPerson(), comboThirdPerson(), comboArmor(), comboLeftHanded(),
                comboCrouching(), comboStrafing(), comboStartsOver(), comboSparesFriends(), comboRightAfterDrawing(), swordOnBlocks(),
                swordFromMining(), swordInCreative(), dashGround(), dashCutsHit(), doubleJump(), dashAir(), boltTap(),
                boltCharged(), boltCancelledThenSword(), repulsion(), repulsionCutsHit(), aegis(), bars(),
                deathResets(), combatOff());
    }

    private Scene epicFightQuiet() {
        return new Scene("epicfight-quiet").at(0, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.tap(GLFW.GLFW_KEY_R);
        }).at(5, () -> t.tap(GLFW.GLFW_KEY_R)).at(12, () -> {
            t.check("R does not enter battle mode", !EpicFightBridge.isBattleMode(t.player()), "");
            t.check("camera stays in first person", keys.getCameraType().isFirstPerson(), keys.getCameraType());
        }).shots(t, 12);
    }

    /** Sword in hand, a husk ahead if asked, and clicks for exactly one whole combo. */
    private Scene combo(String name, boolean husk) {
        Scene s = new Scene(name).at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            a = husk ? t.spawn(EntityType.HUSK, 2.3, 0, false) : null;
        }).during(0, 14, this::click).shots(t, 0, 2, 3, 4, 6, 9, 11, 12, 14, 17, 20, 22, 24, 27, 32);
        return s;
    }

    private void click() {
        t.tap(keys.keyAttack);
    }

    private ComboState combo() {
        return CombatAttachments.data(t.player()).combo;
    }

    private Scene comboFirstPerson() {
        return combo("combo-1st", true).at(33, () -> {
            float hp = t.health(a);
            t.check("three hits take 4.5, 4.5 and 6.6, less armor", hp > 4 && hp < 5.5, hp);
            int used = t.server(p -> p.getMainHandItem().getDamageValue());
            t.check("one durability per hit", used == 3, used);
        });
    }

    private Scene comboThirdPerson() {
        return combo("combo-3rd", false).at(-9, () -> t.orbit(140, 8, 3.8));
    }

    private Scene comboArmor() {
        return combo("combo-armor", false).at(-9, () -> {
            t.view(CameraType.THIRD_PERSON_FRONT);
            t.server(p -> {
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                return null;
            });
        });
    }

    private Scene comboLeftHanded() {
        return combo("combo-left", false).at(-9, () -> t.mainHand(HumanoidArm.LEFT));
    }

    private Scene comboCrouching() {
        return combo("combo-crouch", false).at(-9, () -> {
            t.view(CameraType.THIRD_PERSON_FRONT);
            t.press(keys.keyShift);
        });
    }

    private Scene comboStrafing() {
        return combo("combo-strafe", false).at(-9, () -> t.view(CameraType.THIRD_PERSON_BACK))
                .at(-6, () -> t.press(keys.keyLeft)).at(20, () -> {
                    float off = Math.abs(net.minecraft.util.Mth.wrapDegrees(t.player().yBodyRot - t.player().getYHeadRot()));
                    t.check("the body faces the crosshair while strafing", off < 1, off);
                });
    }

    private Scene comboStartsOver() {
        return new Scene("combo-restart").at(-10, () -> t.give(0, new ItemStack(Items.IRON_SWORD))).at(0, this::click)
                .at(6, this::click).at(14, () -> t.check("a kept click plays hit 2", combo().hitIndex() == 1, combo().hitIndex()))
                .at(32, this::click).at(35, () -> t.check("after a pause the combo starts over",
                        combo().active() && combo().hitIndex() == 0, combo().hitIndex()));
    }

    private Scene comboSparesFriends() {
        return new Scene("combo-friends").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            Wolf wolf = t.spawn(EntityType.WOLF, 1.5, 1.4, false);
            t.server(p -> {
                wolf.tame(p);
                return null;
            });
            a = wolf;
            b = t.spawn(EntityType.VILLAGER, 1.5, -1.4, false);
        }).at(0, this::click).shots(t, 3).at(12, () -> {
            t.check("own wolf untouched", t.health(a) == a.getMaxHealth(), t.health(a));
            t.check("villager untouched", t.health(b) == b.getMaxHealth(), t.health(b));
        });
    }

    private BlockPos ahead(int up) {
        return BlockPos.containing(t.x, t.y + up, t.z + 2);
    }

    private void put(BlockPos pos, Block block) {
        t.server(p -> p.serverLevel().setBlockAndUpdate(pos, block.defaultBlockState()));
    }

    private boolean isAir(BlockPos pos) {
        return t.server(p -> p.serverLevel().getBlockState(pos).isAir());
    }

    /** The hand must stay in view although drawing a weapon lowers it. */
    private Scene comboRightAfterDrawing() {
        return new Scene("combo-after-drawing").at(-10, () -> t.give(1, new ItemStack(Items.IRON_SWORD)))
                .at(0, () -> t.tap(keys.keyHotbarSlots[1])).at(1, this::click).shots(t, 2, 3, 4, 5, 6, 7, 8, 9);
    }

    private Scene swordOnBlocks() {
        return new Scene("sword-blocks").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            put(ahead(1), Blocks.STONE);
        }).at(0, () -> t.press(keys.keyAttack)).shots(t, 6).at(12, () -> {
            t.check("a sword does not mine stone", !t.mc.gameMode.isDestroying() && !isAir(ahead(1)), "");
            t.release(keys.keyAttack);
            put(ahead(1), Blocks.COBWEB);
        }).at(16, () -> t.press(keys.keyAttack)).at(36, () -> {
            t.check("a sword cuts cobweb", isAir(ahead(1)), "");
            t.release(keys.keyAttack);
            t.server(p -> {
                DoorBlock.class.cast(Blocks.OAK_DOOR).setPlacedBy(p.serverLevel(), ahead(0),
                        Blocks.OAK_DOOR.defaultBlockState(), p, ItemStack.EMPTY);
                p.serverLevel().setBlockAndUpdate(ahead(0), Blocks.OAK_DOOR.defaultBlockState());
                return null;
            });
        }).at(42, () -> t.tap(keys.keyUse)).shots(t, 45).at(47, () -> t.check("a door opens with the sword in hand",
                t.server(p -> p.serverLevel().getBlockState(ahead(1)).getValue(DoorBlock.OPEN)), ""));
    }

    private Scene swordFromMining() {
        return new Scene("sword-from-mining").at(-10, () -> {
            t.give(0, new ItemStack(Items.WOODEN_PICKAXE));
            t.give(1, new ItemStack(Items.IRON_SWORD));
            put(ahead(1), Blocks.OBSIDIAN);
        }).at(0, () -> t.press(keys.keyAttack)).at(8, () -> {
            t.check("the pickaxe mines", t.mc.gameMode.isDestroying(), "");
            t.tap(keys.keyHotbarSlots[1]);
        }).at(13, () -> t.check("mining stops with the sword", !t.mc.gameMode.isDestroying(), "")).at(16, () -> {
            t.release(keys.keyAttack);
            t.tap(keys.keyHotbarSlots[0]);
        }).at(24, () -> {
            t.tap(keys.keyHotbarSlots[1]);
            click();
        }).at(26, () -> t.check("a click in the tick of the change counts", combo().active(), ""));
    }

    private Scene swordInCreative() {
        return new Scene("sword-creative").at(-10, () -> {
            t.server(p -> p.setGameMode(GameType.CREATIVE));
            t.give(0, new ItemStack(Items.IRON_SWORD));
            put(ahead(0), Blocks.SHORT_GRASS);
            t.pitch = 38;
        }).at(0, this::click).at(3, () -> t.check("strikes at grass in creative", combo().active() && !isAir(ahead(0)),
                t.mc.hitResult.getType()));
    }

    private Scene dashGround() {
        return new Scene("dash-ground").at(-8, () -> t.orbit(120, 8, 3.8)).at(0, () -> {
            from = t.player().position();
            t.tap(MobilityKeys.DASH);
        }).shots(t, 1, 2, 4, 6, 7, 8, 10, 12).at(3, () -> t.check("the server protects during the dash",
                t.server(p -> MobilityAttachments.state(p).invulnerableAt(p.level().getGameTime())), "")).at(14, () -> {
                    double gone = t.player().position().subtract(from).horizontalDistance();
                    t.check("the dash moves the player", gone > 2.5, gone);
                });
    }

    private Scene dashCutsHit() {
        return new Scene("dash-cuts-hit").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            a = t.spawn(EntityType.HUSK, 2.3, 0, false);
        }).at(0, this::click).at(1, () -> {
            t.press(keys.keyLeft);
            t.tap(MobilityKeys.DASH);
        }).at(10, () -> t.check("a hit cut by a dash does no damage", t.health(a) == 20, t.health(a)));
    }

    private Scene doubleJump() {
        return new Scene("double-jump").at(-8, () -> t.orbit(120, 8, 3.8)).at(0, () -> {
            peak = 0;
            t.tap(keys.keyJump);
        }).during(0, 24, () -> peak = Math.max(peak, t.player().getY() - t.y)).at(8, () -> t.tap(keys.keyJump))
                .shots(t, 2, 5, 8, 9, 10, 12, 14, 16, 18, 20, 22, 23).at(24, () -> t.check("higher than a single jump (1.25)", peak > 1.7, peak));
    }

    private Scene dashAir() {
        return new Scene("dash-air").at(0, () -> t.tap(keys.keyJump)).at(6, () -> {
            from = t.player().position();
            t.tap(MobilityKeys.DASH);
        }).at(9, () -> {
            int used = MobilityAttachments.state(t.player()).airDashesUsed();
            t.check("counts as an air dash", used == 1, used);
        }).at(16, () -> {
            double gone = t.player().position().subtract(from).horizontalDistance();
            t.check("the air dash moves the player", gone > 2.5, gone);
        }).at(24, () -> { });
    }

    private Scene boltTap() {
        return new Scene("bolt-tap").at(-10, () -> {
            t.pitch = 2;
            a = t.spawn(EntityType.HUSK, 10, 0, false);
        }).at(0, () -> t.tap(SorceryKeys.BOLT)).shots(t, 2, 4, 6).at(4, () -> {
            float e = t.essence();
            t.check("costs 15 essence, 1 more for the tick it was held", e > 83 && e < 87, e);
        }).at(24, () -> {
            before = 20 - t.health(a);
            t.check("hurts at ten blocks", before > 3 && before < 7, before);
        });
    }

    private Scene boltCharged() {
        return new Scene("bolt-charged").at(-10, () -> {
            t.pitch = 2;
            a = t.spawn(EntityType.HUSK, 10, 0, false);
        }).at(0, () -> t.press(SorceryKeys.BOLT)).shots(t, 4, 12, 22, 27).at(24, () -> t.release(SorceryKeys.BOLT))
                .at(46, () -> {
                    float lost = 20 - t.health(a);
                    t.check("a full charge hurts more", lost > 8, lost);
                });
    }

    private Scene boltCancelledThenSword() {
        return new Scene("bolt-cancelled").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            a = t.spawn(EntityType.HUSK, 2.3, 0, false);
        }).at(0, () -> t.press(SorceryKeys.BOLT)).at(6, () -> t.mc.setScreen(new InventoryScreen(t.player())))
                .at(9, () -> {
                    t.mc.setScreen(null);
                    t.release(SorceryKeys.BOLT);
                }).at(12, this::click).at(20, () -> {
                    t.check("the sword hits right after a cancelled charge", t.health(a) < 20, t.health(a));
                    t.check("a cancelled charge is free", t.essence() == 100, t.essence());
                });
    }

    private Scene repulsion() {
        return new Scene("repulsion").at(-10, () -> {
            t.view(CameraType.THIRD_PERSON_BACK);
            a = t.spawn(EntityType.HUSK, 2, 0, true);
            b = t.spawn(EntityType.HUSK, 1, 2, true);
            Wolf wolf = t.spawn(EntityType.WOLF, 0, -2, true);
            t.server(p -> {
                wolf.tame(p);
                wolf.setOrderedToSit(true);
                return null;
            });
            c = wolf;
        }).at(0, () -> t.tap(SorceryKeys.REPULSION)).shots(t, 2, 4, 8).at(10, () -> {
            double near = t.server(p -> Math.min(a.distanceTo(p), b.distanceTo(p)));
            t.check("throws enemies away", near > 3, near);
            t.check("own wolf unharmed", t.health(c) == c.getMaxHealth(), t.health(c));
            t.check("costs 30 essence", t.essence() < 73, t.essence());
        });
    }

    private Scene repulsionCutsHit() {
        return new Scene("repulsion-cuts-hit").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            a = t.spawn(EntityType.HUSK, 2.3, 0, false);
        }).at(0, this::click).at(1, () -> t.tap(SorceryKeys.REPULSION)).at(10, () -> {
            float lost = 20 - t.health(a);
            t.check("only the spell hurts, not the cut hit", lost < 4, lost);
        });
    }

    private Scene aegis() {
        return new Scene("aegis").at(-10, () -> {
            t.view(CameraType.THIRD_PERSON_BACK);
            a = t.spawn(EntityType.SKELETON, 9, 0, false);
        }).at(0, () -> t.tap(SorceryKeys.AEGIS)).at(3, () -> {
            t.check("raised on the server", t.server(p -> SorceryAttachments.state(p).aegisActive()), "");
            shoot(7, -1.6);
        }).shots(t, 3, 6, 9).at(12, () -> {
            float hp = t.server(p -> p.getHealth());
            t.check("an arrow from the front does no harm", hp == 20, hp);
            boolean back = t.server(p -> arrow.isRemoved() || arrow.getZ() > p.getZ() + 0.5);
            t.check("the arrow does not get through", back, "");
        }).at(30, () -> shoot(-7, 1.6)).at(45, () -> {
            float hp = t.server(p -> p.getHealth());
            t.check("without it, an arrow in the back hurts", hp < 20, hp);
        });
    }

    private void shoot(double ahead, double speed) {
        t.server(p -> {
            arrow = new Arrow(EntityType.ARROW, p.serverLevel());
            arrow.setOwner(a);
            arrow.setPos(p.getX(), p.getY() + 1.2, p.getZ() + ahead);
            arrow.shoot(0, 0.04, speed, (float) Math.abs(speed), 0);
            p.serverLevel().addFreshEntity(arrow);
            return null;
        });
    }

    private Scene bars() {
        return new Scene("bars").at(-10, () -> t.server(p -> {
            SorceryAttachments.state(p).setEssence(40);
            p.syncData(SorceryAttachments.STATE);
            return null;
        })).at(0, () -> t.tap(MobilityKeys.DASH)).shots(t, 4, 10);
    }

    private Scene deathResets() {
        return new Scene("death").at(-10, () -> t.give(0, new ItemStack(Items.IRON_SWORD))).at(0, this::click)
                .at(1, () -> t.server(p -> {
                    SorceryAttachments.state(p).setEssence(40);
                    Stamina.spend(p, 15);
                    p.kill();
                    return null;
                })).at(8, () -> t.player().respawn()).at(20, () -> {
                    t.mc.setScreen(null);
                    t.check("alive again with full essence", t.player().isAlive() && t.essence() == 100, t.essence());
                    t.check("and full stamina", t.stamina() == 15 && t.staminaShown() == 15,
                            t.stamina() + " " + t.staminaShown());
                    t.give(0, new ItemStack(Items.IRON_SWORD));
                }).at(28, this::click).at(31, () -> t.check("the combo works after dying", combo().active(), ""))
                .at(40, () -> { });
    }

    private void combatEnabled(boolean on) {
        ModConfigSpec.BooleanValue value = ServerConfig.SPEC.getValues().get("combat.combatEnabled");
        value.set(on);
    }

    private Scene combatOff() {
        return new Scene("combat-off").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            combatEnabled(false);
        }).at(0, () -> t.tap(GLFW.GLFW_KEY_R)).at(10, () -> t.check("R enters Epic Fight's battle mode again",
                EpicFightBridge.isBattleMode(t.player()), "")).shots(t, 10).at(12, () -> combatEnabled(true))
                .at(24, () -> t.check("turning the combo on leaves battle mode", !EpicFightBridge.isBattleMode(t.player()), ""))
                .shots(t, 24);
    }
}
