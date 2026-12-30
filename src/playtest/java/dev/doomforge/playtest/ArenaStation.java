package dev.doomforge.playtest;

import dev.doomforge.rival.RivalEntities;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

/** What each button of the arena brings. */
enum ArenaStation {
    EMPTY(-8, "Vacía", "calentar"),
    POST(-6, "Poste", "medir golpes"),
    MASTER(-4, "Maestro", "parar y rodar"),
    ZOMBIES(-2, "Zombis", "tres a la vez"),
    KNIGHT(0, "Caballero", "pelea real"),
    AIR(2, "Aire", "subir y caer");

    /** Where its button is on the panel, in blocks from the middle of the room. */
    final int button;
    final String title;
    final String what;

    ArenaStation(int button, String title, String what) {
        this.button = button;
        this.title = title;
        this.what = what;
    }

    /** New ones, not in the world yet, from right to left as the player sees them. */
    List<Mob> foes(ServerLevel level) {
        return switch (this) {
            case EMPTY -> List.of();
            case POST -> List.of(new ArenaPost(level));
            case MASTER -> List.of(new MasterKnight(level));
            case ZOMBIES, AIR -> List.of(new NoonZombie(level), new NoonZombie(level), new NoonZombie(level));
            case KNIGHT -> List.of(RivalEntities.RUNE_KNIGHT.get().create(level));
        };
    }

    /** A zombie that does not burn: in the arena it is always noon. The client only sees a zombie. */
    private static final class NoonZombie extends Zombie {
        private NoonZombie(Level level) {
            super(EntityType.ZOMBIE, level);
        }

        @Override
        protected boolean isSunSensitive() {
            return false;
        }
    }
}
