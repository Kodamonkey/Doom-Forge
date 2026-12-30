package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.mobility.MobilityAttachments;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.entity.player.Player;

/** The strikes of one side: "DASH 7" is one that makes contact in tick 7 since its first movement or strike. */
final class Diary {
    final List<String> contacts = Collections.synchronizedList(new ArrayList<>());
    final List<Long> landings = Collections.synchronizedList(new ArrayList<>());
    final List<Long> starts = Collections.synchronizedList(new ArrayList<>());
    volatile long first;
    private long lastStart;
    private long lastLanding;
    private long lastDash;

    void clear() {
        contacts.clear();
        landings.clear();
        starts.clear();
        first = -1;
        lastStart = lastLanding = Long.MIN_VALUE;
    }

    void write(long now, Player player, long zero, boolean counts) {
        CombatData data = CombatAttachments.data(player);
        ComboState combo = data.combo;
        long dash = MobilityAttachments.state(player).lastDashStart();
        boolean dashed = counts && dash != lastDash;
        lastDash = dash;
        if (!counts) {
            return;
        }
        if (first < 0 && (combo.active() || dashed || data.feet.low(now))) {
            first = now;
        }
        if (combo.active() && combo.hitStart() != lastStart) {
            lastStart = combo.hitStart();
            starts.add(combo.hitStart() - zero);
        }
        if (combo.landed() && combo.hitStart() != lastLanding) {
            lastLanding = combo.hitStart();
            long at = combo.hitStart() + combo.hit().impactTick();
            landings.add(at - first);
            contacts.add(combo.move() + " " + (at - zero));
        }
    }
}
