package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StrikePostureTest {
    @ParameterizedTest
    @CsvSource({
            // move, place, covered, timed, repeated, after a parry, posture
            "CHAIN,0,true,false,false,false,8", "CHAIN,2,true,false,false,false,12",
            "CHAIN,0,true,true,false,false,12", "CHAIN,2,true,true,false,false,18",
            "CHAIN,0,false,false,false,false,0", "CHAIN,2,false,true,false,false,4",
            "DASH,0,true,false,false,false,12", "DASH,0,false,false,false,false,6",
            "DASH,0,true,false,true,false,6", "DASH,0,false,false,true,false,3",
            "ROLL,0,true,false,false,false,10", "ROLL,0,false,true,false,false,5",
            "CRITICAL,0,true,false,false,false,60", "CRITICAL,0,false,false,false,false,30",
            "CRITICAL,0,false,false,false,true,15"})
    void whatEachStrikeTakes(Move move, int place, boolean covered, boolean timed, boolean repeated, boolean afterParry,
            float posture) {
        assertEquals(posture, StrikePosture.of(move, MoveTable.SWORD.spec(move, place), covered, timed, repeated, afterParry));
    }
}
