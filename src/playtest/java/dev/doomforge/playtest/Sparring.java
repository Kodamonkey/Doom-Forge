package dev.doomforge.playtest;

import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.Level;

/** A husk that answers blows as it is told and remembers them. The client only sees a husk. */
class Sparring extends Husk implements ReactsToBlows {
    volatile BlowResult answer = BlowResult.LANDS;
    final List<String> asked = new ArrayList<>();
    /** When each of them came. */
    final List<Long> when = new ArrayList<>();
    int parried;

    Sparring(Level level) {
        super(EntityType.HUSK, level);
    }

    @Override
    public BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit) {
        asked.add(kind + " " + weapon + " " + hit);
        when.add(level().getGameTime());
        return answer;
    }

    @Override
    public void onParried(ServerPlayer by) {
        parried++;
    }
}
