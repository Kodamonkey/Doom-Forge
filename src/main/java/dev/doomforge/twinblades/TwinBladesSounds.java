package dev.doomforge.twinblades;

import dev.doomforge.combat.CombatSounds.Cue;
import dev.doomforge.combat.core.twinblades.Form;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

/** What two quick blades are heard doing. The steel is Minecraft's own sweep, higher the lighter the cut. */
public final class TwinBladesSounds {
    /** The other blade, after a hit of the chain: the same swing, thinner. */
    public static final Cue ECHO = new Cue(SoundEvents.PLAYER_ATTACK_SWEEP, 0.35F, 1.8F);
    /** One of the small cuts of the storm finds somebody. */
    public static final Cue NICK = new Cue(SoundEvents.PLAYER_ATTACK_STRONG, 0.6F, 1.35F);
    /** The cut of air goes through somebody. */
    public static final Cue WIND_HIT = new Cue(SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 1.2F);

    private record At(int tick, Cue cue) {}

    private static final List<At> WIND = List.of(
            new At(1, new Cue(SoundEvents.PHANTOM_FLAP, 0.3F, 1.7F)),
            new At(4, new Cue(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.45F)),
            new At(5, new Cue(SoundEvents.BREEZE_SHOOT, 0.35F, 1.5F)));
    /** The two blades come down, and scrape each other as they cross. */
    private static final List<At> CROSS = List.of(
            new At(3, new Cue(SoundEvents.PLAYER_ATTACK_SWEEP, 0.55F, 1.2F)),
            new At(4, new Cue(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.5F)),
            new At(5, new Cue(SoundEvents.AXE_SCRAPE, 0.35F, 1.9F)));
    private static final List<At> COUNTER = List.of(
            new At(0, new Cue(SoundEvents.PHANTOM_FLAP, 0.45F, 1.4F)),
            new At(3, new Cue(SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.15F)));
    private static final List<At> STORM = storm();

    private TwinBladesSounds() {
    }

    /** Each cut a little higher than the one before, one hand and the other; the last one, deep and with both. */
    private static List<At> storm() {
        List<At> cues = new ArrayList<>();
        cues.add(new At(0, new Cue(SoundEvents.PHANTOM_FLAP, 0.4F, 1.2F)));
        for (int i = 0; i < 9; i++) {
            cues.add(new At(3 + 3 * i, new Cue(SoundEvents.PLAYER_ATTACK_SWEEP, 0.45F, 1.3F + 0.04F * i + (i % 2) * 0.12F)));
        }
        cues.add(new At(31, new Cue(SoundEvents.PLAYER_ATTACK_SWEEP, 0.75F, 0.95F)));
        cues.add(new At(32, new Cue(SoundEvents.AXE_SCRAPE, 0.35F, 1.6F)));
        return cues;
    }

    /**
     * What is heard on this tick of a form. On the player's own client, they hear it; on the server, everybody else.
     *
     * @param tick from its start
     */
    public static void tick(Player player, Form form, long tick) {
        List<At> cues = switch (form) {
            case WIND_BLADE -> WIND;
            case STEEL_CROSS -> CROSS;
            case COUNTER_EDGE -> COUNTER;
            case EDGE_STORM -> STORM;
        };
        for (At at : cues) {
            if (at.tick == tick) {
                play(player, at.cue);
            }
        }
    }

    public static void play(Player player, Cue cue) {
        player.playSound(cue.sound(), cue.volume(), cue.pitch());
    }
}
