package dev.doomforge.camp.core;

import dev.doomforge.candle.core.Soldier;

/** One of those who hold a place, and what it guards. They are saved by their names. */
public record Post(Duty duty, Round round) {
    public enum Duty {
        GATE(Soldier.CANDLE),
        WALL(Soldier.CANDLE),
        YARD(Soldier.CANDLE),
        TOWER(Soldier.ARCHER),
        COMMAND(Soldier.SERGEANT),
        /** Whoever comes to the bell. */
        RESERVE(Soldier.CANDLE);

        private final Soldier soldier;

        Duty(Soldier soldier) { this.soldier = soldier; }

        public Soldier soldier() { return soldier; }
    }

    Post turned(int quarters) { return new Post(duty, round.turned(quarters)); }
}
