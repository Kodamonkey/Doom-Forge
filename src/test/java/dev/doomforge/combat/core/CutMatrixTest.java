package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.CutMatrix.Doing;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CutMatrixTest {
    /** Section 6 of the design. A number is a tick since it began; "next", when the next strike of the combo would come. */
    private static final String CELLS = """
            doing            STRIKE GUARD DASH ROLL    JUMP SPELL
            FREE             0      0     0    0       0    0
            HIT_WINDUP       next   0     0    contact 0    0
            HIT_LANDED       next   0     0    0       0    0
            CRITICAL_WINDUP  next   0     0    contact 0    0
            CRITICAL_LANDED  next   0     0    0       0    0
            GROUND_DASH      4      0     end  end     0    0
            AIR_DASH         4      0     end  end     end  0
            PERFECT_DASH     2      0     0    end     0    0
            ROLL             3      2     0    10      2    3
            SLIDE            3      2     0    lost    3    3
            HANGING          0      0     0    lost    0    0
            CLIMBING         end    end   end  lost    end  end
            VAULTING         0      0     end  lost    end  0
            PLUNGE_FALL      end    end   0    lost    end  0
            PLUNGE_LANDING   5      3     3    3       5    0
            GUARD            0      0     0    0       0    0
            PARRIED          0      0     0    0       0    0
            CHARGING_BOLT    0      0     0    0       0    0
            HOLDING_SPELL    end    0     0    0       0    lost
            BOUNCED          end+6  0     0    0       0    0
            DEFLECTED        end+8  end+8 0    end+8   0    0
            GUARD_BROKEN     0      end   0    lost    0    0
            DRINKING         end    0     0    0       0    end
            """;
    /** Something that lands on tick 3, whose next strike comes on 7 and that is over on 20. */
    private static final int CONTACT = 3, NEXT = 7, END = 20;

    static Stream<Arguments> cells() {
        List<Arguments> out = new ArrayList<>();
        List<String[]> rows = CELLS.lines().map(l -> l.trim().split("\\s+")).toList();
        for (String[] row : rows.subList(1, rows.size()))
            for (int i = 1; i < row.length; i++)
                out.add(Arguments.of(Doing.valueOf(row[0]), Action.valueOf(rows.getFirst()[i]), row[i]));
        return out.stream();
    }

    @ParameterizedTest(name = "{0} {1}: {2}")
    @MethodSource("cells")
    void cell(Doing doing, Action action, String expected) {
        Cut cut = CutMatrix.of(doing, action);
        assertEquals(expected.equals("lost"), cut.lost());
        if (cut.lost()) return;
        int from = switch (expected) {
            case "contact" -> CONTACT;
            case "next" -> NEXT;
            case "end" -> END;
            case "end+6" -> END + 6;
            case "end+8" -> END + 8;
            default -> Integer.parseInt(expected);
        };
        assertEquals(from, cut.from(CONTACT, NEXT, END));
        assertEquals(from == 0, cut.atOnce());
    }
    @Test void everyCellIsTested() {
        assertEquals(Doing.values().length * Action.values().length, cells().count());
    }
    @Test void theNumbersOfTheSword() {
        MoveSpec first = MoveTable.SWORD.spec(Move.CHAIN, 0), critical = MoveTable.SWORD.spec(Move.CRITICAL, 0);
        assertEquals(7, CutMatrix.of(Doing.HIT_LANDED, Action.STRIKE).from(first, true));
        assertEquals(8, CutMatrix.of(Doing.HIT_LANDED, Action.STRIKE).from(first, false));
        assertEquals(14, CutMatrix.of(Doing.CRITICAL_WINDUP, Action.STRIKE).from(critical, true));
        assertEquals(3, CutMatrix.of(Doing.HIT_WINDUP, Action.ROLL).from(first, false));
        assertEquals(6, CutMatrix.of(Doing.CRITICAL_WINDUP, Action.ROLL).from(critical, false));
    }
    @Test void theExtrasAreTheOnesOfTheGuard() {
        GuardTuning g = GuardTuning.defaults();
        assertEquals(END + g.bounceTicks(), CutMatrix.of(Doing.BOUNCED, Action.STRIKE).from(CONTACT, NEXT, END));
        assertEquals(END + g.cutTicks(), CutMatrix.of(Doing.DEFLECTED, Action.STRIKE).from(CONTACT, NEXT, END));
    }
}
