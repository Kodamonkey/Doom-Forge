package dev.doomforge.playtest;

import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.grave.Graves;
import dev.doomforge.lesson.LessonView;
import dev.doomforge.lesson.Lessons;
import dev.doomforge.lesson.Mould;
import dev.doomforge.lesson.client.LessonHud;
import dev.doomforge.lesson.core.Cause;
import dev.doomforge.lesson.core.LessonPlan;
import dev.doomforge.lesson.core.Mark;
import dev.doomforge.lesson.core.Phase;
import dev.doomforge.place.Places;
import dev.doomforge.place.core.AnvilRoom;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.AbilityTree;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.SagaModule;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.core.Gift;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** The Mould and its lessons: each of them done from beginning to end, what happens to whoever cannot, and all that is lent. */
final class LessonScenes {
    private static final AnvilRoom ROOM = AnvilRoom.ALL.getFirst();
    private static final Vec3 MIDDLE = new Vec3(ROOM.middleX() + 0.5, AnvilRoom.FLOOR + 1, ROOM.middleZ() + 0.5);
    private static final int LONG = 1400;

    private final Playtest t;
    private final Pupil pupil;
    private final ProgressScenes forge;
    private final Map<String, String> before = new LinkedHashMap<>();
    private Vec3 from;
    /** What the panel has said, each thing once. */
    private final List<String> said = new ArrayList<>();

    LessonScenes(Playtest t) {
        this.t = t;
        pupil = new Pupil(t);
        forge = new ProgressScenes(t);
    }

    List<Scene> all() {
        return Scene.tagged("poder", "c1", List.of(lesson(LessonPlan.BEAT), lesson(LessonPlan.DASH), lesson(LessonPlan.ROLL),
                lesson(LessonPlan.PARRY), lesson(LessonPlan.CRITICAL), fails(), hole(),
                left("rim", this::rim), left("menu", this::menu), left("command", this::command), left("creative", this::creative),
                left("off", this::off), relog(), crash(), death(), refusals(), page(), texts("es_es"), texts("en_us"), tries(), tryJump(),
                tryFromTree(), offers(), offeredAtForge(), closed(), two().tags("pair")));
    }

    private void server(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    private boolean out() {
        return t.mc.player != null && t.mc.level != null && t.mc.level.dimension() == Level.OVERWORLD
                && t.server(p -> p.level().dimension() == Level.OVERWORLD);
    }

    private Phase phase() {
        LessonView view = pupil.view();
        return view == null ? null : view.phase();
    }

    /** One tick of whoever learns. Keeps what they read. */
    private void learn() {
        pupil.tick();
        for (String line : LessonHud.written()) {
            if (!line.isEmpty() && !said.contains(line)) {
                said.add(line);
            }
        }
    }

    private Scene inside(String name, LessonPlan plan) {
        return new Scene(name).at(-8, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            t.holdLook = false;
            said.clear();
            pupil.does(null);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).at(0, () -> {
            from = t.server(ServerPlayer::position);
            t.check("they go in", t.server(p -> Lessons.start(p, plan)), "");
        }).until(1, "they are in the room with the Mould", 200, () -> t.mc.level != null && Places.is(t.mc.level) && pupil.view() != null
                && pupil.mould() != null);
    }

    /** From beginning to end, each step at the first try or nearly. */
    private Scene lesson(LessonPlan plan) {
        Scene scene = inside("lesson-" + (plan.ordinal() + 1), plan);
        int tick = 6;
        scene.at(tick, () -> t.shot("greets"));
        int steps = (int) plan.steps().stream().filter(step -> step.need().met()).count();
        for (int step = 1; step <= steps; step++) {
            int number = step;
            tick += 4;
            scene.until(tick, "the shadow shows step " + step, 200, () -> {
                learn();
                LessonView view = pupil.view();
                return view != null && view.phase() == Phase.SHOW && view.number() == number;
            });
            int after = plan == LessonPlan.DASH ? 17 : plan == LessonPlan.ROLL || plan == LessonPlan.PARRY ? 33 : 22;
            scene.during(tick + 1, tick + after + 12, this::learn);
            scene.at(tick + after, () -> t.shot("shadow-" + number));
            tick += after + 13;
            scene.until(tick, "step " + step + " begins", 120, () -> {
                learn();
                return phase() == Phase.PLAY;
            });
            scene.during(tick + 1, tick + 20, this::learn);
            scene.at(tick + 20, () -> t.shot("play-" + number));
            tick += 21;
            scene.until(tick, "step " + step + " comes out", LONG, () -> {
                learn();
                return phase() == Phase.PASSED || phase() == Phase.DONE;
            });
            scene.at(tick + 1, () -> t.shot("good-" + number));
            tick += 2;
        }
        return scene.at(tick, () -> t.check("the lesson is theirs", t.server(p -> SagaRecord.of(p).lessons().done().contains(plan.id())),
                said)).until(tick + 2, "they are taken back", 200, () -> {
                    learn();
                    return out();
                }).at(tick + 6, () -> t.check("to where they were", t.server(ServerPlayer::position).distanceTo(from) < 0.05,
                        t.server(ServerPlayer::position)));
    }

    // ---- Whoever cannot

    /** The second step of rolling, ten times too late: what they are told, what gets easier, and where it goes on another day. */
    private Scene fails() {
        List<Integer> warnings = new ArrayList<>();
        List<Object> causes = new ArrayList<>();
        return inside("lesson-engine-fails", LessonPlan.ROLL).until(4, "the first step comes out", 2 * LONG, () -> {
            learn();
            return phase() == Phase.PASSED;
        }).at(5, () -> {
            pupil.does(Cause.LATE);
            said.clear();
        }).until(6, "the second one begins", 400, () -> {
            learn();
            return phase() == Phase.PLAY;
        }).until(7, "three times wrong, and the shadow does it again", LONG, () -> {
            learn();
            return phase() == Phase.SHOW;
        }).at(8, () -> {
            causes.add(pupil.view().cause());
            warnings.add(pupil.view().warning());
            t.shot("after-3");
        }).until(10, "they try again", 400, () -> {
            learn();
            return phase() == Phase.PLAY;
        }).at(14, () -> t.shot("trying-again")).until(15, "six times wrong", LONG, () -> {
            learn();
            return phase() == Phase.SHOW;
        }).at(16, () -> {
            causes.add(pupil.view().cause());
            warnings.add(pupil.view().warning());
            t.shot("after-6");
        }).until(18, "ten times wrong, and that is all for today", 3 * LONG, () -> {
            learn();
            return phase() == Phase.PUT_OFF;
        }).at(20, () -> t.shot("put-off")).until(22, "they are taken back", 200, () -> {
            learn();
            return out();
        }).at(24, () -> {
            t.check("they are told one thing, the right one", causes.equals(List.of(Cause.LATE, Cause.LATE)), causes + " " + said);
            t.check("after the sixth the blow warns six ticks more, and nobody says so", warnings.equals(List.of(22, 28)), warnings);
            t.check("the lesson is not theirs, and it is kept where they left it", t.server(p -> !SagaRecord.of(p).lessons().done()
                    .contains("roll") && SagaRecord.of(p).lessons().steps().getOrDefault("roll", 0) == 1), t.server(p -> SagaRecord.of(p).lessons()));
            pupil.does(null);
            t.check("another day", t.server(p -> Lessons.start(p, LessonPlan.ROLL)), "");
        }).until(26, "the shadow shows it", 400, () -> {
            learn();
            return phase() == Phase.SHOW;
        }).at(27, () -> t.check("it goes on at the second step, as hard as ever", pupil.view().number() == 2 && pupil.view().warning() == 22,
                pupil.view())).until(28, "and this time it comes out", 2 * LONG, () -> {
                    learn();
                    return phase() == Phase.PASSED;
                }).at(30, () -> server(Places::leave)).until(32, "out", 200, this::out).at(36, () -> { });
    }

    /** Whoever falls is put back before it, and after six times it is one block less. */
    private Scene hole() {
        int[] wide = new int[2];
        return inside("lesson-engine-hole", LessonPlan.DASH).at(3, () -> pupil.does(Cause.LATE)).until(4, "the step begins", 400, () -> {
            learn();
            return phase() == Phase.PLAY;
        }).at(5, () -> {
            wide[0] = gap();
            t.shot("hole");
        }).until(6, "three falls, and the shadow does it again", LONG, () -> {
            learn();
            return phase() == Phase.SHOW;
        }).at(7, () -> t.shot("after-3")).until(8, "they try again", 400, () -> {
            learn();
            return phase() == Phase.PLAY;
        }).until(9, "six falls", LONG, () -> {
            learn();
            return phase() == Phase.SHOW;
        }).at(12, () -> {
            wide[1] = gap();
            t.shot("after-6");
            pupil.does(null);
            t.check("four blocks, and then three", wide[0] == 4 && wide[1] == 3, wide[0] + " " + wide[1]);
        }).until(14, "then they get over", LONG, () -> {
            learn();
            return phase() == Phase.PASSED;
        }).at(18, () -> {
            t.check("and the ground is whole again", gap() == 0, gap());
            t.shot("over");
            server(Places::leave);
        }).until(20, "out", 200, this::out).at(24, () -> { });
    }

    private int gap() {
        return t.server(p -> {
            int gap = 0;
            for (int south = 1; south < 11; south++) {
                gap += p.serverLevel().getBlockState(BlockPos.containing(MIDDLE.x, AnvilRoom.FLOOR, MIDDLE.z + south)).isAir() ? 1 : 0;
            }
            return gap;
        });
    }

    // ---- Everything that they had

    /** All that could be lost or kept by going in and out. */
    private static Map<String, String> things(ServerPlayer p) {
        Map<String, String> all = new LinkedHashMap<>();
        all.put("pack", p.getInventory().save(new ListTag()).toString());
        all.put("hand", "" + p.getInventory().selected);
        all.put("health", "" + p.getHealth());
        all.put("absorption", "" + p.getAbsorptionAmount());
        all.put("food", p.getFoodData().getFoodLevel() + " " + p.getFoodData().getSaturationLevel());
        all.put("experience", p.experienceLevel + " " + p.experienceProgress + " " + p.totalExperience);
        all.put("effects", p.getActiveEffects().stream().map(e -> e.getDescriptionId() + e.getAmplifier()).sorted().toList().toString());
        all.put("flask", "" + ProgressAttachments.of(p).state().storedCharges());
        all.put("embers", "" + ProgressAttachments.of(p).state().embers());
        all.put("abilities", Arrays.stream(Ability.values()).filter(a -> Abilities.has(p, a)).toList().toString());
        all.put("gifts", Arrays.stream(Gift.values()).filter(g -> Gifts.has(p, g)).toList().toString());
        all.put("mode", p.gameMode.getGameModeForPlayer().getName());
        return all;
    }

    /** With things of every kind, nothing of it whole. */
    private void dress(ServerPlayer p) {
        ProgressAttachments.of(p).state().setKnown(List.of(Ability.BOLT));
        ProgressAttachments.of(p).state().award(EmberSource.FORGE);
        ProgressAttachments.of(p).state().fillFlask(1);
        ProgressAttachments.sync(p);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(200);
        p.getInventory().setItem(3, sword);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
        p.getInventory().setItem(1, new ItemStack(ProgressRegistry.GUIDE_EMBER.get())); // Whoever joins is given one if they have none.
        p.getInventory().setItem(20, new ItemStack(ProgressRegistry.EMBER_FLASK.get()));
        p.getInventory().setItem(36, new ItemStack(Items.IRON_BOOTS));
        p.getInventory().offhand.set(0, new ItemStack(Items.TORCH, 7));
        p.setHealth(11);
        p.getFoodData().setFoodLevel(13);
        p.getFoodData().setSaturation(0);
        p.setExperienceLevels(4);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12000, 1));
        before.clear();
        before.putAll(things(p));
    }

    /** What somebody may do with what is not theirs. */
    private void spend(ServerPlayer p) {
        p.drop(true); // The sword, and what it took the place of.
        p.drop(p.getInventory().removeItemNoUpdate(3), false);
        p.getInventory().add(new ItemStack(Items.EMERALD, 9));
        p.giveExperienceLevels(6);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        p.getFoodData().setFoodLevel(7);
        p.setHealth(5);
        p.setAbsorptionAmount(3);
        ProgressAttachments.of(p).state().fillFlask(0);
        ProgressAttachments.sync(p);
    }

    private void asBefore(String how) {
        Map<String, String> now = t.server(LessonScenes::things);
        before.forEach((what, had) -> t.check(how + ": " + what, had.equals(now.get(what)), now.get(what) + " was " + had));
        t.check(how + ": nothing of it is left lying", t.server(p -> p.serverLevel().getEntitiesOfClass(ItemEntity.class,
                p.getBoundingBox().inflate(16)).isEmpty() && !Lessons.in(p)), "");
        t.check(how + ": and nothing of the lesson on their screen", pupil.view() == null && LessonHud.written().isEmpty(), pupil.view());
    }

    private Scene dressed(String name) {
        return new Scene(name).at(-8, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            t.holdLook = false;
            pupil.does(null);
        }).at(-2, () -> server(this::dress)).at(0, () -> {
            from = t.server(ServerPlayer::position);
            t.check("they go in", t.server(p -> Lessons.start(p, LessonPlan.CRITICAL)), "");
        }).until(1, "they are in the room with the Mould", 200, () -> t.mc.level != null && Places.is(t.mc.level) && pupil.view() != null
                && pupil.mould() != null).at(8, () -> {
                    t.check("a sword of theirs is in their hand, as good as new", t.server(p -> p.getMainHandItem().is(Items.IRON_SWORD)
                            && !p.getMainHandItem().isDamaged()), t.server(ServerPlayer::getMainHandItem));
                    t.check("whole", t.server(p -> p.getHealth() == p.getMaxHealth() && p.getFoodData().getFoodLevel() == 20
                            && p.getActiveEffects().isEmpty()), t.server(ServerPlayer::getHealth));
                    t.check("with what the lesson needs", t.server(p -> Gifts.has(p, Gift.BREAK)), "");
                    t.check("and whoever asks for another one stays in this", t.server(p -> !Lessons.start(p, LessonPlan.BEAT)
                            && !Lessons.tryOut(p, Ability.ASH_GLIDE)), "");
                }).at(10, () -> server(this::spend));
    }

    private Scene left(String how, Runnable way) {
        return dressed("lesson-left-" + how).at(20, () -> {
            t.shot("inside");
            way.run();
        }).during(21, 24, () -> { }).until(25, "outside", 200, () -> {
            if (how.equals("rim") && t.mc.level != null && Places.is(t.mc.level)) {
                t.press(t.mc.options.keyDown);
            }
            return out() && t.mc.screen == null;
        }).at(26, () -> {
            t.release(t.mc.options.keyDown);
            ArenaSettings.saga(true);
            asBefore(how);
            t.check("to where they were", how.equals("command") || t.server(ServerPlayer::position).distanceTo(from) < 0.05,
                    t.server(ServerPlayer::position));
            t.shot("outside");
        }).at(30, () -> { });
    }

    private void rim() {
        t.press(t.mc.options.keyDown);
    }

    private void menu() {
        t.mc.setScreen(new PauseScreen(true));
        for (var each : t.mc.screen.children()) {
            if (each instanceof Button button && button.getMessage().getString().equals(Component.translatable("place.doomforge.leave").getString())) {
                button.onPress();
                return;
            }
        }
        t.check("the menu has the way out", false, "");
    }

    /** By some way that the mod knows nothing of. */
    private void command() {
        server(p -> p.teleportTo(p.server.overworld(), from.x + 6, from.y, from.z, Set.of(), 0, 0));
    }

    private void creative() {
        server(p -> p.setGameMode(GameType.CREATIVE));
        before.put("mode", "creative");
    }

    private void off() {
        ArenaSettings.saga(false);
    }

    /** The world is closed in the middle, which here is also a server that stops. */
    private Scene relog() {
        return dressed("lesson-left-world").at(12, () -> ArenaSettings.lessonsForGood(true)).at(20, t::leaveAndComeBack)
                .until(22, "outside again", 1200, this::out).at(24, () -> {
                    asBefore("closing the world");
                    ArenaSettings.lessonsForGood(false);
                }).at(40, () -> t.shot("back")).at(200, () -> { }); // What is written is read again a while later.
    }

    /** The game dies in the middle: what comes back from the disk is somebody inside, with what was lent. */
    private Scene crash() {
        CompoundTag[] inside = new CompoundTag[1];
        return dressed("lesson-left-crash").at(12, () -> ArenaSettings.lessonsForGood(true)).at(20, () -> {
            inside[0] = t.server(p -> p.saveWithoutId(new CompoundTag()));
            t.leaveAndComeBack(() -> {
                try {
                    Path file = t.mc.gameDirectory.toPath().resolve("saves").resolve("playtest").resolve("level.dat");
                    CompoundTag level = read(file);
                    level.getCompound("Data").put("Player", inside[0]);
                    NbtIo.writeCompressed(level, file);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }).until(22, "outside again", 1200, this::out).at(24, () -> {
            t.check("they had been saved inside", inside[0].getString("Dimension").equals("doomforge:held_days")
                    && inside[0].toString().contains("emerald"), inside[0].getString("Dimension"));
            asBefore("the game died");
            ArenaSettings.lessonsForGood(false);
        }).at(200, () -> { });
    }

    /** Nothing in there kills, but a command does. What falls is theirs, and all of it. */
    private Scene death() {
        return dressed("lesson-left-death").at(20, () -> {
            server(p -> p.hurt(p.damageSources().generic(), 1000));
            t.check("nothing in there takes the last half heart", t.health(t.player()) == 1, t.health(t.player()));
            server(ServerPlayer::kill);
        }).at(30, () -> t.player().respawn()).until(32, "up again", 200, this::out).at(44, () -> {
            t.mc.setScreen(null);
            String grave = t.server(p -> WorldRecord.take(p).getCompound("graves").toString());
            t.check("the tombstone is where they came from", t.server(p -> Graves.of(p).all().stream().anyMatch(g ->
                    g.spot().dimension() == Level.OVERWORLD && g.spot().at().distanceTo(from) < 1)), grave);
            t.check("with what was theirs", List.of("diamond", "iron_sword", "iron_boots", "torch").stream().allMatch(grave::contains)
                    && grave.contains("200"), grave);
            t.check("the flask stays with them, as in any death", t.server(p -> p.getInventory().countItem(ProgressRegistry.EMBER_FLASK.get())) == 1, "");
            t.check("and nothing of what was not", !grave.contains("emerald") && !grave.contains("wooden_sword"), grave);
            Map<String, String> now = t.server(LessonScenes::things);
            for (String what : List.of("embers", "abilities", "gifts")) {
                t.check("up again: " + what, before.get(what).equals(now.get(what)), now.get(what) + " was " + before.get(what));
            }
            t.check("and out of the lesson", t.server(p -> !Lessons.in(p)) && pupil.view() == null, pupil.view());
        });
    }

    /** Each in a room of their own, one of them playing with delay, who is thrown out in the middle of it. */
    private Scene two() {
        int[] mould = new int[1];
        UUID[] who = new UUID[1];
        int[] waited = new int[1];
        return new Scene("pair-lesson").at(-8, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            t.other().play(o -> {
                ArenaSettings.saga(true);
                ArenaSettings.newCore(true);
                o.holdLook = false;
            });
            t.holdLook = false;
            t.other().mayLeave();
            t.delay(2);
        }).at(-2, () -> t.other().server(p -> {
            dress(p);
            who[0] = p.getUUID();
            return null;
        })).at(0, () -> {
            t.check("both go in", t.server(p -> Lessons.start(p, LessonPlan.BEAT)) && t.other().server(p -> Lessons.start(p, LessonPlan.PARRY)), "");
        }).until(1, "both are at it", 400, () -> t.mc.level != null && Places.is(t.mc.level) && pupil.mould() != null
                && t.other().server(p -> LessonView.of(p).map(view -> view.phase() == Phase.PLAY).orElse(false))).at(2, () -> {
                    t.check("each in a room of their own", !t.server(Places::room).equals(t.other().server(Places::room)), t.other().server(Places::room));
                    int theirs = t.other().ask(o -> o.mc.level.getEntitiesOfClass(Mould.class, o.player().getBoundingBox().inflate(40)).size());
                    t.check("with one Mould", theirs == 1, theirs);
                    String title = t.other().ask(o -> LessonHud.written().getFirst());
                    t.check("and each reads theirs", title.equals("Parry") && LessonHud.written().getFirst().equals("Beat"), title);
                    mould[0] = t.other().server(p -> {
                        Mould near = p.serverLevel().getEntitiesOfClass(Mould.class, p.getBoundingBox().inflate(20)).getFirst();
                        p.connection.teleport(near.getX(), near.getY(), near.getZ() + 2.3, 180, 5);
                        return near.getId();
                    });
                }).until(4, "the second one parries with delay", 600, () -> {
                    int id = mould[0];
                    if (waited[0]++ % 50 == 0) {
                        t.other().play(o -> Reflex.to(id, Reflex.Move.GUARD, 1));
                    }
                    return t.other().server(p -> LessonView.of(p).map(view -> view.phase() == Phase.PASSED).orElse(false));
                }).at(8, () -> t.other().shot("good")).at(14, () -> t.other().server(p -> {
                    spend(p);
                    return null;
                })).at(18, () -> t.other().server(p -> {
                    p.connection.disconnect(Component.literal("playtest"));
                    return null;
                })).until(20, "the second one is gone", 200, () -> !t.other().in()).at(30, () -> {
                    CompoundTag saved = t.server(p -> read(p.server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(who[0] + ".dat")));
                    // Still inside: they are taken out as they come back, as in lesson-left-world.
                    t.check("nothing is left to give back", !saved.getCompound("neoforge:attachments").contains("doomforge:lesson_kept"),
                            saved.getCompound("neoforge:attachments").getAllKeys());
                    t.check("with what they had", saved.get("Inventory").toString().equals(before.get("pack")), saved.get("Inventory"));
                    t.check("as they were", saved.getFloat("Health") == 11 && saved.getInt("foodLevel") == 13 && saved.getInt("XpLevel") == 4,
                            saved.getFloat("Health") + " " + saved.getInt("foodLevel") + " " + saved.getInt("XpLevel"));
                    t.check("and the first one goes on with theirs", t.server(Lessons::in) && pupil.mould() != null, "");
                    server(Places::leave);
                }).until(32, "out", 200, this::out).at(36, () -> { });
    }

    private static CompoundTag read(Path file) {
        try {
            return NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---- The way in

    private Scene refusals() {
        return new Scene("lesson-refusals").at(-8, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            server(this::dress);
        }).at(0, () -> {
            server(p -> p.setGameMode(GameType.CREATIVE));
            t.check("not in creative", t.server(p -> !Lessons.start(p, LessonPlan.BEAT) && !Lessons.in(p)), "");
        }).at(4, () -> t.shot("creative")).at(8, () -> server(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.server.setDifficulty(Difficulty.PEACEFUL, true);
        })).at(10, () -> {
            t.check("not in peace", t.server(p -> !Lessons.tryOut(p, Ability.BOLT) && !Lessons.in(p)), "");
            server(p -> p.server.setDifficulty(Difficulty.NORMAL, true));
        }).at(40, () -> {
            Husk husk = t.spawn(EntityType.HUSK, 8, 0, false);
            server(p -> {
                husk.setTarget(p);
                before.clear();
                before.putAll(things(p));
            });
        }).at(44, () -> {
            t.check("not with an enemy after them", t.server(p -> !Lessons.start(p, LessonPlan.BEAT) && !Lessons.in(p)), "");
            t.check("and nothing of theirs has been touched", t.server(LessonScenes::things).equals(before), t.server(LessonScenes::things));
        }).at(48, () -> t.shot("chased")).at(52, () -> {
            ArenaSettings.newCore(false);
            t.check("nor with the combat of before", t.server(p -> !Lessons.start(p, LessonPlan.BEAT)), "");
            ArenaSettings.saga(false);
            t.check("nor without the saga", t.server(p -> !Lessons.start(p, LessonPlan.BEAT) && !Lessons.tryOut(p, Ability.BOLT)), "");
        }).at(56, () -> { });
    }

    /** The page of the forge, in the smallest window and both languages, and into a lesson from it. */
    private Scene page() {
        return forge.atForge("lesson-page").at(-12, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            forge.embers(12);
        }).at(-9, () -> server(p -> SagaRecord.change(p, saga -> saga.lessons(was -> was.finishing("beat").skipping("dash").leaving("roll", 1)))))
                .at(-1, () -> server(p -> SagaRecord.change(p, saga -> saga.lessons(was -> was.offering("parry"))))).at(0, () -> {
            forge.language("es_es");
            t.mc.getWindow().setWindowed(640, 480);
        }).at(4, () -> forge.stroke(GLFW.GLFW_KEY_5)).until(6, "the guide is drawn", 100, () -> !forge.screen().guideFaults().contains("not drawn"))
                .at(7, () -> t.check("the names fit at the top", forge.screen().guideFaults().isEmpty(),
                forge.screen().guideFaults())).at(8, () -> forge.stroke(GLFW.GLFW_KEY_6)).at(12, () -> t.shot("es"))
                .at(13, () -> forge.stroke(GLFW.GLFW_KEY_DOWN)).at(15, () -> {
            t.shot("es-next");
            forge.stroke(GLFW.GLFW_KEY_DOWN);
        }).at(16, () -> {
            forge.language("en_us");
            forge.stroke(GLFW.GLFW_KEY_5);
        }).at(19, () -> {
            t.check("and in English", forge.screen().guideFaults().isEmpty(), forge.screen().guideFaults());
            forge.stroke(GLFW.GLFW_KEY_6);
        }).at(21, () -> t.shot("en")).at(22, () -> forge.stroke(GLFW.GLFW_KEY_1)).at(24, () -> t.shot("tree")).at(25, () ->
                forge.stroke(GLFW.GLFW_KEY_6)).at(26, () -> forge.hold(GLFW.GLFW_KEY_J)).at(46, () -> {
                    forge.letGo(GLFW.GLFW_KEY_J);
                    t.check("they know it already", t.server(p -> SagaRecord.of(p).lessons().skipped().contains("critical")),
                            t.server(p -> SagaRecord.of(p).lessons()));
                    t.mc.getWindow().setWindowed(854, 480);
                    forge.stroke(GLFW.GLFW_KEY_UP);
                }).at(52, () -> {
                    t.shot("wide");
                    forge.hold(GLFW.GLFW_KEY_ENTER);
                }).until(54, "the one that was chosen begins", 200, () -> t.mc.level != null && Places.is(t.mc.level) && pupil.view() != null
                        && pupil.view().lesson() == LessonPlan.PARRY && t.mc.screen == null).at(60, () -> server(Places::leave))
                .until(62, "out", 200, this::out).at(66, () -> { });
    }

    /** Every text of every step in the smallest window, with the longest thing that can be under it. */
    private Scene texts(String language) {
        Scene scene = new Scene("lesson-texts-" + language).at(-8, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            forge.language(language);
            t.mc.getWindow().setWindowed(640, 480);
            t.holdLook = false;
            server(this::dress);
        }).at(0, () -> t.check("they go in", t.server(p -> Lessons.tryOut(p, Ability.WALL_JUMP)), ""))
                .until(1, "they are in the room", 200, () -> t.mc.level != null && Places.is(t.mc.level) && pupil.view() != null && t.mc.screen == null);
        int tick = 20;
        scene.at(tick, () -> t.shot("trying"));
        for (LessonPlan plan : LessonPlan.values()) {
            for (int row = 0; row < plan.steps().size(); row++) {
                int number = row;
                tick += 4;
                scene.at(tick, () -> server(p -> LessonView.show(p, new LessonView(plan, null, number == 1 ? Phase.SHOW : Phase.PLAY, number,
                        p.level().getGameTime(), 22, number + 1, 3, List.of(Mark.DONE, Mark.JUST, Mark.MISSED), Cause.TIRED, number == 2))));
                scene.at(tick + 3, () -> {
                    t.check(plan.id() + "-" + (number + 1) + ": its name and the step do not touch", !LessonHud.crowded(), LessonHud.written());
                    t.shot(plan.id() + "-" + (number + 1));
                });
            }
        }
        return scene.at(tick + 4, () -> server(Places::leave)).until(tick + 5, "out", 200, this::out).at(tick + 8, () -> {
            forge.language("en_us");
            t.mc.getWindow().setWindowed(854, 480);
        }).at(tick + 12, () -> { });
    }

    // ---- To try something of the tree

    /** Each of them, by somebody who knows one: they have it inside with what it grows from, and outside nothing has changed. */
    private Scene tries() {
        Scene scene = new Scene("lesson-try-all").at(-8, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            t.holdLook = false;
            server(this::dress);
        });
        int tick = 0;
        for (Ability ability : Ability.values()) {
            String name = ability.name().toLowerCase(Locale.ROOT);
            scene.at(tick, () -> {
                from = t.server(ServerPlayer::position);
                t.check(name + " can be tried", t.server(p -> Lessons.tryOut(p, ability)), "");
            }).until(tick + 1, "in with " + name, 200, () -> t.mc.level != null && Places.is(t.mc.level) && pupil.view() != null
                    && pupil.view().tried() == ability && t.mc.screen == null);
            scene.at(tick + 12, () -> {
                Set<Ability> expected = EnumSet.copyOf(AbilityTree.withWhatItNeeds(ability));
                expected.add(Ability.BOLT);
                Set<Ability> has = t.server(p -> Arrays.stream(Ability.values()).filter(a -> Abilities.has(p, a)).collect(Collectors.toSet()));
                t.check(name + ": that and what it grows from", has.equals(expected), has);
                t.check(name + ": a weapon for it", t.server(p -> CombatWeapons.isComboWeapon(p.getMainHandItem())), t.server(ServerPlayer::getMainHandItem));
                t.shot(name);
                server(Places::leave);
            }).until(tick + 13, "out of " + name, 200, () -> out() && t.mc.screen == null).at(tick + 14, () -> asBefore(name));
            tick += 18;
        }
        return scene.at(tick, () -> { });
    }

    /** With the keys: up, and up again in the air, and outside no more. */
    private Scene tryJump() {
        double[] high = new double[2];
        return new Scene("lesson-try-jump").at(-8, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            t.holdLook = false;
            t.knowOnly();
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).at(0, () -> t.check("they go in", t.server(p -> Lessons.tryOut(p, Ability.DOUBLE_JUMP)), ""))
                .until(1, "they are in the room", 200, () -> t.mc.level != null && Places.is(t.mc.level) && pupil.view() != null && t.mc.screen == null)
                .at(20, () -> t.tap(t.mc.options.keyJump)).at(27, () -> t.tap(t.mc.options.keyJump)).during(21, 48, () ->
                        high[0] = Math.max(high[0], t.player().getY() - AnvilRoom.FLOOR - 1)).at(32, () -> t.shot("twice")).at(50, () -> {
                            t.check("twice in the air", high[0] > 1.9, high[0]);
                            server(Places::leave);
                        }).until(52, "out", 200, this::out).at(60, () -> {
                            from = t.player().position();
                            t.tap(t.mc.options.keyJump);
                        }).at(67, () -> t.tap(t.mc.options.keyJump)).during(61, 88, () -> high[1] = Math.max(high[1], t.player().getY() - from.y))
                .at(90, () -> t.check("once outside, as before", high[1] > 1 && high[1] < 1.5, high[1]));
    }

    /** With T on a node of the page, by whoever has nothing to pay for it. */
    private Scene tryFromTree() {
        return forge.atForge("lesson-try-tree").at(-12, () -> {
            ArenaSettings.saga(true);
            t.knowOnly(Ability.BOLT);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).at(0, () -> t.holdLook = false).at(2, () -> forge.click(Ability.ASH_GLIDE)).at(4, () -> forge.unclick()).at(8, () -> t.shot("node")).at(10, () ->
                forge.hold(GLFW.GLFW_KEY_T)).until(12, "they are trying it", 200, () -> t.mc.level != null && Places.is(t.mc.level)
                        && pupil.view() != null && pupil.view().tried() == Ability.ASH_GLIDE && t.mc.screen == null).at(30, () -> {
                            t.shot("trying");
                            server(Places::leave);
                        }).until(32, "out", 200, this::out).at(36, () -> {
                            t.check("nothing has been bought", !forge.knows(Ability.ASH_GLIDE) && forge.embersLeft() == 0, forge.embersLeft());
                            t.tap(t.mc.options.keyUse);
                        }).at(44, () -> forge.click(Ability.BOLT)).at(46, () -> forge.unclick()).at(50, () -> {
                            t.shot("theirs");
                            forge.hold(GLFW.GLFW_KEY_T);
                        }).at(60, () -> t.check("what they know is not tried", t.mc.screen != null && !t.server(Lessons::in), "")).at(64, forge::close);
    }

    // ---- Which one is offered

    private Scene offers() {
        BlockPos[] fire = new BlockPos[1];
        return new Scene("lesson-offers").at(-8, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            server(p -> {
                SagaModule.meet(p);
                Gifts.setAll(p, true); // Or what they learn would be told before.
            });
            fire[0] = BlockPos.containing(t.x, t.y, t.z + 3);
            server(p -> {
                p.serverLevel().setBlockAndUpdate(fire[0], ProgressRegistry.FORGE.get().defaultBlockState().setValue(ForgeBlock.LIT, true));
                p.getStats().setValue(p, Stats.CUSTOM.get(Stats.PLAY_TIME), 1000);
                SagaRecord.change(p, saga -> saga.lessons(was -> was.dying("minecraft:zombie").dying("minecraft:zombie")));
            });
        }).at(0, () -> server(p -> {
            Zombie zombie = EntityType.ZOMBIE.create(p.serverLevel());
            p.hurt(p.damageSources().mobAttack(zombie), 1000);
        })).at(10, () -> t.player().respawn()).until(12, "up again", 200, this::out).at(24, () -> {
            t.mc.setScreen(null);
            t.check("three deaths to the same one", t.server(p -> SagaRecord.of(p).lessons().deaths().getOrDefault("minecraft:zombie", 0)) == 3,
                    t.server(p -> SagaRecord.of(p).lessons()));
            server(p -> Forges.rest(p, fire[0]));
            t.check("nobody is taught in their first half an hour", offered().isEmpty(), offered());
            server(p -> {
                p.getStats().setValue(p, Stats.CUSTOM.get(Stats.PLAY_TIME), 40000);
                Lessons.reset(p); // They have just come in: they have not had the time to forget anything.
            });
        }).at(40, () -> {
            server(p -> Forges.rest(p, fire[0]));
            t.check("then they are offered what keeps them alive", offered().equals(Set.of("roll")), offered());
        }).shots(t, 60, 120, 180, 240).at(260, () -> {
            server(p -> Forges.rest(p, fire[0]));
            t.check("whoever only uses the forge again still has it", offered().equals(Set.of("roll")), offered());
            server(p -> {
                p.getStats().setValue(p, Stats.CUSTOM.get(Stats.PLAY_TIME), 43000);
                Forges.rest(p, fire[0]);
            });
            t.check("whoever rests later without an answer has given one", offered().isEmpty(), offered());
        }).at(270, () -> {
            server(p -> Forges.rest(p, fire[0]));
            t.check("and nothing else is offered for those deaths", offered().isEmpty(), offered());
        }).at(280, () -> { });
    }

    /** As it is lived: they use the forge, and what opens at once says that there is a lesson and where. */
    private Scene offeredAtForge() {
        return forge.atForge("lesson-offered").at(-10, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            server(p -> {
                SagaModule.meet(p);
                Gifts.setAll(p, true);
                p.getStats().setValue(p, Stats.CUSTOM.get(Stats.PLAY_TIME), 40000);
                Lessons.reset(p);
                SagaRecord.change(p, saga -> saga.lessons(was -> was.dying("minecraft:zombie").dying("minecraft:zombie").dying("minecraft:zombie")));
            });
            t.holdLook = false;
        }).until(2, "the forge is open", 200, () -> t.mc.screen != null).at(12, () -> {
            t.check("a lesson has been offered", offered().equals(Set.of("roll")), offered());
            t.shot("forge");
        }).at(14, () -> forge.stroke(GLFW.GLFW_KEY_6)).at(18, () -> t.shot("page")).at(20, () -> forge.hold(GLFW.GLFW_KEY_ENTER)).until(22, "the one that was offered begins", 200, () ->
                t.mc.level != null && Places.is(t.mc.level) && pupil.view() != null && pupil.view().lesson() == LessonPlan.ROLL
                        && t.mc.screen == null).at(40, () -> {
                            t.shot("inside");
                            server(Places::leave);
                        }).until(42, "out", 200, this::out).at(46, () -> { });
    }

    private Set<String> offered() {
        return t.server(p -> SagaRecord.of(p).lessons().offered());
    }

    /** With everything off, as today: no sixth page, no T and nothing to rest for. */
    private Scene closed() {
        return forge.atForge("lesson-closed").at(-12, () -> {
            t.knowOnly(Ability.BOLT);
            forge.embers(3);
        }).at(2, () -> forge.stroke(GLFW.GLFW_KEY_6)).at(6, () -> t.shot("no-page")).at(8, () -> forge.click(Ability.DOUBLE_JUMP))
                .at(10, () -> forge.unclick()).at(14, () -> {
                    t.shot("no-try");
                    forge.hold(GLFW.GLFW_KEY_T);
                }).at(24, () -> {
                    t.check("nobody goes anywhere", out() && t.mc.screen != null && !t.server(Lessons::in), "");
                    forge.close();
                });
    }
}
