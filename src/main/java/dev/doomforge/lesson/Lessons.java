package dev.doomforge.lesson;

import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.config.LessonConfig;
import dev.doomforge.config.SagaConfig;
import dev.doomforge.gear.GearItems;
import dev.doomforge.lesson.core.LessonPlan;
import dev.doomforge.place.Places;
import dev.doomforge.place.core.AnvilRoom;
import dev.doomforge.place.core.PlaceId;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.EmberFlaskItem;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.AbilityTree;
import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.core.Act;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The way into the lessons of the Small Anvil and out of them, and what is known of each player's. */
public final class Lessons {
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private Lessons() {
    }

    static void register(IEventBus bus) {
        Places.beforeLeaving(Lessons::leaves);
        bus.addListener(Lessons::onLevelTick);
        // Before what they carry falls, and after most of what could still save them.
        bus.addListener(EventPriority.LOW, Lessons::onDeath);
        bus.addListener(Lessons::onChangedDimension);
        bus.addListener(EventPriority.HIGH, Lessons::onLogin);
        bus.addListener(Lessons::onServerStopped);
    }

    // What others ask.

    /** How many they have finished. Those that they said they knew do not count. */
    public static int count(Player player) {
        return SagaRecord.of(player).lessons().done().size();
    }

    /** They have done or turned down the last one that was offered to them. Always, where there are none. */
    public static boolean caughtUp(Player player) {
        return !LessonConfig.open() || SagaRecord.of(player).lessons().caughtUp();
    }

    /** They are in one, or trying something: nothing that they do counts outside. On the server. */
    public static boolean in(Player player) {
        return Belongings.kept(player);
    }

    // In.

    /** Takes them to the Small Anvil for it. If it cannot be, they are told why and nothing happens. */
    public static boolean start(ServerPlayer player, LessonPlan plan) {
        if (!LessonConfig.open()) {
            return refuse(player, "lessons_closed");
        }
        int from = SagaRecord.of(player).lessons().steps().getOrDefault(plan.id(), 0);
        return enter(player, WeaponKind.NORMAL::equals, (who, room) -> {
            Gifts.lend(who, plan.lends());
            return Session.lesson(who, room, plan, from);
        });
    }

    /** The same, to try something of the tree with all that it grows from, whether they know it or not. */
    public static boolean tryOut(ServerPlayer player, Ability ability) {
        boolean twin = ability == Ability.DOUBLE_EDGE || Form.of(ability).isPresent();
        return enter(player, twin ? WeaponKind.LIGHT::equals : kind -> true, (who, room) -> {
            Abilities.lend(who, AbilityTree.withWhatItNeeds(ability));
            if (ability == Ability.DEEP_FLASK && !who.getInventory().contains(stack -> stack.is(ProgressRegistry.EMBER_FLASK))) {
                who.getInventory().add(new ItemStack(ProgressRegistry.EMBER_FLASK.get()));
            }
            EmberFlaskItem.refill(who);
            return Session.tries(who, room, ability);
        });
    }

    private static boolean enter(ServerPlayer player, Predicate<WeaponKind> weapon, BiFunction<ServerPlayer, AnvilRoom, Session> begin) {
        if (player.isCreative()) {
            return refuse(player, "lesson_creative");
        }
        if (player.level().getDifficulty() == Difficulty.PEACEFUL) {
            return refuse(player, "lesson_peaceful");
        }
        if (in(player)) {
            return false; // Asked twice. What they really have is already put away, and this is not it.
        }
        boolean open = Places.refusal(player, PlaceId.SMALL_ANVIL).isEmpty();
        if (open) {
            Belongings.keep(player);
        }
        if (!Places.enter(player, PlaceId.SMALL_ANVIL)) { // It says why.
            if (open) {
                Belongings.forget(player);
            }
            return false;
        }
        AnvilRoom room = Places.room(player).orElseThrow();
        player.removeAllEffects();
        arm(player, weapon);
        Belongings.mend(player);
        SESSIONS.put(player.getUUID(), begin.apply(player, room));
        return true;
    }

    private static boolean refuse(ServerPlayer player, String why) {
        NoticePayload.send(player, NoticePayload.Kind.REFUSED, Component.translatable("refused.doomforge." + why), Component.empty());
        return false;
    }

    /** A weapon of that kind in their hand, of theirs if they have one. */
    private static void arm(ServerPlayer player, Predicate<WeaponKind> kind) {
        Inventory pack = player.getInventory();
        Predicate<ItemStack> good = stack -> CombatWeapons.isComboWeapon(stack) && kind.test(CombatWeapons.kind(stack));
        if (good.test(pack.getSelected())) {
            return;
        }
        ItemStack before = pack.getSelected();
        for (int slot = 0; slot < pack.items.size(); slot++) {
            if (good.test(pack.getItem(slot))) {
                pack.setItem(pack.selected, pack.getItem(slot));
                pack.setItem(slot, before);
                return;
            }
        }
        pack.setItem(pack.selected, new ItemStack(kind.test(WeaponKind.NORMAL) ? Items.WOODEN_SWORD : GearItems.VESPERITE_DAGGERS.get()));
        pack.add(before); // If there is no room for it, it waits with all the rest.
    }

    // Out.

    /** For the playtest: between two scenes. */
    public static void reset(ServerPlayer player) {
        leaves(player);
        Habits.reset(player);
    }

    /** Called on every way out, while they are still inside. Once is enough, and again does nothing. */
    private static void leaves(ServerPlayer player) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            if (session.engine() != null && !session.engine().done() && session.engine().row() > 0) {
                String id = session.engine().plan().id();
                int row = session.engine().row();
                SagaRecord.change(player, saga -> saga.lessons(was -> was.done().contains(id) ? was : was.leaving(id, row)));
            }
            session.end();
        }
        Belongings.giveBack(player);
    }

    static void done(ServerPlayer player, LessonPlan plan) {
        SagaRecord.change(player, saga -> saga.lessons(was -> was.finishing(plan.id())));
    }

    /** They say that they know it already: it is not offered again. */
    public static void know(ServerPlayer player, LessonPlan plan) {
        if (LessonConfig.open() && !SagaRecord.of(player).lessons().done().contains(plan.id())) {
            SagaRecord.change(player, saga -> saga.lessons(was -> was.skipping(plan.id())));
        }
    }

    /** What they do, as it is told to everybody. */
    static void onAct(ServerPlayer player, Act act) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null) {
            session.onAct(act);
        } else {
            Habits.onAct(player, act);
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide() || !Places.is(event.getLevel())) {
            return;
        }
        for (Session session : List.copyOf(SESSIONS.values())) {
            ServerPlayer player = session.pupil();
            boolean there = player.isAlive() && Places.room(player).filter(room -> room == session.room()).isPresent();
            boolean goesOn = there && SagaConfig.enabled() && Belongings.kept(player) && player.gameMode.isSurvival()
                    && event.getLevel().getDifficulty() != Difficulty.PEACEFUL;
            if (goesOn && session.tick()) {
                continue;
            }
            if (Places.is(player.level()) && player.isAlive()) {
                Places.leave(player);
            } else {
                leaves(player);
            }
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Belongings.kept(player)) {
            leaves(player);
        }
    }

    /** By some way that is not ours. */
    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTo() != Places.HELD) {
            leaves(player);
        }
    }

    /** The game died in the middle of one. Whoever is still inside gets it all back on their way out. */
    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !Places.is(player.level())) {
            leaves(player);
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
    }
}
