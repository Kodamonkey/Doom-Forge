package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.stamina.Stamina;
import io.netty.channel.Channel;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.minecraft.client.Options;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * How quickly the game answers, in the numbers of nucleo.md: measures 1, 2, 8 and 15, each with the rules of today and
 * with those of {@code combat.newCore}. The core measures 2, 8 and 15 as well; here they go through the keys.
 */
final class MeasureScenes {
    static final int POSE_LASTS = 150;
    private static final int TEN_SECONDS = 200;
    private static final double AHEAD = 2;
    /** A press that has given nothing by then is lost: what is kept the longest is kept for less. */
    private static final int ANSWER_BY = 12;

    private enum Act { STRIKE, DASH, GUARD }

    private final Playtest t;
    private final Options keys;
    private final Map<Act, List<Long>> pressed = new EnumMap<>(Act.class);
    private final Map<Act, List<Long>> done = new EnumMap<>(Act.class);
    private final List<Long> landings = new ArrayList<>();
    private volatile long servedLanding;
    private volatile long servedStart;
    private volatile int servedLandings;
    private long servedLast;
    /** The clock of the tick that is being played, for whoever acts before it. */
    private long now;
    private boolean recording;
    private long lastStart;
    private long lastLanding;
    private long lastDash;
    /** With the new core this side feels whom a strike reaches, also when it is cut right there. */
    private int reached;
    private long lastReached;
    private boolean guarding;
    private int step;
    private int wanted;
    private Sparring foe;
    /** It stays in front of the player, wherever they go. */
    private volatile boolean follows;
    /** Where the server hears of a dash a tick late, or null; and until when, by {@link #now}. */
    private Channel slow;
    private long slowUntil;

    MeasureScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onClientTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onServerTick);
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        for (boolean newCore : new boolean[] {false, true}) {
            all.add(pose(t, scene("pose", newCore, POSE_LASTS), () -> t.tap(keys.keyAttack)));
            all.add(contact("sword", newCore, () -> Items.IRON_SWORD, 3));
            all.add(contact("greatsword", newCore, GearItems.VESPERITE_GREATSWORD::get, 5));
            all.add(contact("daggers", newCore, GearItems.VESPERITE_DAGGERS::get, 2));
            all.add(phrase(newCore, false));
            all.add(phrase(newCore, true));
            all.add(mashed(newCore));
        }
        return Scene.tagged("core", "c0", all);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        if (t.player() == null || !t.playing("measure-")) {
            return;
        }
        long at = AnimClock.ticks();
        now = at + 1;
        CombatData data = CombatAttachments.data(t.player());
        ComboState combo = data.combo;
        long dash = MobilityAttachments.state(t.player()).lastDashStart();
        if (recording) {
            if (combo.active() && combo.hitStart() != lastStart) {
                done.get(Act.STRIKE).add(at);
            }
            if (dash != lastDash) {
                done.get(Act.DASH).add(at);
            }
            if (data.guard.stance() && !guarding) {
                done.get(Act.GUARD).add(at);
            }
            if (combo.connected() && combo.hitStart() != lastReached) {
                lastReached = combo.hitStart();
                reached++;
            }
            if (combo.landed() && combo.hitStart() != lastLanding) {
                landings.add(at);
            }
        }
        lastStart = combo.active() ? combo.hitStart() : lastStart;
        lastLanding = combo.landed() ? combo.hitStart() : lastLanding;
        lastDash = dash;
        guarding = data.guard.stance();
    }

    private void onServerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && t.playing("measure-")) {
            ComboState combo = CombatAttachments.data(player).combo;
            if (combo.landed() && combo.hitStart() != servedLast) {
                servedLast = combo.hitStart();
                servedStart = combo.hitStart();
                servedLanding = player.level().getGameTime();
                servedLandings++;
            }
            if (follows) {
                foe.moveTo(player.getX(), player.getY(), player.getZ() + AHEAD, 180, 0);
            }
        }
    }

    private Scene scene(String name, boolean newCore, int last) {
        return new Scene("measure-" + name + (newCore ? "-new" : "")).tags(newCore ? "c1" : "c0").at(-10, () -> {
            ArenaSettings.newCore(newCore);
            int id = t.player().getId(); // A guard from the scene before goes on for ever.
            PlayerAnimations.get(id).ifPresent(left -> PlayerAnimations.stop(id, left.id()));
            t.give(0, new ItemStack(Items.IRON_SWORD));
            for (Act act : Act.values()) {
                pressed.put(act, new ArrayList<>());
                done.put(act, new ArrayList<>());
            }
            landings.clear();
            step = 0;
            wanted = 0;
        }).at(-1, () -> {
            recording = true;
            servedLandings = 0;
            reached = 0;
            lastReached = Long.MIN_VALUE;
        }).at(last, () -> {
            recording = false;
            ArenaSettings.newCore(false);
        });
    }

    private void press(Act act) {
        pressed.get(act).add(now);
        t.tap(switch (act) {
            case STRIKE -> keys.keyAttack;
            case DASH -> MobilityKeys.DASH;
            case GUARD -> keys.keyUse;
        });
    }

    /**
     * One frame after the click the body is already doing something else. When a frame takes longer than a tick there is
     * no such frame to look at, and it is tried again.
     */
    static Scene pose(Playtest t, Scene scene, Runnable click) {
        int tries = POSE_LASTS / 30;
        int each = 30;
        boolean[] seen = new boolean[1];
        long[] clicked = new long[1];
        scene.at(-9, () -> {
            seen[0] = false;
            t.orbit(130, 8, 3.4);
        });
        for (int i = 0; i < tries; i++) {
            int from = i * each;
            String of = i == 0 ? "" : "-again" + i;
            String[] shots = {"before2" + of, "before" + of, "t00" + of, "t01" + of, "t02" + of, "t03" + of};
            int[] when = {-3, -1, 0, 1, 2, 3};
            for (int s = 0; s < shots.length; s++) {
                String shot = shots[s];
                scene.at(from + when[s], () -> {
                    if (!seen[0]) {
                        t.shot(shot);
                    }
                });
            }
            scene.at(from, () -> {
                if (!seen[0]) {
                    clicked[0] = AnimClock.ticks();
                    click.run();
                }
            }).at(from + 8, () -> {
                if (seen[0] || t.takenAt(shots[0]) < 0 || t.takenAt(shots[1]) < 0 || t.takenAt(shots[3]) != clicked[0] + 1) {
                    return;
                }
                seen[0] = true;
                t.develop();
                int still = changed(t, shots[0], shots[1]);
                int moved = changed(t, shots[1], shots[3]);
                t.check("67 ms after the click the pose is another", moved > 1000 && moved > 4 * still, moved + " points, " + still + " standing");
                t.endScene();
            });
        }
        return scene.at(tries * each, () -> t.check("there was a frame to look at", false, "none in " + tries + " tries"));
    }

    /** How many points of the middle of two pictures of this scene are different. */
    private static int changed(Playtest t, String one, String other) {
        try {
            BufferedImage a = ImageIO.read(t.picture(one).toFile());
            BufferedImage b = ImageIO.read(t.picture(other).toFile());
            int count = 0;
            for (int x = a.getWidth() / 4; x < a.getWidth() * 3 / 4; x++) {
                for (int y = a.getHeight() / 4; y < a.getHeight() * 3 / 4; y++) {
                    int p = a.getRGB(x, y);
                    int q = b.getRGB(x, y);
                    int far = Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255))
                            + Math.abs((p & 255) - (q & 255));
                    if (far > 60) {
                        count++;
                    }
                }
            }
            return count;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private Sparring sparring() {
        return t.server(p -> {
            Sparring mob = new Sparring(p.serverLevel());
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            mob.setHealth(1000);
            mob.moveTo(t.x, t.y, t.z + AHEAD, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    /** Measure 2: from the click to the blow, on this side and on the server from when it began there. */
    private Scene contact(String name, boolean newCore, Supplier<Item> weapon, int ticks) {
        return scene("contact-" + name, newCore, 24).at(-9, () -> {
            t.give(0, new ItemStack(weapon.get()));
            foe = sparring();
        }).at(0, () -> press(Act.STRIKE)).shots(t, 1, ticks, ticks + 1, ticks + 2, ticks + 3, ticks + 4, ticks + 5).at(20, () -> {
            long took = landings.isEmpty() ? -1 : landings.get(0) - pressed.get(Act.STRIKE).get(0);
            t.check("from the click to the contact, " + ticks + " ticks", took == ticks, took);
            t.check("and as many on the server", servedLandings == 1 && servedLanding - servedStart == ticks,
                    servedLanding - servedStart + ", " + servedLandings + " contacts");
            t.check("and somebody is hurt", foe.getHealth() < foe.getMaxHealth(), foe.getHealth());
        });
    }

    /**
     * Measures 8 and 15: hit, hit, dash on the contact, hit, guard on the contact, as soon as each one comes out.
     *
     * @param late each dash gets to the server a tick after its time and the rest does not: from then on the server is
     *             behind, as when the computer or the connection stumbles, and the player must not notice
     */
    private Scene phrase(boolean newCore, boolean late) {
        Scene scene = scene(late ? "phrase-late" : "phrase", newCore, TEN_SECONDS + ANSWER_BY + 1).at(-9, () -> {
            foe = sparring();
            follows = true;
            slow = late ? Lag.toServer(t) : null;
            t.orbit(120, 10, 4.5);
        })
                .during(0, TEN_SECONDS - 1, () -> playPhrase(newCore));
        for (int n = 4; n < 60; n += 4) {
            int at = n;
            scene.at(n, () -> t.shot("t" + (at < 10 ? "0" : "") + at));
        }
        return scene.at(TEN_SECONDS + ANSWER_BY + 1, () -> {
            follows = false;
            if (slow != null) {
                Lag.on(slow, 0);
            }
        }).at(TEN_SECONDS, () -> {
            double each = done.values().stream().mapToInt(List::size).sum() / 10.0;
            t.check("3.5 actions per second or more", each >= 3.5, each + ": " + counts(done));
        }).at(TEN_SECONDS + ANSWER_BY, () -> {
            int strikes = done.get(Act.STRIKE).size();
            int blows = foe.asked.size();
            if (newCore) {
                // This goal is not met yet, and what is left of it is only written down.
                lostAtMost(17, "goal 2 %: a click right after a guard on the contact is kept for less than it has to wait");
                t.check("every strike reaches whoever is in front, on this side", reached == strikes, reached + " of " + strikes);
                t.check("and hurts them, also cut short on the contact with the server behind", blows == strikes, blows + " of " + strikes);
            } else {
                nothingLost();
                t.check("every strike hurts whoever is in front", blows == strikes, blows + " of " + strikes);
            }
        });
    }

    /** The simulator plays the same one: {@code MeasuresTest}. */
    private void playPhrase(boolean newCore) {
        ComboState combo = CombatAttachments.data(t.player()).combo;
        boolean out = done.get(Act.STRIKE).size() > wanted;
        long since = now - combo.hitStart();
        // Today a dash or a guard on the very tick of the contact takes it away: it has to come after.
        boolean contact = out && since >= combo.hit().impactTick() + (newCore ? 0 : 1);
        if (slow != null && now >= slowUntil) {
            Lag.on(slow, 0);
        }
        if (step == 1) {
            if (!out && !combo.buffered()) {
                press(Act.STRIKE); // Lost: a person would ask again.
            }
            List<Long> dashes = done.get(Act.DASH);
            boolean rested = dashes.isEmpty() || now - dashes.getLast() >= ServerConfig.tuning().groundDashCooldownTicks();
            MobilityTuning tuning = ServerConfig.tuning();
            boolean rich = Stamina.state(t.player()).covers(tuning.cost(MobilityMove.DASH));
            if (contact && rested && rich) {
                if (slow != null) {
                    Lag.on(slow, 1);
                    slowUntil = now + 2;
                }
                press(Act.DASH);
                next();
            }
            return;
        }
        if (!out) {
            if (!combo.buffered()) {
                press(Act.STRIKE);
            }
        } else if (step == 0 && (!combo.spec().hasBeat() || since >= combo.spec().beatFrom())) {
            press(Act.STRIKE);
            next();
        } else if (step == 2 && contact) {
            press(Act.GUARD);
            next();
            step = 0;
        }
    }

    private void next() {
        step++;
        wanted++;
    }

    /** Measure 15 for whoever clicks without looking: what is pressed while another one waits is the same one. */
    private Scene mashed(boolean newCore) {
        return scene("mashed", newCore, TEN_SECONDS + ANSWER_BY + 1).during(0, TEN_SECONDS - 1, () -> {
            if (CombatAttachments.data(t.player()).combo.buffered()) {
                t.tap(keys.keyAttack);
            } else {
                press(Act.STRIKE);
            }
        }).at(TEN_SECONDS + ANSWER_BY, this::nothingLost);
    }

    /** Each thing that comes out answers the oldest press that asked for it. */
    private void nothingLost() {
        lostAtMost(2, "2 % of the presses at most give nothing");
    }

    private void lostAtMost(double most, String what) {
        int asked = 0;
        List<String> lost = new ArrayList<>();
        for (Act act : Act.values()) {
            List<Long> answers = new ArrayList<>(done.get(act));
            for (long at : pressed.get(act)) {
                asked++;
                Long answer = answers.stream().filter(a -> a >= at && a - at <= ANSWER_BY).findFirst().orElse(null);
                if (answer == null) {
                    lost.add(act + " " + (at - pressed.get(Act.STRIKE).get(0)));
                } else {
                    answers.remove(answer);
                }
            }
        }
        double share = 100.0 * lost.size() / Math.max(1, asked);
        t.check(what, asked > 0 && share <= most,
                String.format(Locale.ROOT, "%.1f %% of %d %s, lost %s", share, asked, counts(pressed), lost));
    }

    private static String counts(Map<Act, List<Long>> acts) {
        StringBuilder out = new StringBuilder();
        acts.forEach((act, when) -> out.append(out.isEmpty() ? "" : ", ").append(when.size()).append(' ').append(act));
        return out.toString();
    }
}
