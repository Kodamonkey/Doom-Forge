package dev.doomforge.progress.client;

import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.FoeConfig;
import dev.doomforge.config.GraveConfig;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.MurkConfig;
import dev.doomforge.config.ProgressConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.guide.core.Arg;
import dev.doomforge.guide.core.Arg.Fact;
import dev.doomforge.guide.core.GuideFacts;
import dev.doomforge.guide.core.GuideFacts.Loss;
import dev.doomforge.guide.core.NextStep;
import dev.doomforge.guide.core.OreDepth;
import dev.doomforge.murk.Murk;
import dev.doomforge.path.core.Road;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.EmberFlaskItem;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.ProgressState;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.progress.core.Tempering;
import dev.doomforge.progress.net.NextStepPayload;
import dev.doomforge.sorcery.QuickChoice;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;

/** What the quick guide asks the game: the player's keys and progress, and the numbers of this world. */
final class GuideWords {
    private GuideWords() {
    }

    /** @param told what the server answered, or null while it has not */
    static GuideFacts facts(LocalPlayer player, @Nullable NextStepPayload told) {
        ProgressState state = ProgressAttachments.of(player).state();
        boolean hadForge = !ProgressAttachments.of(player).forges().isEmpty();
        boolean finished = DeepAttachments.of(player).victories() > 0;
        NextStep next = told != null ? told.step()
                : NextStep.of(Road.next(state, hadForge, finished).goal(), true, MurkConfig.enabled());
        Level level = player.level();
        return new GuideFacts(next, hadForge, level.dimension() == Level.OVERWORLD, finished, state.seals().size(), state.embers(),
                ProgressConfig.enabled() ? state.known() : EnumSet.allOf(Ability.class), ProgressConfig.enabled(),
                ServerConfig.combatEnabled(), GuardConfig.guard().enabled(), FoeConfig.active(), ServerConfig.newCore(),
                MurkConfig.enabled() && level.getDifficulty() != Difficulty.PEACEFUL, Murk.golden(level),
                Loss.of(told != null && told.keeps(), GraveConfig.enabled(), level.getLevelData().isHardcore()))
                .quick(QuickChoice.abilities(player), QuickChoice.open());
    }

    /** One of ours; the text around it says what it is about. */
    static Component words(String id, List<Arg> args) {
        return Component.translatable("book.doomforge." + id, args.stream().map(GuideWords::value).toArray());
    }

    static Component words(String id) {
        return words(id, List.of());
    }

    private static Component value(Arg arg) {
        return switch (arg) {
            case Arg.Key key -> isSet(key.name()) ? gold(keyName(key.name()))
                    : words("screen.no_key").copy().withColor(Ui.RED & 0xFFFFFF);
            case Arg.Word word -> gold(Component.translatable(word.key()));
            case Fact fact -> gold(Component.literal(number(value(fact))));
        };
    }

    private static Component gold(Component text) {
        return text.copy().withColor(Ui.GOLD & 0xFFFFFF);
    }

    /** By name, so that nothing here depends on the part of the mod that adds each one. */
    @Nullable
    static KeyMapping key(String name) {
        for (KeyMapping key : Minecraft.getInstance().options.keyMappings) {
            if (key.getName().equals(name)) {
                return key;
            }
        }
        return null;
    }

    static boolean isSet(String name) {
        KeyMapping key = key(name);
        return key != null && !key.isUnbound();
    }

    static Component keyName(String name) {
        KeyMapping key = key(name);
        return key == null ? words("screen.no_key") : key.getTranslatedKeyMessage();
    }

    private static double value(Fact fact) {
        LocalPlayer player = Minecraft.getInstance().player;
        ProgressState state = ProgressAttachments.of(player).state();
        return switch (fact) {
            case SEALS -> state.seals().size();
            case ALL_SEALS -> Seal.values().length;
            case EMBERS -> state.embers();
            case CHAIN_HITS -> ServerConfig.combat().hitCount();
            case STREAK_HITS -> GuardConfig.critical(WeaponKind.NORMAL).streakHits();
            case CRITICAL_TIMES -> swordCritical(player);
            case FORGE_TIMES -> EmberSource.FORGE.times();
            case HEART_TIMES -> EmberSource.HEART.times();
            case RIVAL_TIMES -> EmberSource.KNIGHT.times();
            case GUARDIAN_EMBERS -> EmberSource.OREN.embers();
            case LAST_EMBERS -> EmberSource.VHAL.embers();
            case ORE_TOP -> OreDepth.TOP;
            case ORE_BEST -> OreDepth.BEST;
            case FLASK_DRINKS -> EmberFlaskItem.capacity(player);
            case FLASK_HEARTS -> ProgressConfig.flaskHeal() / 2;
            case TEMPER_LEVELS -> Tempering.MAX_LEVEL;
            case TEMPER_PERCENT -> ProgressConfig.temperDamage() * 100;
            case TEMPER_INGOTS -> IntStream.range(0, Tempering.MAX_LEVEL).map(Tempering::cost).sum();
            case SET_PERCENT -> ServerConfig.vesperiteSetRegen() * 100;
            case MURK_TOP -> MurkConfig.shape().top();
            case MURK_SAFE -> MurkConfig.shape().safeRadius();
            case BREATH_MINUTES -> MurkConfig.breath().maxTicks() / 1200.0;
            case BREATH_REFILL -> MurkConfig.breath().refillTicks() / 20.0;
            case MURK_HEARTS -> MurkConfig.damagePerSecond() / 2;
            case LANTERN_BLOCKS -> MurkConfig.lanternRadius();
            case FORGE_BLOCKS -> ProgressConfig.murkRadius();
            case HEART_BLOCKS -> MurkConfig.heartRadius();
        };
    }

    /** Times the damage of a sword. The other weapons have theirs. */
    private static float swordCritical(LocalPlayer player) {
        CriticalTuning critical = GuardConfig.critical(WeaponKind.NORMAL);
        float times = ServerConfig.newCore() ? MoveTable.SWORD.spec(Move.CRITICAL, 0).damage() : critical.hit().damageFraction();
        return Abilities.has(player, Ability.DEEP_FINISH) ? times * critical.deepDamage() : times;
    }

    /** With one decimal at most, and only if it has any. */
    private static String number(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        return rounded == Math.rint(rounded) ? Integer.toString((int) rounded) : Double.toString(rounded);
    }
}
