package dev.doomforge.combat.core.twinblades;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.HitSpec;
import java.util.List;
import org.junit.jupiter.api.Test;

class FormSpecTest {
    private static List<Integer> ticks(Form form) {
        return FormSpec.of(form).contacts().stream().map(FormSpec.Contact::tick).toList();
    }

    private static void numbers(Form form, int tick, float damage, int posture, float stamina) {
        FormSpec spec = FormSpec.of(form);
        assertEquals(1, spec.contacts().size());
        FormSpec.Contact contact = spec.contacts().getFirst();
        assertEquals(tick, contact.tick());
        assertEquals(damage, contact.damage());
        assertEquals(posture, contact.posture());
        assertEquals(stamina, spec.stamina());
    }

    @Test
    void theNumbersOfTheDesign() {
        numbers(Form.WIND_BLADE, 5, 0.8f, 6, 2);
        assertEquals(12, FormSpec.of(Form.WIND_BLADE).duration());
        assertEquals(10, FormSpec.of(Form.WIND_BLADE).reach());
        numbers(Form.STEEL_CROSS, 5, 1.6f, 22, 3.5f);
        assertEquals(14, FormSpec.of(Form.STEEL_CROSS).duration());
        assertEquals(3, FormSpec.of(Form.STEEL_CROSS).reach());
        assertEquals(90, FormSpec.of(Form.STEEL_CROSS).arc());
        numbers(Form.COUNTER_EDGE, 4, 1.8f, 15, 3);
        assertEquals(4, FormSpec.of(Form.COUNTER_EDGE).crossing());
        assertEquals(4, FormSpec.of(Form.EDGE_STORM).stamina());
    }

    @Test
    void theStormIsNineCutsAndALastOne() {
        assertEquals(List.of(4, 7, 10, 13, 16, 19, 22, 25, 28, 32), ticks(Form.EDGE_STORM));
        List<FormSpec.Contact> all = FormSpec.of(Form.EDGE_STORM).contacts();
        for (FormSpec.Contact cut : all.subList(0, 9)) {
            assertEquals(0.35f, cut.damage());
            assertEquals(3, cut.posture());
            assertEquals(0, cut.knockback(), "it would push the enemy out of the next one");
        }
        assertEquals(1.8f, all.getLast().damage());
        assertEquals(15, all.getLast().posture());
        assertEquals(4.95f, FormSpec.of(Form.EDGE_STORM).damage(), 1e-4);
    }

    @Test
    void onlyTheStormSpendsTheStreakAndFollows() {
        for (Form form : Form.values()) {
            FormSpec spec = FormSpec.of(form);
            assertEquals(form == Form.EDGE_STORM, spec.spendsStreak(), form.name());
            assertEquals(form == Form.EDGE_STORM, spec.advance(4) > 0, form.name());
            assertTrue(spec.contacts().getLast().tick() < spec.duration(), form.name());
        }
    }

    @Test
    void theStormKeepsUpWithoutRunningTheEnemyOver() {
        FormSpec storm = FormSpec.of(Form.EDGE_STORM);
        assertEquals(0.3, storm.advance(4), 1e-9);
        assertEquals(0.1, storm.advance(FormSpec.CLOSE + 0.1), 1e-9);
        assertEquals(0, storm.advance(FormSpec.CLOSE));
        assertEquals(0, storm.advance(0));
        assertEquals(0, storm.advance(Double.POSITIVE_INFINITY), "there is nobody to follow");
    }

    @Test
    void aContactIsAHitForTheRestOfTheCombat() {
        assertEquals(new HitSpec(5, 14, 1.6f, 0.5f), FormSpec.of(Form.STEEL_CROSS).hit(0));
        assertEquals(new HitSpec(32, 40, 1.8f, 0.5f), FormSpec.of(Form.EDGE_STORM).hit(9));
    }
}
