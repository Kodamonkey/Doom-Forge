package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Foe;

/**
 * What a rival knows of its opponent on one tick. Nothing here is hidden from whoever watches the opponent.
 *
 * @param distance  between both centres, along the ground
 * @param sees      nothing in between
 * @param front     the opponent is where its guard would cover
 * @param swing     a number that changes with each blow by hand that the opponent starts; 0 while there is none
 * @param lands     ticks from the start of that blow until it arrives: a slow one is easier to see coming
 * @param reach     from this far, between centres, its blows by hand arrive
 * @param careless  eating, drinking, drawing a bow or having just missed a critical
 * @param incoming  something thrown is about to reach it from the front
 * @param shielded  the opponent holds Farness: nobody gets closer
 * @param cornered  there is no way back
 * @param clear     a blow now would not land on top of somebody else's
 * @param foe       the rest of what there is to see of it
 */
public record Senses(double distance, boolean sees, boolean front, int swing, int lands, double reach,
        boolean careless, boolean incoming, boolean shielded, boolean cornered, boolean clear, Foe foe) {
    public Senses(double distance, boolean sees, boolean front, int swing, int lands, double reach, boolean careless,
            boolean incoming, boolean shielded, boolean cornered, boolean clear) {
        this(distance, sees, front, swing, lands, reach, careless, incoming, shielded, cornered, clear, Foe.PLAIN);
    }

    /** A blow that begins now is worth answering: it would arrive, or it is this close. */
    public boolean within(double blocks) { return distance < Math.max(blocks, reach); }

    /** The same, for whoever has another way out. */
    Senses uncornered() {
        return new Senses(distance, sees, front, swing, lands, reach, careless, incoming, shielded, false, clear, foe);
    }
}
