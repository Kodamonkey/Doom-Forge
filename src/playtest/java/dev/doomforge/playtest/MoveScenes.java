package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.AimReticle;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.progress.Abilities;
import dev.doomforge.stamina.Stamina;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Wall jump, glide, dash jump and the shoulder camera. */
final class MoveScenes {
    private final Playtest t;
    private final Options keys;
    private Vec3 from;
    private double peak;
    private double fastest;
    private boolean seen;
    private double tooFast;
    private int opened;
    private int count;
    private float before;
    private Mob mob;
    private RemotePlayer other;
    private final List<String> trail = new ArrayList<>();

    MoveScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        return Scene.tagged("altura", "c0", List.of(wall("wall-side", 90, 1, 0, null, MobilityClips.WALL_JUMP_RIGHT),
                wall("wall-front", 90, 0, 1, keys -> t.press(keys.keyUp), MobilityClips.WALL_JUMP_BACK),
                wall("wall-behind", 90, 0, -1, null, MobilityClips.WALL_JUMP_FORWARD),
                sameWall(), shaft(), wallEarly(), ledge(), dashIntoWall(), notLearned(),
                glide("glide-behind", 0, 12, 6), glide("glide-side", 90, 5, 6), glide("glide-front", 200, 5, 6),
                glide("glide-above", 30, 60, 6), glideFirstPerson(), glideTurns(), glideLetGo(), glideCatch(),
                glideDash(), glideHit(), glideHurt(), glideLong(), glideStamina(), glideRefused(), glideOthers(), heldFromTheGround(),
                quickFeet().tags("core"), dashJump(), dashJumpEarly(), dashJumpStanding(), chain("move-chain", 90, 8, 9), chain("move-chain-behind", 0, 14, 8),
                elytra(), creative(), water(), ladder(),
                shoulder().tags("core"), shoulderWall().tags("core"), shoulderFront().tags("core"), aim("aim-near", 3).tags("core"),
                aim("aim-far", 14).tags("core"), aimBlock().tags("core")));
    }

    // Help

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState block) {
        t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(x0, y0, z0), feet.offset(x1, y1, z1))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, block));
            return null;
        });
    }

    private void bricks(int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(x0, y0, z0, x1, y1, z1, Blocks.STONE_BRICKS.defaultBlockState());
    }

    private void lift(double height) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + height, t.z, 0, 0);
            return null;
        });
    }

    private MobilityState state() {
        return MobilityAttachments.state(t.player());
    }

    private MobilityState serverState() {
        return t.server(MobilityAttachments::state);
    }

    private boolean gliding() {
        return state().gliding();
    }

    private String playing() {
        return PlayerAnimations.get(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }

    private double height() {
        return t.player().getY() - t.y;
    }

    /** Blocks moved in the last tick. */
    private double pace() {
        return Math.hypot(t.player().getX() - t.player().xo, t.player().getZ() - t.player().zo);
    }

    private double sink() {
        return t.player().getY() - t.player().yo;
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private Scene track(Scene s, int from, int to) {
        return s.at(from, () -> {
            peak = 0;
            fastest = 0;
        }).during(from, to, () -> {
            peak = Math.max(peak, height());
            fastest = Math.max(fastest, pace());
        });
    }

    // Wall jump

    /** Jump, and jump again against a wall on that side of the player, who looks ahead all the time. */
    private Scene wall(String name, float yaw, int dx, int dz, Consumer<Options> hold, String clip) {
        return track(new Scene(name).at(-10, () -> {
            t.orbit(yaw + 90 * Math.abs(dx), 5, 5);
            bricks(dx == 0 ? -1 : dx, 0, dz == 0 ? -1 : dz, dx == 0 ? 1 : dx, 4, dz == 0 ? 1 : dz);
        }).at(-1, () -> {
            from = t.player().position();
            if (hold != null) hold.accept(keys);
            t.tap(keys.keyJump);
        }).at(6, () -> t.tap(keys.keyJump)), 0, 20).at(8, () -> {
            t.check("plays its clip", playing().equals(clip), playing());
            t.check("both sides count it", state().wallJumpsUsed() == 1 && serverState().wallJumpsUsed() == 1,
                    state().wallJumpsUsed() + " " + serverState().wallJumpsUsed());
            t.check("the double jump is still there", state().airJumpsUsed() == 0, state().airJumpsUsed());
            t.check("costs one", t.stamina() == 14 && t.staminaShown() == 14, t.stamina() + " " + t.staminaShown());
        }).at(14, () -> {
            Vec3 gone = t.player().position().subtract(from);
            double out = -gone.x * dx - gone.z * dz;
            t.check("away from the wall, whatever key is held", out > 0.9, f(out));
            t.check("and up", peak > 1.7, f(peak));
        }).at(27, () -> { }).shots(t, 5, 6, 7, 8, 9, 10, 12, 14, 16, 18, 20, 22);
    }

    private Scene sameWall() {
        return new Scene("wall-same").at(-10, () -> {
            t.orbit(0, 5, 5);
            bricks(1, 0, -1, 1, 5, 1);
        }).at(-1, () -> {
            t.press(keys.keyLeft);
            t.tap(keys.keyJump);
        }).at(6, () -> t.tap(keys.keyJump)).at(18, () -> {
            t.check("came back to the wall", t.player().getX() > t.x - 0.2, f(t.player().getX() - t.x));
            t.tap(keys.keyJump);
        }).at(20, () -> t.check("the second time in a row it is a double jump",
                state().wallJumpsUsed() == 1 && state().airJumpsUsed() == 1,
                state().wallJumpsUsed() + " " + state().airJumpsUsed())).at(34, () -> { });
    }

    /** Two walls two blocks apart: three wall jumps, and the double jump on top. */
    private Scene shaft() {
        Scene s = track(new Scene("wall-shaft").at(-10, () -> {
            t.orbit(180, 0, 7);
            bricks(1, 0, -1, 1, 5, 1);
            bricks(-2, 0, -1, -2, 5, 1);
            fill(1, 6, -1, 1, 9, 1, Blocks.STONE_BRICKS.defaultBlockState());
            fill(-2, 6, -1, -2, 9, 1, Blocks.STONE_BRICKS.defaultBlockState());
        }).at(-1, () -> t.tap(keys.keyJump)), 0, 60);
        s.at(5, () -> {
            count = 0;
            opened = 0;
        }).during(6, 44, () -> {
            count = Math.max(count, state().wallJumpsUsed());
            opened = Math.max(opened, state().airJumpsUsed());
            // As a player would: again on reaching the other side.
            double x = t.player().getX() - t.x;
            boolean left = state().wallJumpsUsed() % 2 == 0;
            if (state().wallJumpsUsed() < 3 && (left ? x > -0.08 : x < -0.92)) {
                t.tap(keys.keyJump);
            } else if (state().wallJumpsUsed() == 3 && state().airJumpsUsed() == 0 && sink() < 0) {
                t.tap(keys.keyJump);
            }
        });
        return s.at(45, () -> {
            t.check("three wall jumps and a double jump", count == 3 && opened == 1, count + " " + opened);
            t.check("climbs", peak > 4.5, f(peak));
        }).at(80, () -> {
            t.check("not for ever", t.player().onGround(), f(height()));
            fill(-2, 0, -1, 1, 9, 1, Blocks.AIR.defaultBlockState());
        }).shots(t, 6, 8, 11, 14, 17, 20, 23, 26, 29, 32, 36, 40);
    }

    /** Pressed on the way to the wall, a little too early, with the double jump already used. */
    private Scene wallEarly() {
        return new Scene("wall-early").at(-10, () -> bricks(2, 0, -2, 2, 5, 2)).at(-1, () -> {
            t.tap(keys.keyJump);
            t.press(keys.keyLeft);
        }).at(0, () -> MobilityAttachments.state(t.player()).applyRejection(state().flight() + 1, 1, 0, 0)).at(1, () -> {
            state().applyRejection(state().flight(), 1, 0, 0);
            count = 0;
        }).during(2, 9, () -> {
            double gap = t.x + 1.5 - 0.3 - t.player().getX();
            if (count == 0 && gap < 0.75) {
                count = 1;
                t.check("still too far", gap > 0.3, f(gap));
                t.tap(keys.keyJump);
            }
        }).at(14, () -> t.check("the wall jump comes out on touching the wall", state().wallJumpsUsed() == 1,
                state().wallJumpsUsed())).at(24, () -> { });
    }

    /** One block is something to get on top of, not a wall. */
    private Scene ledge() {
        return track(new Scene("wall-ledge").at(-10, () -> bricks(-1, 0, 1, 1, 1, 6)).at(-1, () -> {
            t.press(keys.keyUp);
            t.tap(keys.keyJump);
        }).at(7, () -> t.tap(keys.keyJump)), 0, 20).at(9, () -> t.check("a double jump, not a wall jump",
                state().airJumpsUsed() == 1 && state().wallJumpsUsed() == 0,
                state().airJumpsUsed() + " " + state().wallJumpsUsed()))
                .at(22, () -> t.check("gets on top of two blocks", height() > 1.9 && t.player().onGround(), f(height())));
    }

    private Scene dashIntoWall() {
        return new Scene("wall-dash").at(-10, () -> {
            t.orbit(90, 5, 6);
            bricks(-1, 0, 5, 1, 5, 5);
        }).at(-1, () -> t.tap(keys.keyJump)).at(5, () -> t.tap(MobilityKeys.DASH)).during(7, 11, () -> {
            if (t.player().horizontalCollision && state().wallJumpsUsed() == 0) t.tap(keys.keyJump);
        }).at(13, () -> t.check("a dash into a wall and off it, without waiting", state().wallJumpsUsed() == 1
                && t.player().getDeltaMovement().z < -0.1, state().wallJumpsUsed() + " " + t.player().getDeltaMovement()))
                .shots(t, 4, 6, 8, 9, 10, 11, 13, 16).at(28, () -> { });
    }

    /** Without the abilities, nothing but the dash on the ground. */
    private Scene notLearned() {
        return track(new Scene("move-not-learned").at(-10, () -> {
            FactsReader.knows = (player, ability) -> false;
            bricks(1, 0, -1, 1, 5, 1);
        }).at(-1, () -> t.tap(keys.keyJump)).at(5, () -> t.press(keys.keyJump)), 0, 11).at(8, () -> {
            t.check("no jump in the air", state().wallJumpsUsed() == 0 && state().airJumpsUsed() == 0, "");
            t.tap(MobilityKeys.DASH);
        }).at(9, () -> t.check("no dash in the air", state().airDashesUsed() == 0 && playing().equals("none"), playing()))
                .at(11, () -> {
                    t.release(keys.keyJump);
                    t.check("a plain jump", peak < 1.3 && !gliding(), f(peak));
                    t.check("nothing spent", t.stamina() == 15, t.stamina());
                }).at(18, () -> {
                    from = t.player().position();
                    t.tap(MobilityKeys.DASH);
                }).at(28, () -> {
                    FactsReader.knows = Abilities::has;
                    double gone = t.player().position().subtract(from).horizontalDistance();
                    t.check("everybody dashes on the ground", gone > 2.5, f(gone));
                });
    }

    // Glide

    /** Up there and falling: a double jump, and the key stays down. */
    private Scene fly(Scene s, double height) {
        return s.at(-2, () -> lift(height)).at(4, () -> t.press(keys.keyJump));
    }

    private Scene glide(String name, float yaw, float pitch, double distance) {
        return fly(new Scene(name).at(-10, () -> t.orbit(yaw, pitch, distance)).at(-1, () -> before = t.stamina()), 9)
                .at(8, () -> t.check("not while going up", !gliding(), "")).at(22, () -> {
                    t.check("the wings are open on both sides", gliding() && serverState().gliding(), gliding());
                    t.check("hangs from them", playing().equals(MobilityClips.GLIDE), playing());
                }).at(34, () -> {
                    t.check("falls 0.12", Math.abs(sink() + 0.12) < 0.001, f(sink()));
                    t.check("goes on at 0.42 with no key", Math.abs(pace() - 0.42) < 0.01, f(pace()));
                }).at(35, () -> before = t.stamina()).at(55, () -> {
                    float used = before - t.stamina();
                    t.check("costs 1.5 per second", used > 1.3 && used < 1.7, used);
                }).at(66, () -> t.release(keys.keyJump)).shots(t, 12, 14, 16, 18, 20, 24, 30, 36, 44, 58, 67, 68)
                .at(75, () -> {
                    float hp = t.server(p -> p.getHealth());
                    t.check("lands unharmed", hp == 20 && t.player().onGround(), hp + " " + t.player().onGround());
                });
    }

    private Scene glideFirstPerson() {
        return fly(new Scene("glide-1st").at(-10, () -> t.give(0, new ItemStack(Items.IRON_SWORD))), 9)
                .shots(t, 6, 13, 15, 17, 19, 24, 32, 40).at(41, () -> t.pitch = 40).shots(t, 43)
                .at(44, () -> t.pitch = -20).shots(t, 46).at(47, () -> {
                    t.pitch = 10;
                    t.release(keys.keyJump);
                }).shots(t, 48, 50).at(70, () -> { });
    }

    private Scene glideTurns() {
        return fly(new Scene("glide-turns").at(-10, () -> t.orbit(0, 12, 6)), 12).at(20, () -> t.press(keys.keyLeft))
                .at(32, () -> t.check("goes where the keys say", t.player().getX() - t.player().xo > 0.35
                        && Math.abs(pace() - 0.42) < 0.02, f(t.player().getX() - t.player().xo) + " " + f(pace())))
                .shots(t, 22, 26, 32).at(33, () -> {
                    t.release(keys.keyLeft);
                    t.press(keys.keyDown);
                }).at(43, () -> t.check("and back at once", t.player().getZ() - t.player().zo < -0.3,
                        f(t.player().getZ() - t.player().zo))).shots(t, 38, 44).at(45, () -> t.release(keys.keyJump))
                .at(70, () -> { });
    }

    private Scene glideLetGo() {
        return fly(new Scene("glide-let-go"), 14).at(30, () -> {
            from = t.player().position();
            t.release(keys.keyJump);
        }).at(33, () -> t.check("the wings close", !gliding() && !serverState().gliding(), gliding()))
                .at(38, () -> {
                    t.check("and the player falls", sink() < -0.4, f(sink()));
                    t.press(keys.keyJump);
                }).at(46, () -> t.check("pressing again opens them again", gliding() && Math.abs(sink() + 0.12) < 0.05,
                        gliding() + " " + f(sink()))).at(47, () -> t.release(keys.keyJump)).at(80, () -> {
                    float hp = t.server(p -> p.getHealth());
                    t.check("the fall after the glide counts", hp < 20, hp);
                });
    }

    /** From very high, opened at the last moment. */
    private Scene glideCatch() {
        return new Scene("glide-catch").at(-2, () -> lift(40)).at(4, () -> t.tap(keys.keyJump)).during(10, 60, () -> {
            if (height() < 6 && !keys.keyJump.isDown() && !t.player().onGround()) {
                from = t.player().getDeltaMovement();
                t.press(keys.keyJump);
            }
        }).at(80, () -> {
            t.release(keys.keyJump);
            float hp = t.server(p -> p.getHealth());
            t.check("caught from " + f(from.y) + " a few blocks over the ground", hp == 20 && from.y < -1, hp);
        });
    }

    private Scene glideDash() {
        return fly(new Scene("glide-dash").at(-10, () -> t.orbit(90, 5, 7)), 12).at(24, () -> {
            t.check("gliding", gliding(), "");
            t.tap(MobilityKeys.DASH);
        }).at(26, () -> t.check("a dash closes the wings", !gliding() && playing().equals(MobilityClips.DASH_FORWARD),
                gliding() + " " + playing())).at(36, () -> t.check("and they open again with the key still held",
                        gliding() && serverState().gliding() && playing().equals(MobilityClips.GLIDE),
                        gliding() + " " + playing())).shots(t, 23, 25, 27, 29, 31, 33, 35, 38)
                .at(44, () -> t.release(keys.keyJump)).at(66, () -> { });
    }

    private Scene glideHit() {
        return fly(new Scene("glide-hit").at(-10, () -> {
            t.orbit(150, 5, 6);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }), 26).at(24, () -> t.tap(keys.keyAttack)).at(27, () -> {
            t.check("a blow closes the wings", !gliding() && !serverState().gliding(), gliding() + " " + playing());
        }).at(44, () -> t.check("open again after it", gliding() && serverState().gliding(), gliding()))
                .at(45, () -> t.check("without a flicker", !seen, "")).during(27, 44, () -> {
                    if (gliding() && count == 0) count = 1;
                    if (!gliding() && count == 1) seen = true;
                }).at(-3, () -> {
                    seen = false;
                    count = 0;
                })
                .shots(t, 23, 25, 27, 30, 34, 38, 40, 44).at(46, () -> t.release(keys.keyJump)).at(70, () -> { });
    }

    /** A blow pushes back; it does not throw the player down with the speed of the whole fall. */
    private Scene glideHurt() {
        return fly(new Scene("glide-hurt"), 20).at(40, () -> {
            mob = t.spawn(EntityType.HUSK, 2, 0, false);
            from = t.player().position();
            t.server(p -> {
                mob.setPos(p.position().add(0, 0, 1.5));
                return p.hurt(p.damageSources().mobAttack(mob), 2);
            });
        }).during(41, 50, () -> {
            if (tooFast < -sink()) tooFast = -sink();
        }).at(-3, () -> tooFast = 0).at(51, () -> {
            t.check("still gliding", gliding() && serverState().gliding(), gliding());
            t.check("never falls faster than the wings", tooFast < 0.13, f(tooFast));
            t.release(keys.keyJump);
        }).at(80, () -> { });
    }

    /** On a server that does not allow flight, which counts the ticks in the air and throws out at 80. */
    private Scene glideLong() {
        return fly(new Scene("glide-long").at(-10, () -> t.server(p -> {
            p.server.setFlightAllowed(false);
            return null;
        })), 14).at(9, () -> {
            count = t.server(p -> p.connection.aboveGroundTickCount);
            t.check("the server is counting", count > 5, count);
        }).during(20, 115, () -> count = Math.max(count, t.server(p -> p.connection.aboveGroundTickCount))).at(116, () -> {
            t.check("a long glide is no cheat", gliding() && count < 40, gliding() + " " + count);
            t.server(p -> {
                p.server.setFlightAllowed(true);
                return null;
            });
            t.release(keys.keyJump);
        }).at(135, () -> { });
    }

    private Scene glideStamina() {
        return fly(new Scene("glide-stamina"), 14).at(24, () -> {
            t.check("gliding", gliding(), "");
            t.server(p -> Stamina.spend(p, Stamina.state(p).amount() - 0.6F));
        }).during(26, 45, () -> seen = t.player().getY() - t.player().yo < -0.4).at(45, () -> {
            t.check("without stamina the wings close and the player falls", !gliding() && !serverState().gliding(),
                    gliding() + " " + t.stamina());
        }).at(75, () -> {
            t.release(keys.keyJump);
            float hp = t.server(p -> p.getHealth());
            t.check("and it hurts", hp < 20, hp);
        });
    }

    /** The client believes it can and the server knows it cannot. */
    private Scene glideRefused() {
        return fly(new Scene("glide-refused"), 14).at(12, () -> t.server(p -> {
            Stamina.state(p).spend(Stamina.state(p).amount(), ServerConfig.stamina());
            return null;
        })).at(24, () -> t.check("refused by the server, closed on the client", !gliding() && !serverState().gliding(),
                gliding() + " " + t.staminaShown())).at(26, () -> t.release(keys.keyJump)).at(50, () -> { });
    }

    /** Another player, of whom only the synced data is known. */
    private Scene glideOthers() {
        return new Scene("glide-others").at(-10, () -> {
            t.orbit(150, 8, 8);
            other = new RemotePlayer(t.mc.level, new GameProfile(UUID.randomUUID(), "Other"));
            other.setId(-78);
            other.moveTo(t.x - 2.6, t.y + 0.5, t.z, 0, 0);
            other.setNoGravity(true);
            t.mc.level.addEntity(other);
        }).at(0, () -> other.setData(MobilityAttachments.GLIDING, true)).at(12, () -> t.check("hangs from the wings",
                PlayerAnimations.get(other.getId()).map(p -> p.id().equals(MobilityClips.GLIDE)).orElse(false), ""))
                .shots(t, 2, 4, 12, 20).at(24, () -> other.setData(MobilityAttachments.GLIDING, false)).shots(t, 25, 30)
                .at(32, () -> {
                    t.check("and stops", PlayerAnimations.get(other.getId()).isEmpty(), "");
                    t.mc.level.removeEntity(other.getId(), Entity.RemovalReason.DISCARDED);
                });
    }

    /** Whoever keeps the key down to hop along does not want wings on every hop. */
    private Scene heldFromTheGround() {
        return new Scene("glide-not-hopping").at(-1, () -> {
            seen = false;
            t.press(keys.keyJump);
            t.press(keys.keyUp);
        }).during(0, 40, () -> seen |= gliding() || state().airJumpsUsed() > 0)
                .at(41, () -> t.check("hopping with the key held opens nothing", !seen, seen));
    }

    // Speed

    /** A fifth faster than in Minecraft, with the view of Minecraft. */
    private Scene quickFeet() {
        return new Scene("quick-feet").at(-10, () -> {
            t.press(keys.keyUp);
            t.press(keys.keySprint);
        }).at(10, () -> from = t.player().position()).at(30, () -> {
            double far = t.player().position().subtract(from).horizontalDistance();
            t.check("runs at 6.7 blocks per second", Math.abs(far - 6.73) < 0.15, f(far));
            t.check("the view is that of any run", Math.abs(t.player().getFieldOfViewModifier() - 1.15) < 0.01,
                    f(t.player().getFieldOfViewModifier()));
            t.release(keys.keySprint);
            t.release(keys.keyUp);
        }).at(45, () -> t.check("and the view is still when standing", Math.abs(t.player().getFieldOfViewModifier() - 1) < 0.01,
                f(t.player().getFieldOfViewModifier()))).shots(t, 5, 28, 45);
    }

    // Dash jump

    private Scene leap(Scene s) {
        return track(s, -1, 20);
    }

    private Scene dashJump() {
        return leap(new Scene("dash-jump").at(-8, () -> t.orbit(90, 5, 7)).at(-5, () -> t.press(keys.keyUp))
                .at(0, () -> {
                    from = t.player().position();
                    t.tap(MobilityKeys.DASH);
                }).at(7, () -> t.tap(keys.keyJump))).at(9, () -> {
                    t.check("the leap shows", playing().equals(MobilityClips.DASH_JUMP), playing());
                    t.check("both sides know", state().momentum() && serverState().momentum(), serverState().momentum());
                }).at(15, () -> t.check("a third faster than running (0.336)", pace() > 0.42 && pace() < 0.46, f(pace())))
                .shots(t, 6, 7, 8, 9, 10, 12, 14, 16, 18, 19, 20, 22).at(23, () -> t.check("over on landing",
                        !state().momentum() && t.player().onGround(), state().momentum()));
    }

    private Scene dashJumpEarly() {
        return leap(new Scene("dash-jump-early").at(0, () -> {
            from = t.player().position();
            t.press(keys.keyUp);
            t.tap(MobilityKeys.DASH);
        }).at(3, () -> t.tap(keys.keyJump))).at(5, () -> t.check("pressed during the dash it counts too",
                state().momentum() && playing().equals(MobilityClips.DASH_JUMP), playing()))
                .at(16, () -> {
                    double gone = t.player().position().subtract(from).horizontalDistance();
                    t.check("goes far", gone > 6.5, f(gone));
                });
    }

    private Scene dashJumpStanding() {
        return leap(new Scene("dash-jump-late").at(0, () -> t.tap(MobilityKeys.DASH)).at(12, () -> t.tap(keys.keyJump)))
                .at(15, () -> t.check("too late it is a plain jump", !state().momentum(), playing()));
    }

    // Everything in a row

    private Scene chain(String name, float yaw, float pitch, double distance) {
        return new Scene(name).at(-10, () -> {
            t.orbit(yaw, pitch, distance);
            bricks(2, 0, 3, 2, 5, 13);
            trail.clear();
            count = 0;
        }).at(-6, () -> t.press(keys.keyUp)).at(-4, () -> t.tap(MobilityKeys.DASH)).at(3, () -> {
            t.tap(keys.keyJump);
            t.press(keys.keyLeft);
        }).during(4, 60, () -> {
            String now = playing().replace("doomforge:", "");
            if (trail.isEmpty() || !trail.get(trail.size() - 1).equals(now)) {
                trail.add(now);
            }
            MobilityState s = state();
            if (s.wallJumpsUsed() == 0 && s.airTicks() >= 3 && count == 0 && t.player().horizontalCollision) {
                t.release(keys.keyLeft);
                t.tap(keys.keyJump);
            } else if (s.wallJumpsUsed() == 1 && s.airJumpsUsed() == 0 && ++count == 7) {
                t.press(keys.keyJump);
            } else if (s.airJumpsUsed() == 1 && s.airDashesUsed() == 0 && ++count == 15) {
                t.tap(MobilityKeys.DASH);
            }
        }).at(48, () -> {
            t.check("wall jump, double jump, dash and wings in one flight", state().wallJumpsUsed() == 1
                    && state().airJumpsUsed() == 1 && state().airDashesUsed() == 1 && gliding(),
                    state().wallJumpsUsed() + " " + state().airJumpsUsed() + " " + state().airDashesUsed() + " " + gliding()
                            + " " + trail);
            MobilityState s = serverState();
            t.check("the server agrees", s.wallJumpsUsed() == 1 && s.airJumpsUsed() == 1 && s.airDashesUsed() == 1
                    && s.gliding(), s.wallJumpsUsed() + " " + s.airJumpsUsed() + " " + s.airDashesUsed());
        }).shots(t, -2, 2, 5, 8, 10, 12, 14, 17, 20, 23, 26, 29, 32, 36, 42, 48).at(60, () -> t.release(keys.keyJump))
                .at(80, () -> fill(2, 0, 3, 2, 5, 13, Blocks.AIR.defaultBlockState()));
    }

    // What must stay as in Minecraft

    private Scene elytra() {
        return new Scene("move-elytra").at(-10, () -> t.server(p -> {
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            return null;
        })).at(-2, () -> lift(12)).at(6, () -> t.press(keys.keyJump)).at(9, () -> {
            t.check("the key opens the elytra", t.player().isFallFlying(), "");
            t.check("and nothing of ours", !gliding() && state().airJumpsUsed() == 0, gliding());
        }).at(20, () -> t.check("still flying", t.player().isFallFlying() && !gliding(), "")).at(60, () -> { });
    }

    private Scene creative() {
        return new Scene("move-creative").at(-10, () -> {
            t.server(p -> p.setGameMode(GameType.CREATIVE));
            bricks(1, 0, -1, 1, 4, 1);
        }).at(0, () -> t.tap(keys.keyJump)).at(4, () -> t.press(keys.keyJump)).at(6, () -> {
            t.check("twice starts flying", t.player().getAbilities().flying, "");
            t.check("and nothing of ours", state().airJumpsUsed() == 0 && state().wallJumpsUsed() == 0, "");
        }).at(12, () -> t.check("goes up with the key", sink() > 0.1 && !gliding(), f(sink()))).at(13, () -> t.release(keys.keyJump))
                .at(16, () -> t.server(p -> p.setGameMode(GameType.SURVIVAL))).at(40, () -> { });
    }

    private Scene water() {
        return new Scene("move-water").at(-10, () -> {
            bricks(-2, 0, -2, 2, 3, 2);
            fill(-1, 0, -1, 1, 3, 1, Blocks.WATER.defaultBlockState());
        }).at(0, () -> t.press(keys.keyJump)).during(1, 40, () -> peak = height()).at(41, () -> {
            t.check("swims up and stays there", height() > 2 && height() < 4.5, f(height()));
            t.check("nothing spent", t.stamina() == 15 && !gliding(), t.stamina());
        });
    }

    private Scene ladder() {
        return new Scene("move-ladder").at(-10, () -> {
            bricks(0, 0, 1, 0, 5, 1);
            fill(0, 0, 0, 0, 5, 0, Blocks.LADDER.defaultBlockState());
        }).at(0, () -> {
            t.press(keys.keyJump);
            t.press(keys.keyUp);
        }).at(20, () -> {
            t.check("climbs as always", height() > 1.5, f(height()));
            t.check("nothing spent", t.stamina() == 15 && state().wallJumpsUsed() == 0, t.stamina());
        });
    }

    // Shoulder camera

    private Camera camera() {
        return t.mc.gameRenderer.getMainCamera();
    }

    /** Blocks the camera is to the right of the player's back, in the last frame: that is where it was put for, between two ticks. */
    private double aside() {
        return t.player().getPosition(camera().getPartialTickTime()).x - camera().getPosition().x;
    }

    private Scene shoulder() {
        return new Scene("camera-shoulder").at(-10, () -> {
            t.view(CameraType.THIRD_PERSON_BACK);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            mob = t.spawn(EntityType.HUSK, 5, 0, false);
        }).at(0, () -> t.check("behind the right shoulder", Math.abs(aside() - 0.75) < 0.01, f(aside()))).shots(t, 0, 4)
                .at(5, () -> t.view(CameraType.FIRST_PERSON)).shots(t, 6).at(7, () -> {
                    t.check("first person is untouched", Math.abs(aside()) < 0.01, f(aside()));
                    t.check("with no second crosshair", AimReticle.position() == null, "");
                });
    }

    private Scene shoulderWall() {
        return new Scene("camera-wall").at(-10, () -> {
            t.view(CameraType.THIRD_PERSON_BACK);
            bricks(-2, 0, -4, -2, 3, 6);
        }).at(-2, () -> t.check("room enough beside a wall one block away", aside() > 0.6, f(aside()))).shots(t, -2)
                .at(0, () -> t.press(keys.keyRight)).at(20, () -> {
                    t.release(keys.keyRight);
                    t.check("centred with the wall on that side", Math.abs(aside()) < 0.05, f(aside()));
                }).shots(t, 4, 6, 8, 20).at(22, () -> t.press(keys.keyLeft)).at(40, () -> t.check("and back",
                        Math.abs(aside() - 0.75) < 0.01, f(aside()))).shots(t, 40);
    }

    private Scene shoulderFront() {
        return new Scene("camera-front").at(-10, () -> t.view(CameraType.THIRD_PERSON_FRONT))
                .at(0, () -> t.check("the front view stays in the middle", Math.abs(aside()) < 0.01
                        && AimReticle.position() == null, f(aside()))).shots(t, 0);
    }

    /** The line from the camera through the crosshair has to end where the player's own aim does. */
    private Scene aim(String name, double ahead) {
        return new Scene(name).at(-10, () -> {
            t.view(CameraType.THIRD_PERSON_BACK);
            t.pitch = 3;
            t.give(0, new ItemStack(Items.BOW));
            t.give(1, new ItemStack(Items.ARROW, 3));
            mob = t.spawn(EntityType.HUSK, ahead, 0, false);
        }).at(0, () -> {
            Vec3 target = AimReticle.target(t.player(), 1);
            t.check("the crosshair is on the husk", mob.getBoundingBox().inflate(0.05).contains(target), target);
            float[] at = AimReticle.position();
            t.check("to the left of the middle, less the further it is", at != null && at[0] < -0.01 && at[0] > -0.35,
                    at == null ? "none" : f(at[0]) + " " + f(at[1]));
            t.press(keys.keyUse);
        }).shots(t, 0).at(24, () -> t.release(keys.keyUse)).at(40, () -> t.check("and an arrow lands there",
                t.health(mob) < 20, t.health(mob))).shots(t, 40);
    }

    private Scene aimBlock() {
        return new Scene("aim-block").at(-10, () -> {
            t.view(CameraType.THIRD_PERSON_BACK);
            t.pitch = 0;
            bricks(0, 1, 3, 0, 1, 3);
        }).at(0, () -> {
            Vec3 target = AimReticle.target(t.player(), 1);
            Vec3 hit = t.mc.hitResult.getLocation();
            t.check("the crosshair is on the block Minecraft would dig", target.distanceTo(hit) < 0.02, target + " " + hit);
        }).shots(t, 0);
    }
}
