package dev.doomforge.grave.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.doomforge.grave.core.PackPlan.Kept;
import dev.doomforge.grave.core.PackPlan.Pile;
import dev.doomforge.grave.core.PackPlan.Result;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PackPlanTest {
    private static final Pile SWORD = new Pile(1, 1, 1);
    private static final Pile HELMET = new Pile(2, 1, 1);
    private static final Pile OTHER_HELMET = new Pile(3, 1, 1);
    private static final Pile DIRT = new Pile(4, 64, 64);
    private static final boolean[] FREE = new boolean[PackPlan.SLOTS];

    private static Pile bread(int count) {
        return new Pile(5, count, 64);
    }

    private static Pile[] empty() {
        return new Pile[PackPlan.SLOTS];
    }

    private static Pile[] fullOfDirt() {
        Pile[] pack = empty();
        for (int i = 0; i < PackPlan.MAIN; i++) {
            pack[i] = DIRT;
        }
        return pack;
    }

    @Test
    void everythingGoesBackToItsSlot() {
        Result r = PackPlan.restore(empty(), FREE,
                List.of(new Kept(3, SWORD), new Kept(39, HELMET), new Kept(40, bread(7)), new Kept(20, DIRT)));
        assertEquals(SWORD, r.pack()[3]);
        assertEquals(HELMET, r.pack()[39]);
        assertEquals(bread(7), r.pack()[40]);
        assertEquals(DIRT, r.pack()[20]);
        assertArrayEquals(new int[4], r.left());
    }

    @Test
    void whatIsWornNowMovesToTheBackpack() {
        Pile[] pack = empty();
        pack[39] = OTHER_HELMET;
        Result r = PackPlan.restore(pack, FREE, List.of(new Kept(39, HELMET)));
        assertEquals(HELMET, r.pack()[39]);
        assertEquals(OTHER_HELMET, r.pack()[9]);
    }

    @Test
    void whatMovesDoesNotTakeASlotSomethingComesBackTo() {
        Pile[] pack = empty();
        pack[0] = bread(3);
        Result r = PackPlan.restore(pack, FREE, List.of(new Kept(0, SWORD), new Kept(9, DIRT)));
        assertEquals(SWORD, r.pack()[0]);
        assertEquals(DIRT, r.pack()[9]);
        assertEquals(bread(3), r.pack()[10]);
    }

    @Test
    void aFullPackKeepsWhatItHasAndTheRestStays() {
        Result r = PackPlan.restore(fullOfDirt(), FREE, List.of(new Kept(0, SWORD), new Kept(39, HELMET)));
        assertEquals(DIRT, r.pack()[0]);
        assertEquals(HELMET, r.pack()[39]);
        assertArrayEquals(new int[] {1, 0}, r.left());
        assertEquals(1, PackPlan.entriesLeft(r.left()));
    }

    @Test
    void theOnlyRoomIsForTheWeaponAndNotForDirt() {
        Pile[] pack = fullOfDirt();
        pack[30] = null;
        Result r = PackPlan.restore(pack, FREE, List.of(new Kept(25, bread(9)), new Kept(0, SWORD)));
        assertEquals(SWORD, r.pack()[0]);
        assertEquals(DIRT, r.pack()[30]);
        assertArrayEquals(new int[] {9, 0}, r.left());
    }

    @Test
    void equalThingsJoinAndWhatIsOverFindsAnotherSlot() {
        Pile[] pack = empty();
        pack[4] = bread(60);
        Result r = PackPlan.restore(pack, FREE, List.of(new Kept(4, bread(10))));
        assertEquals(bread(64), r.pack()[4]);
        assertEquals(bread(6), r.pack()[9]);
    }

    @Test
    void whatCannotBeTakenOffStays() {
        Pile[] pack = empty();
        pack[39] = OTHER_HELMET;
        boolean[] stuck = new boolean[PackPlan.SLOTS];
        stuck[39] = true;
        Result r = PackPlan.restore(pack, stuck, List.of(new Kept(39, HELMET)));
        assertEquals(OTHER_HELMET, r.pack()[39]);
        assertEquals(HELMET, r.pack()[9]);
    }

    @Test
    void thingsWithoutASlotNeverLandInTheArmor() {
        Pile[] pack = fullOfDirt();
        Result r = PackPlan.restore(pack, FREE, List.of(new Kept(PackPlan.NO_SLOT, HELMET), new Kept(77, SWORD)));
        assertNull(r.pack()[39]);
        assertNull(r.pack()[40]);
        assertArrayEquals(new int[] {1, 1}, r.left());
    }

    @Test
    void twoTombstonesWithTheSameSlot() {
        Result r = PackPlan.restore(empty(), FREE, List.of(new Kept(0, SWORD), new Kept(0, HELMET)));
        assertEquals(SWORD, r.pack()[0]);
        assertEquals(HELMET, r.pack()[9]);
    }

    @Test
    void nothingIsEverMadeOrLost() {
        Random random = new Random(7);
        for (int round = 0; round < 20_000; round++) {
            int[] before = new int[8];
            Pile[] pack = empty();
            boolean[] stuck = new boolean[PackPlan.SLOTS];
            int share = random.nextInt(11);
            for (int s = 0; s < pack.length; s++) {
                if (random.nextInt(10) < share) {
                    pack[s] = pile(random);
                    before[pack[s].kind()] += pack[s].count();
                }
                stuck[s] = s >= PackPlan.MAIN && random.nextInt(4) == 0;
            }
            List<Kept> kept = new ArrayList<>();
            for (int i = random.nextInt(45); i > 0; i--) {
                Kept k = new Kept(random.nextInt(45) - 2, pile(random));
                kept.add(k);
                before[k.pile().kind()] += k.pile().count();
            }
            Result r = PackPlan.restore(pack, stuck, kept);
            int[] after = new int[8];
            for (Pile p : r.pack()) {
                if (p != null) {
                    after[p.kind()] += p.count();
                    assertEquals(true, p.count() > 0 && p.count() <= p.most());
                }
            }
            for (int i = 0; i < kept.size(); i++) {
                after[kept.get(i).pile().kind()] += r.left()[i];
            }
            assertArrayEquals(before, after);
            for (int s = 0; s < pack.length; s++) {
                if (stuck[s] && pack[s] != null) {
                    assertEquals(pack[s], r.pack()[s]);
                }
            }
        }
    }

    private static Pile pile(Random random) {
        int kind = random.nextInt(8);
        int most = kind < 3 ? 1 : kind < 5 ? 16 : 64;
        return new Pile(kind, 1 + random.nextInt(most), most);
    }
}
