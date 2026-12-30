package dev.doomforge.guide.core;

import dev.doomforge.guide.core.Arg.Fact;
import dev.doomforge.guide.core.Arg.Key;
import dev.doomforge.guide.core.Arg.Word;
import dev.doomforge.guide.core.GuideFacts.Loss;
import dev.doomforge.guide.core.Piece.Control;
import dev.doomforge.guide.core.Piece.Cue;
import dev.doomforge.guide.core.Piece.Heading;
import dev.doomforge.guide.core.Piece.Lead;
import dev.doomforge.guide.core.Piece.Sign;
import dev.doomforge.guide.core.Piece.Text;
import dev.doomforge.guide.core.Piece.Thing;
import dev.doomforge.progress.core.Ability;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** What the quick guide says to each player. */
public final class Book {
    private static final Key STRIKE = new Key("key.attack");
    private static final Key USE = new Key("key.use");
    private static final Key DASH = new Key("key.doomforge.dash");
    private static final Key MAP = new Key("key.doomforge.map");
    private static final Set<Ability> LIGHT = EnumSet.of(Ability.DOUBLE_EDGE, Ability.WIND_BLADE, Ability.STEEL_CROSS,
            Ability.COUNTER_EDGE, Ability.EDGE_STORM);

    private final GuideFacts facts;
    private final List<Piece> pieces = new ArrayList<>();

    private Book(GuideFacts facts) {
        this.facts = facts;
    }

    public static List<Piece> page(Chapter chapter, GuideFacts facts) {
        Book book = new Book(facts);
        switch (chapter) {
            case NEXT -> book.next();
            case CONTROLS -> book.controls();
            case FIGHT -> book.fight();
            case ABILITIES -> book.abilities();
            case MATERIALS -> book.materials();
            case MURK -> {
                book.murk();
                book.death();
            }
        }
        return List.copyOf(book.pieces);
    }

    private void next() {
        switch (facts.next()) {
            case FORGE -> {
                lead(facts.hadForge() ? "next.forge_again" : "next.forge", USE);
                text("next.forge.why");
            }
            case GUARDIAN -> {
                lead("next.guardian", Fact.SEALS, Fact.ALL_SEALS);
                text("next.guardian.why", new Word("screen.doomforge.tab.descend"));
            }
            case DOOR -> {
                lead("next.door", new Word("screen.doomforge.tab.descend"));
                text("next.door.why");
            }
            case HEART -> lead("next.heart");
            case ECHO -> lead("next.echo", new Word("screen.doomforge.tab.descend"));
            case NO_RUINS -> lead("next.no_ruins");
        }
        if (facts.next() != NextStep.FORGE && facts.next() != NextStep.NO_RUINS) {
            text("next.travel", new Word("screen.doomforge.tab.travel"));
        }
        if (facts.tree() && facts.embers() > 0) {
            text("next.unspent", Fact.EMBERS, new Word("screen.doomforge.tab.tree"));
        }
        if (facts.next() == NextStep.NO_RUINS) {
            return;
        }
        heading("next.ember");
        thing("guide_ember", "next.ember.use", List.of(), USE);
        text("next.ember.map", MAP);
        if (!facts.overworld()) {
            text("next.elsewhere");
        }
        text("next.ember.lost");
    }

    // ---- Keys

    private void controls() {
        heading("controls.body");
        control("controls.dash", "key.doomforge.dash");
        ability(Ability.AIR_DASH, "key.doomforge.dash");
        ability(Ability.DOUBLE_JUMP, "key.jump");
        ability(Ability.WALL_JUMP, "key.jump");
        ability(Ability.ASH_GLIDE, "key.jump");
        if (facts.newCore()) {
            control("new.roll", "key.sneak");
        }
        heading("controls.sword");
        if (facts.combat()) {
            control("controls.strike", "key.attack");
            if (facts.guard()) {
                control("controls.guard", "key.use");
            }
            control("controls.critical", "key.attack");
            ability(Ability.PLUNGE, "key.attack");
        }
        ability(Ability.ARCANE_EDGE, "key.doomforge.arcane_edge");
        if (facts.guard() && facts.known().stream().anyMatch(LIGHT::contains)) {
            heading("controls.light");
            for (Ability technique : List.of(Ability.WIND_BLADE, Ability.STEEL_CROSS, Ability.COUNTER_EDGE, Ability.EDGE_STORM)) {
                ability(technique, "key.use", "key.attack");
            }
        }
        heading("controls.magic");
        ability(Ability.BOLT, "key.doomforge.arcane_bolt");
        ability(Ability.REPULSION, "key.doomforge.repulsion");
        ability(Ability.AEGIS, "key.doomforge.aegis");
        ability(Ability.FARNESS, "key.doomforge.farness");
        ability(Ability.CONVERGENCE, "key.doomforge.convergence");
        if (facts.newCore()) {
            for (int key = 0; key < facts.quick().size(); key++) {
                Ability spell = facts.quick().get(key);
                pieces.add(new Control(name(spell), "book.doomforge.new.quick." + (facts.chooses() ? "chosen" : "about"),
                        List.of("key.doomforge.quick_" + (key + 1)), facts.known().contains(spell)));
            }
        }
        heading("controls.rest");
        control("controls.drink", "key.use");
        control("controls.map", "key.doomforge.map");
        control("controls.screen", "key.doomforge.tree");
    }

    private void control(String id, String... keys) {
        pieces.add(new Control("book.doomforge." + id, "book.doomforge." + id + ".about", List.of(keys), true));
    }

    /** With the same words as in the tree. */
    private void ability(Ability ability, String... keys) {
        String name = name(ability);
        pieces.add(new Control(name, name + ".about", List.of(keys), facts.known().contains(ability)));
    }

    private static String name(Ability ability) { return "ability.doomforge." + ability.name().toLowerCase(Locale.ROOT); }

    // ---- Fighting

    private void fight() {
        heading("fight.basics");
        if (facts.combat()) {
            text("fight.chain", STRIKE, Fact.CHAIN_HITS);
            if (facts.guard()) {
                text("fight.guard", USE);
                text("fight.parry");
            }
        }
        text("fight.dash", DASH);
        if (facts.combat()) {
            cue(Sign.STREAK, "fight.critical", Fact.STREAK_HITS, STRIKE, Fact.CRITICAL_TIMES);
        }
        text(guarding("fight.posture"));
        if (facts.newCore()) {
            heading("new.fight");
            text("new.fight.roll", new Key("key.sneak"));
            text("new.fight.signs");
            if (facts.combat()) {
                text("new.fight.beat", STRIKE);
                text(guarding("new.fight.open"), STRIKE);
            }
        }
        heading("fight.warnings");
        text(facts.warned() ? "fight.warned" : "fight.warned.few");
        cue(Sign.PLAIN, guarding("fight.plain"));
        cue(Sign.STRONG, guarding("fight.strong"));
        cue(Sign.UNSTOPPABLE, guarding("fight.unstoppable"));
        cue(Sign.MAGIC, guarding("fight.magic"));
        if (facts.warned()) {
            cue(Sign.BOW, "fight.bow");
        }
        cue(Sign.ARC, "fight.arc");
    }

    /** The same words without a guard or a parry in them, for a world where nothing guards. */
    private String guarding(String id) {
        return facts.guard() ? id : id + ".no_guard";
    }

    // ---- Abilities

    private void abilities() {
        if (facts.tree()) {
            heading("abilities.won");
            text("abilities.forge", Fact.FORGE_TIMES);
            if (facts.murk()) {
                text("abilities.heart", Fact.HEART_TIMES);
            }
            text("abilities.rival", Fact.RIVAL_TIMES);
            text("abilities.guardian", Fact.GUARDIAN_EMBERS);
            if (facts.finished()) {
                text("abilities.last", Fact.LAST_EMBERS);
            }
            heading("abilities.spent");
            text("abilities.spend", new Word("screen.doomforge.tab.tree"), Fact.EMBERS);
            text("abilities.melt", new Word("screen.doomforge.melt"));
        } else {
            text("abilities.tree_off");
        }
        heading("abilities.bars");
        cue(Sign.STAMINA, guarding("abilities.stamina"));
        cue(Sign.ESSENCE, "abilities.essence");
    }

    // ---- Materials

    private void materials() {
        heading("materials.vesperite");
        thing("vesperite_ore", "materials.ore", List.of(), Fact.ORE_TOP, Fact.ORE_BEST);
        thing("vesperite_ingot", "materials.ingot", List.of("vesperite_ingot_from_smelting_raw_vesperite"));
        heading("materials.made");
        thing("vesperite_sword", "materials.sword", List.of("vesperite_sword"));
        thing("vesperite_greatsword", "materials.greatsword", List.of("vesperite_greatsword"));
        thing("vesperite_daggers", "materials.daggers", List.of("vesperite_daggers"));
        thing("vesperite_chestplate", "materials.armor", List.of("vesperite_helmet", "vesperite_chestplate",
                "vesperite_leggings", "vesperite_boots"), Fact.SET_PERCENT);
        thing("vesperite_pickaxe", "materials.tools", List.of("vesperite_pickaxe", "vesperite_axe", "vesperite_shovel",
                "vesperite_hoe"));
        thing("vesperite_ingot", "materials.temper", List.of(), new Word("screen.doomforge.tab.temper"), Fact.TEMPER_PERCENT,
                Fact.TEMPER_LEVELS, Fact.TEMPER_INGOTS);
        heading("materials.found");
        thing("vesperite_shard", "materials.shard", List.of("raw_vesperite_from_shards"));
        thing("ash", "materials.ash", List.of("gunpowder_from_ash", "gray_dye_from_ash"));
        cue(Sign.EMBERS, "materials.trap");
        heading("materials.carry");
        thing("ember_flask", "materials.flask", List.of(), USE, Fact.FLASK_HEARTS, Fact.FLASK_DRINKS);
        if (facts.murk()) {
            thing("ward_lantern", "materials.lantern", List.of("ward_lantern"), Fact.LANTERN_BLOCKS);
        }
    }

    // ---- The fog and death

    private void murk() {
        heading("murk.title");
        if (!facts.murk()) {
            text("murk.none");
        } else if (facts.golden()) {
            text("murk.golden");
            text("murk.heart.golden"); // They still have to be beaten, and still give embers.
        } else {
            text("murk.what", Fact.MURK_SAFE);
            text("murk.breath", Fact.BREATH_MINUTES, Fact.MURK_HEARTS);
            text("murk.out", Fact.MURK_TOP, Fact.BREATH_REFILL);
            text("murk.safe", Fact.FORGE_BLOCKS, Fact.LANTERN_BLOCKS);
            text("murk.heart", Fact.HEART_BLOCKS);
        }
    }

    private void death() {
        heading("death.title");
        switch (facts.loss()) {
            case TOMBSTONE -> {
                cue(Sign.TOMBSTONE, "death.tombstone");
                text("death.guardian");
                text("death.map", MAP);
            }
            case DROPPED -> text("death.plain");
            case NOTHING -> text("death.nothing");
        }
        if (facts.loss() != Loss.NOTHING) {
            text("death.keep");
        }
        text("death.back");
        cue(Sign.RIVAL, "death.rival");
    }

    // ---- Pieces

    private void heading(String id) {
        pieces.add(new Heading(id));
    }

    private void lead(String id, Arg... args) {
        pieces.add(new Lead(id, List.of(args)));
    }

    private void text(String id, Arg... args) {
        pieces.add(new Text(id, List.of(args)));
    }

    private void cue(Sign sign, String id, Arg... args) {
        pieces.add(new Cue(sign, id, List.of(args)));
    }

    private void thing(String item, String id, List<String> recipes, Arg... args) {
        pieces.add(new Thing(item, id, List.of(args), recipes));
    }
}
