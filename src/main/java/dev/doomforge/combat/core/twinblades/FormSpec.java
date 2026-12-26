package dev.doomforge.combat.core.twinblades;

import dev.doomforge.combat.core.HitSpec;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The numbers of one form. Times in ticks, distances in blocks. They already are those of a light weapon: its
 * profile does not touch them again.
 *
 * @param contacts     when it cuts and what each cut is worth, in order
 * @param duration     from its start until the next strike may come
 * @param reach        how far it gets, measured like that of any strike; for the cut of air, how far it flies
 * @param arc          full width of what it covers, in degrees
 * @param stamina      that it takes when it starts
 * @param crossing     ticks from its start in which the player goes through the enemy: nothing hurts them and nothing cuts it
 * @param spendsStreak it takes the whole streak when it starts
 * @param follow       the most that the player advances with the enemy on each tick
 */
public record FormSpec(List<Contact> contacts, int duration, double reach, double arc, float stamina, int crossing,
        boolean spendsStreak, double follow) {
    /** Whoever follows an enemy stops at this distance. */
    public static final double CLOSE = 1.5;

    private static final double ARC = 90;
    private static final Map<Form, FormSpec> ALL = new EnumMap<>(Map.of(
            Form.WIND_BLADE, new FormSpec(List.of(new Contact(5, 0.8f, 0.1f, 6)), 12, 10, ARC, 2, 0, false, 0),
            Form.STEEL_CROSS, new FormSpec(List.of(new Contact(5, 1.6f, 0.5f, 22)), 14, 3, ARC, 3.5f, 0, false, 0),
            Form.COUNTER_EDGE, new FormSpec(List.of(new Contact(4, 1.8f, 0.25f, 15)), 10, 3, ARC, 3, 4, false, 0),
            Form.EDGE_STORM, new FormSpec(storm(), 40, 3, ARC, 4, 0, true, 0.3)));

    /**
     * One cut.
     *
     * @param tick      after the start
     * @param damage    as a share of the weapon's
     * @param knockback before enchantments
     * @param posture   that it takes from a rival
     */
    public record Contact(int tick, float damage, float knockback, int posture) {}

    public FormSpec {
        contacts = List.copyOf(contacts);
    }

    public static FormSpec of(Form form) { return ALL.get(form); }

    /** The small ones do not push: the enemy would leave the reach of the next. */
    private static List<Contact> storm() {
        List<Contact> cuts = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            cuts.add(new Contact(4 + 3 * i, 0.35f, 0, 3));
        }
        cuts.add(new Contact(32, 1.8f, 0.5f, 15));
        return cuts;
    }

    /** If every cut lands, as a share of the weapon's damage. */
    public float damage() {
        float sum = 0;
        for (Contact contact : contacts) {
            sum += contact.damage;
        }
        return sum;
    }

    /** One of its cuts, from 0, as the rest of the combat understands a hit. */
    public HitSpec hit(int contact) {
        Contact c = contacts.get(contact);
        return new HitSpec(c.tick, duration, c.damage, c.knockback);
    }

    /** How far to go towards an enemy at this distance in one tick; nothing if there is none. */
    public double advance(double foeAt) {
        return Double.isFinite(foeAt) ? Math.clamp(foeAt - CLOSE, 0, follow) : 0;
    }
}
