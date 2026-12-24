package dev.doomforge.combat.core;

import dev.doomforge.sorcery.core.Vec;

/**
 * What the arc rule needs to know about a possible target.
 *
 * @param toAim             from the attacker's eyes to the target's aim point
 * @param boxDistance       from the attacker's eyes to the target's hitbox
 * @param secondaryEligible whether it may be hit without being the one aimed at
 */
public record TargetFacts(int id, Vec toAim, double boxDistance, boolean visible, boolean secondaryEligible) {}
