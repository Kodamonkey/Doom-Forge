package dev.doomforge.progress.core;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The tree of first version design 7.2, with the twin blades branch of its own design: what each ability costs and what it grows from. */
public final class AbilityTree {
    public enum Branch { MOVEMENT, SWORD, MAGIC, FIRE, TWIN_BLADES }

    /** {@code needs} is null for those that grow from the centre, which everyone has. */
    public record Node(Ability ability, Branch branch, int cost, Ability needs) {}

    private static final Map<Ability, Node> NODES = new EnumMap<>(Ability.class);

    static {
        add(Ability.DOUBLE_JUMP, Branch.MOVEMENT, 1, null);
        add(Ability.AIR_DASH, Branch.MOVEMENT, 1, Ability.DOUBLE_JUMP);
        add(Ability.WALL_JUMP, Branch.MOVEMENT, 2, Ability.AIR_DASH);
        add(Ability.ASH_GLIDE, Branch.MOVEMENT, 2, Ability.WALL_JUMP);
        add(Ability.LONG_BREATH, Branch.MOVEMENT, 1, Ability.DOUBLE_JUMP);
        add(Ability.FIRM_GUARD, Branch.SWORD, 1, null);
        add(Ability.STEADY_PULSE, Branch.SWORD, 1, Ability.FIRM_GUARD);
        add(Ability.PLUNGE, Branch.SWORD, 2, Ability.STEADY_PULSE);
        add(Ability.DEEP_FINISH, Branch.SWORD, 2, Ability.PLUNGE);
        add(Ability.ARCANE_EDGE, Branch.SWORD, 3, Ability.DEEP_FINISH);
        add(Ability.BOLT, Branch.MAGIC, 1, null);
        add(Ability.REPULSION, Branch.MAGIC, 1, Ability.BOLT);
        add(Ability.AEGIS, Branch.MAGIC, 2, Ability.REPULSION);
        add(Ability.FARNESS, Branch.MAGIC, 2, Ability.AEGIS);
        add(Ability.CONVERGENCE, Branch.MAGIC, 3, Ability.FARNESS);
        add(Ability.ESSENCE_WELL, Branch.MAGIC, 1, Ability.BOLT);
        add(Ability.DEEP_FLASK, Branch.FIRE, 1, null);
        add(Ability.DOUBLE_EDGE, Branch.TWIN_BLADES, 1, null);
        add(Ability.WIND_BLADE, Branch.TWIN_BLADES, 1, Ability.DOUBLE_EDGE);
        add(Ability.STEEL_CROSS, Branch.TWIN_BLADES, 2, Ability.WIND_BLADE);
        add(Ability.COUNTER_EDGE, Branch.TWIN_BLADES, 2, Ability.STEEL_CROSS);
        add(Ability.EDGE_STORM, Branch.TWIN_BLADES, 3, Ability.COUNTER_EDGE);
    }

    private static final List<Node> ALL = List.copyOf(NODES.values());

    private AbilityTree() {}

    private static void add(Ability ability, Branch branch, int cost, Ability needs) {
        NODES.put(ability, new Node(ability, branch, cost, needs));
    }

    public static Node node(Ability ability) {
        return NODES.get(ability);
    }

    public static List<Node> nodes() {
        return ALL;
    }

    public static int cost(Collection<Ability> abilities) {
        int sum = 0;
        for (Ability a : abilities) {
            sum += node(a).cost();
        }
        return sum;
    }

    /** Whether someone who knows {@code known} and has {@code embers} left may learn it. */
    public static Purchase check(Set<Ability> known, int embers, Ability wanted) {
        Node node = node(wanted);
        if (known.contains(wanted)) return Purchase.OWNED;
        if (node.needs() != null && !known.contains(node.needs())) return Purchase.LOCKED;
        return embers < node.cost() ? Purchase.POOR : Purchase.OK;
    }

    /** This one and all those that have to be learnt before it. */
    public static Set<Ability> withWhatItNeeds(Ability ability) {
        Set<Ability> all = EnumSet.of(ability);
        for (Ability next = node(ability).needs(); next != null; next = node(next).needs()) all.add(next);
        return all;
    }
}
