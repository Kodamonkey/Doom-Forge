package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class QuickSpellsTest {
    @Test void whoeverHasChosenNothingHasTheUsualOnes() {
        assertEquals(new QuickSpells(Spell.BOLT, Spell.REPULSION), QuickSpells.of("", ""));
        assertEquals(QuickSpells.USUAL, QuickSpells.of("fireball", ""));
    }
    @Test void theyAreKeptByName() {
        QuickSpells q = new QuickSpells(Spell.CONVERGENCE, Spell.ARCANE_EDGE);
        assertEquals("convergence", q.name(0));
        assertEquals("arcane_edge", q.name(1));
        assertEquals(q, QuickSpells.of(q.name(0), q.name(1)));
    }
    @Test void eachKeyCastsItsOwn() {
        QuickSpells q = QuickSpells.USUAL.with(1, Spell.CONVERGENCE);
        assertEquals(Spell.BOLT, q.at(0));
        assertEquals(Spell.CONVERGENCE, q.at(1));
        assertEquals(1, q.keyOf(Spell.CONVERGENCE));
        assertEquals(QuickSpells.NONE, q.keyOf(Spell.REPULSION));
    }
    @Test void theOneOfTheOtherKeyChangesPlaces() {
        assertEquals(new QuickSpells(Spell.REPULSION, Spell.BOLT), QuickSpells.USUAL.with(0, Spell.REPULSION));
        assertEquals(QuickSpells.USUAL, QuickSpells.USUAL.with(0, Spell.BOLT));
    }
    @Test void neverTheSameOnBoth() {
        assertEquals(QuickSpells.USUAL, QuickSpells.of("aegis", "aegis"));
        assertEquals(QuickSpells.USUAL, QuickSpells.of("repulsion", "nonsense"));
    }
}
