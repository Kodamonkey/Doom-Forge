package dev.doomforge.mobility.core;

import dev.doomforge.progress.core.Ability;
import dev.doomforge.stamina.core.StaminaState;

/** The ordered rules (design 7.2) that decide whether a move is allowed. */
public final class MobilityRules {
    /** Wings do not open for less than this: with nearly no stamina they would only flicker. */
    static final float GLIDE_START_STAMINA = 0.5f;

    private MobilityRules() {}

    public static Decision decide(MobilityMove move, MobilityState state, MobilityFacts facts,
                                  MobilityTuning tuning, Side side) {
        if (move.ofTheHands()) return LedgeRules.decide(move, state, facts, tuning, side);
        boolean dash = move == MobilityMove.DASH;
        boolean jump = move == MobilityMove.DOUBLE_JUMP || move == MobilityMove.WALL_JUMP;
        boolean roll = move.onlyOnGround();
        boolean grounded = facts.has(Flag.GROUNDED);
        // A dash started on the ground: no air charge, its own cooldown (D-033).
        boolean groundDash = dash && grounded;

        // 1
        if (facts.has(Flag.SPECTATOR) || facts.has(Flag.FLYING) || facts.has(Flag.GLIDING)
                || facts.has(Flag.RIDING) || facts.has(Flag.IN_FLUID) || facts.has(Flag.CLIMBING)) {
            return Decision.reject(RejectReason.BAD_STATE);
        }
        // 2 (the jump key already does something else in the air: elytra, creative flight)
        if (!dash && !roll && move != MobilityMove.PLUNGE && (facts.has(Flag.ELYTRA_EQUIPPED) || facts.has(Flag.MAY_FLY))) {
            return Decision.reject(RejectReason.BAD_STATE);
        }
        // 3 (only the dash, the roll and the slide work on the ground)
        if (!dash && !roll && (grounded
                || (jump && side == Side.CLIENT && state.airTicks() < tuning.minAirTicks()))) {
            return Decision.reject(RejectReason.ON_GROUND);
        }
        // 4
        if (facts.has(Flag.MOVEMENT_LOCKED) || state.plunging() && !dash) {
            return Decision.reject(RejectReason.LOCKED);
        }
        // The server's blow can end some ticks after the client's.
        if (move == MobilityMove.GLIDE && side == Side.CLIENT && facts.has(Flag.STRIKING)) {
            return Decision.reject(RejectReason.BAD_STATE);
        }
        if (move == MobilityMove.PLUNGE && state.grip().held() != null) {
            return Decision.reject(RejectReason.BAD_STATE); // From an edge the click is a strike, wherever they look.
        }
        // 5 (everybody dashes, rolls and slides on the ground, and nobody does the last two in the air)
        if (roll ? !grounded : !groundDash && !facts.known().contains(ability(move))) {
            return Decision.reject(RejectReason.NOT_LEARNED);
        }
        // 6
        int slack = side == Side.SERVER ? tuning.serverTimingSlack() : 0;
        if (state.tooSoon(move, facts.gameTime(), tuning, slack)
                || (groundDash && state.groundDashTooSoon(facts.gameTime(), tuning, slack))
                || (roll && state.stanceTooSoon(facts.gameTime(), slack))) {
            return Decision.reject(RejectReason.TOO_SOON);
        }
        // 7 (a ground dash uses no air charge)
        if (!groundDash && state.used(move) >= tuning.maxCharges(move)) {
            return Decision.reject(RejectReason.NO_CHARGES);
        }
        // 8
        if (move == MobilityMove.WALL_JUMP && facts.wall() == null) {
            return Decision.reject(RejectReason.NO_WALL);
        }
        if (move == MobilityMove.WALL_JUMP && facts.wall().equals(state.lastWall())) {
            return Decision.reject(RejectReason.SAME_WALL);
        }
        // 9
        float cost = tuning.cost(move);
        if (!StaminaState.covers(facts.stamina(), move == MobilityMove.GLIDE ? GLIDE_START_STAMINA : cost)) {
            return Decision.reject(RejectReason.NO_STAMINA);
        }
        return Decision.accept(cost);
    }

    /**
     * Whether open wings stay open. Letting go of the key is up to the client.
     *
     * @param struck a blow started with them open
     */
    public static boolean keepsGliding(MobilityFacts facts, boolean struck) {
        return !(facts.has(Flag.GROUNDED) || facts.has(Flag.SPECTATOR) || facts.has(Flag.FLYING)
                || facts.has(Flag.GLIDING) || facts.has(Flag.RIDING) || facts.has(Flag.IN_FLUID)
                || facts.has(Flag.CLIMBING) || facts.has(Flag.MOVEMENT_LOCKED) || struck
                || facts.has(Flag.ELYTRA_EQUIPPED) || facts.has(Flag.MAY_FLY))
                && facts.known().contains(Ability.ASH_GLIDE);
    }

    /**
     * Whether the key held in the air means the glide: only when a press would no longer give a double jump. One
     * that must wait a few ticks still counts as there.
     */
    public static boolean jumpSpent(MobilityState state, MobilityFacts facts, MobilityTuning tuning) {
        if (state.used(MobilityMove.DOUBLE_JUMP) >= tuning.maxCharges(MobilityMove.DOUBLE_JUMP)) {
            return true;
        }
        Decision jump = decide(MobilityMove.DOUBLE_JUMP, state, facts, tuning, Side.SERVER);
        return !jump.accepted() && jump.reason() != RejectReason.TOO_SOON && jump.reason() != RejectReason.ON_GROUND;
    }

    private static Ability ability(MobilityMove move) {
        return switch (move) {
            case DOUBLE_JUMP -> Ability.DOUBLE_JUMP;
            case DASH -> Ability.AIR_DASH;
            case WALL_JUMP -> Ability.WALL_JUMP;
            case GLIDE -> Ability.ASH_GLIDE;
            case PLUNGE -> Ability.PLUNGE;
            case ROLL, SLIDE, LEDGE, CLIMB_UP, LEDGE_JUMP, VAULT -> throw new IllegalArgumentException("not in the tree");
        };
    }
}
