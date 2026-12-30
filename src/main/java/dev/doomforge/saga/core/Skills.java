package dev.doomforge.saga.core;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

/**
 * The section {@code gifts}: what the saga has taught a player and what they chose at their last rest.
 *
 * @param grade  how far their weapon has awakened, from 0 to 3
 * @param chosen the last choices at a forge
 */
public record Skills(Set<Gift> gifts, Set<Node> nodes, int grade, Chosen chosen) {
    public static final int MOST_GRADE = 3;
    public static final Skills NONE = new Skills(Set.of(), Set.of(), 0, Chosen.NONE);

    /**
     * What a player prepares at a forge. Each is empty while they have chosen nothing: whoever reads it knows what is
     * usual then.
     *
     * @param first    name of the spell of the first quick key
     * @param second   name of the spell of the second
     * @param call     whom they call
     * @param critical whose blow their critical is
     */
    public record Chosen(String first, String second, String call, String critical) {
        public static final Chosen NONE = new Chosen("", "", "", "");

        public Chosen spells(String first, String second) {
            return new Chosen(first, second, call, critical);
        }

        public Chosen calling(String whom) {
            return new Chosen(first, second, whom, critical);
        }

        public Chosen strikingAs(String whom) {
            return new Chosen(first, second, call, whom);
        }
    }

    public Skills {
        gifts = Names.copy(gifts, Gift.class);
        nodes = Names.copy(nodes, Node.class);
        grade = Math.clamp(grade, 0, MOST_GRADE);
    }

    public boolean has(Gift gift) {
        return gifts.contains(gift);
    }

    /** Learnt, awake or not. */
    public boolean has(Node node) {
        return nodes.contains(node);
    }

    public Skills with(Collection<Gift> more) {
        Set<Gift> all = EnumSet.noneOf(Gift.class);
        all.addAll(gifts);
        all.addAll(more);
        return new Skills(all, nodes, grade, chosen);
    }

    public Skills with(Node node) {
        Set<Node> all = EnumSet.of(node);
        all.addAll(nodes);
        return new Skills(gifts, all, grade, chosen);
    }

    /** The highest that a weapon can awaken to in this delivery: one more with each of the third, the fourth and the sixth. */
    public static int gradeBuilt() {
        return Delivery.NOW >= 6 ? 3 : Delivery.NOW >= 4 ? 2 : Delivery.NOW >= 3 ? 1 : 0;
    }

    /** A weapon never falls asleep again. */
    public Skills awakened(int to) {
        return new Skills(gifts, nodes, Math.max(grade, to), chosen);
    }

    public Skills choosing(Chosen now) {
        return new Skills(gifts, nodes, grade, now);
    }

    /** Whether the page still says what was taught, be it nothing. */
    static boolean readable(Page page) {
        return page.hasList("gifts");
    }

    static Skills read(Page page) {
        return new Skills(Names.read(page, "gifts", Gift.class), Names.read(page, "nodes", Node.class),
                page.number("grade", 0),
                new Chosen(page.text("spell_1"), page.text("spell_2"), page.text("call"), page.text("critical")));
    }

    Page write(Page before) {
        Page page = Names.write(before, "gifts", Gift.class, gifts);
        page = Names.write(page, "nodes", Node.class, nodes);
        return page.with("grade", grade).with("spell_1", chosen.first).with("spell_2", chosen.second)
                .with("call", chosen.call).with("critical", chosen.critical);
    }
}
