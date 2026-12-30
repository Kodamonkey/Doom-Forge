package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.grave.Graves;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.murk.core.Blotch;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.ProgressRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Where two parts of the mod meet: each was built and played without the other. */
final class TieScenes {
    private static final BlockPos FORGE = new BlockPos(0, 0, 3);
    private final Playtest t;
    private Mob foe;
    private boolean raised;
    private int parriedAt;
    private float before;

    TieScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return Scene.tagged("mundo", "c0", List.of(parry().tags("core"), death(), forgeInTheMurk()));
    }

    /** A real zombie, its own warned blow, a parry in time and the critical that it earns. */
    private Scene parry() {
        return new Scene("tie-parry").at(-10, () -> {
            raised = false;
            parriedAt = 0;
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.server(p -> {
                p.serverLevel().setDayTime(18000);
                return null;
            });
            t.orbit(120, 12, 4);
        }).at(0, () -> {
            foe = t.spawn(EntityType.ZOMBIE, 2.2, 0, true);
            t.server(p -> {
                foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60);
                foe.setHealth(60);
                foe.setTarget(p);
                return null;
            });
        }).during(1, 70, () -> {
            FoeMove move = t.mc.level.getEntity(foe.getId()) instanceof Mob seen ? FoeMove.of(seen) : null;
            if (!raised && move != null && !move.staggered() && move.elapsed(foe, 0) >= move.windup() - 4
                    && move.phase(foe, 0) == StrikePhase.WINDUP) {
                raised = true;
                t.press(t.mc.options.keyUse);
            }
            if (raised && parriedAt == 0 && t.server(p -> Stagger.active(foe))) {
                parriedAt = 1;
                t.shot("parried");
                t.release(t.mc.options.keyUse);
                t.check("the parry costs no health", t.server(p -> p.getHealth()) == 20, t.server(p -> p.getHealth()));
                t.check("and fills the streak", CombatAttachments.streak(t.player()) == 3 || t.server(p ->
                        CombatAttachments.streak(p)) == 3, CombatAttachments.streak(t.player()));
                before = t.health(foe);
            } else if (parriedAt > 0) {
                parriedAt++;
                if (parriedAt == 6) {
                    t.press(t.mc.options.keyAttack);
                }
                if (parriedAt == 10 || parriedAt == 14 || parriedAt == 18) {
                    t.shot("after" + parriedAt);
                }
                if (parriedAt == 26) {
                    t.release(t.mc.options.keyAttack);
                    float took = before - t.health(foe);
                    t.check("the critical reaches the staggered zombie", took > 9, took);
                }
            }
        }).at(71, () -> {
            t.release(t.mc.options.keyUse);
            t.release(t.mc.options.keyAttack);
            t.check("the blow of a zombie can be parried", parriedAt > 0, raised);
        });
    }

    private int carried(Item item) {
        return t.server(p -> p.getInventory().countItem(item));
    }

    /** The flask and the guide ember come back with the player; everything else waits in the tombstone. Nothing twice. */
    private Scene death() {
        Item flask = ProgressRegistry.EMBER_FLASK.get();
        Item guide = ProgressRegistry.GUIDE_EMBER.get();
        return new Scene("tie-death").at(-8, () -> {
            t.give(0, new ItemStack(Items.DIRT, 5));
            t.give(4, new ItemStack(flask));
            t.give(6, new ItemStack(guide));
            t.server(p -> {
                p.teleportTo(p.serverLevel(), t.x, t.y, t.z + 30, 0, 0);
                return null;
            });
        }).at(0, () -> t.server(p -> {
            p.kill();
            return null;
        })).at(8, () -> t.player().respawn()).at(20, () -> {
            t.mc.setScreen(null);
            t.mc.gui.getChat().clearMessages(true);
            t.check("one flask and one guide ember come back", carried(flask) == 1 && carried(guide) == 1,
                    carried(flask) + " " + carried(guide));
            t.check("the rest does not", carried(Items.DIRT) == 0, carried(Items.DIRT));
            t.check("there is one tombstone", t.server(p -> Graves.of(p).all().size()) == 1, "");
            t.server(p -> {
                Vec3 at = Graves.of(p).all().get(0).spot().at();
                p.teleportTo(p.serverLevel(), at.x, at.y, at.z, 0, 0);
                return null;
            });
        }).at(34, () -> {
            t.check("it gives back the rest and no second flask", carried(Items.DIRT) == 5 && carried(flask) == 1
                    && carried(guide) == 1, carried(Items.DIRT) + " " + carried(flask) + " " + carried(guide));
            t.check("and it is gone", t.server(p -> Graves.of(p).all().isEmpty()), "");
        });
    }

    private BlockPos forge() {
        return BlockPos.containing(t.x, t.y, t.z).offset(FORGE);
    }

    private double fog(double ahead) {
        return t.server(p -> Murk.at(p.serverLevel(), t.x, t.y + 1, t.z + ahead));
    }

    /** Lighting a forge inside the Murk drives it back, on the server and for whoever looks. */
    private Scene forgeInTheMurk() {
        return new Scene("tie-forge-murk").at(-12, () -> {
            t.server(p -> {
                MurkWorld.reset(p.server);
                MurkWorld.force(p.server, new Blotch(t.x, t.z, 120, t.y - 24, t.y + 20));
                p.serverLevel().setBlockAndUpdate(forge(), ProgressRegistry.FORGE.get().defaultBlockState()
                        .setValue(ForgeBlock.LIT, false));
                return null;
            });
            t.pitch = 24;
        }).at(40, () -> {
            t.check("there is Murk at the cold forge", fog(0) > 0.9, fog(0));
            t.shot("cold");
        }).at(42, () -> t.tap(t.mc.options.keyUse)).at(46, () -> t.shot("lighting")).at(90, () -> {
            t.check("a lit forge drives it back", fog(0) == 0 && fog(35) == 0, fog(0) + " " + fog(35));
            t.check("but not everywhere", fog(70) > 0.9, fog(70));
            t.check("the client agrees", Murk.at(t.mc.level, t.x, t.y + 1, t.z) == 0
                    && Murk.at(t.mc.level, t.x, t.y + 1, t.z + 70) > 0.9, "");
        }).at(120, () -> {
            t.mc.setScreen(null);
            t.pitch = 5;
        }).at(150, () -> t.shot("clear")).at(152, () -> t.server(p -> {
            p.serverLevel().removeBlock(forge(), false);
            return null;
        })).at(156, () -> {
            t.check("without the forge it comes back", fog(0) > 0.9, fog(0));
            t.server(p -> {
                MurkWorld.reset(p.server);
                return null;
            });
        });
    }
}
