package dev.doomforge.foe.core;

import java.util.List;

/** Everything one kind of enemy can do to hurt. A new enemy is a new one of these, and {@code FoeTableTest} reads it. */
public record FoeTable(String id, List<Row> rows) {
    /**
     * @param from     least distance to the target, from centre to centre
     * @param to       greatest distance
     * @param weight   how often it is chosen among those that are possible
     * @param cooldown ticks before it can be chosen again
     */
    public record Row(Attack attack, double from, double to, int weight, int cooldown, Against against) {
        public Row(Attack attack, double from, double to, int weight, int cooldown) {
            this(attack, from, to, weight, cooldown, Against.ANY);
        }

        /** One that is possible whenever its first blow would reach. */
        public static Row of(Attack attack, int weight, int cooldown) {
            Blow first = attack.opener();
            return new Row(attack, 0, first.shape().reach() + first.advance() - 0.1, weight, cooldown);
        }

        /** Whether any of its blows hits feet that are so far above its own. Leaps and shots go where they go. */
        public boolean getsTo(double up, double attackerHeight) {
            return attack.blows().stream().filter(blow -> !blow.isFeint()).map(Blow::shape).anyMatch(shape -> switch (shape.kind()) {
                case CONE, LINE -> up < shape.top(attackerHeight);
                case CONTACT, NONE -> true;
            });
        }

        public Row against(Against whom) { return new Row(attack, from, to, weight, cooldown, whom); }
    }

    public FoeTable {
        rows = List.copyOf(rows);
        if (rows.isEmpty()) throw new IllegalArgumentException(id);
    }

    public static FoeTable of(String id, Row... rows) { return new FoeTable(id, List.of(rows)); }

    /** Something in it is meant for whoever stands high. */
    public boolean answersUp() { return rows.stream().anyMatch(row -> row.against() == Against.HIGH); }
}
