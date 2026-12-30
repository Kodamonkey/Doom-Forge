package dev.doomforge.mobility.client;

import com.google.common.collect.MapMaker;
import dev.doomforge.mobility.LooseBody;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Ledge;
import dev.doomforge.mobility.core.LedgeSearch;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.mobility.core.Wall;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** The body of whoever is on an edge faces the wall, and the chest gives some of the way to where they look. */
public final class LedgeLook {
    private static final float CHEST = 40;
    /** Farther than this from the body the head would not turn. */
    private static final float NECK = 80;
    /** The walls of the others: nobody sends them, they are looked for where they hang. */
    private static final Map<Player, Wall> WALLS = new MapMaker().weakKeys().makeMap();

    private LedgeLook() {
    }

    /** Once per tick, after Minecraft has turned the body. */
    public static void turn(Player player) {
        Stance stance = MobilityAttachments.stance(player);
        if (stance != Stance.LEDGE && stance != Stance.CLIMB_UP) {
            WALLS.remove(player);
            return;
        }
        Wall wall = wall(player);
        if (wall == null) {
            return;
        }
        float ahead = (float) Math.toDegrees(Math.atan2(wall.nx(), -wall.nz()));
        float aim = Mth.wrapDegrees(player.getYHeadRot() - ahead);
        float chest = Mth.clamp(aim, -CHEST, CHEST);
        player.yBodyRot = ahead + Mth.clamp(chest, aim - NECK, aim + NECK);
    }

    private static Wall wall(Player player) {
        if (player.isLocalPlayer()) {
            Ledge ledge = MobilityAttachments.state(player).grip().last();
            return ledge == null ? null : ledge.wall();
        }
        Wall known = WALLS.get(player);
        if (known != null) {
            return known;
        }
        for (int quarter = 0; quarter < 4; quarter++) {
            Dir way = DashMath.direction(player.getYRot() + 90 * (quarter == 3 ? -1 : quarter), 1, 0);
            Ledge ledge = LedgeSearch.find(LooseBody.blocks(player), player.getX(), player.getY(), player.getZ(), 0, way,
                    LedgeSearch.SLACK, null);
            if (ledge != null) {
                WALLS.put(player, ledge.wall());
                return ledge.wall();
            }
        }
        return null;
    }
}
