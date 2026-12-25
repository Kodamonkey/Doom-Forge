package dev.doomforge.grave.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Puts what a tombstone holds back into a pack that may not be empty. Nothing is ever made or lost: what
 * finds no room stays behind. Slots are numbered as in the player's inventory: 0 to 8 the hotbar, then the
 * backpack up to 35, armor from 36 to 39 and the off hand at 40.
 */
public final class PackPlan {
    public static final int MAIN = 36;
    public static final int SLOTS = 41;
    public static final int NO_SLOT = -1;
    private static final int HOTBAR = 9;

    /** Equal things share a {@code kind}. {@code most} is how many of them fit in a slot. */
    public record Pile(int kind, int count, int most) {
        Pile with(int newCount) {
            return new Pile(kind, newCount, most);
        }
    }

    /** One thing in the tombstone and the slot it was in, or {@link #NO_SLOT}. */
    public record Kept(int slot, Pile pile) {}

    /**
     * @param pack the pack afterwards, null where a slot is empty
     * @param left how many of each kept thing stay in the tombstone
     */
    public record Result(Pile[] pack, int[] left) {}

    private final Pile[] pack;
    private final int[] left;
    private final List<Kept> kept;

    private PackPlan(Pile[] pack, List<Kept> kept) {
        this.pack = pack.clone();
        this.kept = kept;
        this.left = kept.stream().mapToInt(k -> k.pile.count).toArray();
    }

    /**
     * @param pack  what is carried now, null where a slot is empty
     * @param stuck slots whose thing cannot be taken off
     */
    public static Result restore(Pile[] pack, boolean[] stuck, List<Kept> kept) {
        PackPlan plan = new PackPlan(pack, kept);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < kept.size(); i++) {
            order.add(i);
        }
        // What wins a fight goes first, in case there is not room for everything.
        order.sort(Comparator.comparingInt(i -> urgency(kept.get(i).slot)));
        boolean[] back = new boolean[SLOTS];
        for (int i : order) {
            int slot = kept.get(i).slot;
            if (hasSlot(slot) && plan.pack[slot] == null) {
                plan.pack[slot] = kept.get(i).pile;
                plan.left[i] = 0;
                back[slot] = true;
            }
        }
        for (int i : order) {
            int slot = kept.get(i).slot;
            if (plan.left[i] > 0 && hasSlot(slot) && !back[slot] && !stuck[slot]) {
                back[slot] = plan.takeOver(i, slot);
            }
        }
        for (int i : order) {
            plan.left[i] = plan.stow(kept.get(i).pile.with(plan.left[i]));
        }
        return new Result(plan.pack, plan.left);
    }

    private static boolean hasSlot(int slot) {
        return slot >= 0 && slot < SLOTS;
    }

    private static int urgency(int slot) {
        if (!hasSlot(slot)) {
            return SLOTS;
        }
        return slot >= MAIN ? slot - MAIN : slot + SLOTS - MAIN;
    }

    /** Whether the kept thing has its slot again. */
    private boolean takeOver(int i, int slot) {
        Pile now = pack[slot];
        Pile mine = kept.get(i).pile;
        if (now.kind == mine.kind) {
            int moved = Math.clamp(now.most - now.count, 0, mine.count);
            pack[slot] = now.with(now.count + moved);
            left[i] -= moved;
            return true;
        }
        // Out of its slot first, so that it does not count as room for itself.
        Pile[] before = pack.clone();
        pack[slot] = mine;
        if (stow(now) > 0) {
            System.arraycopy(before, 0, pack, 0, SLOTS);
            return false;
        }
        left[i] = 0;
        return true;
    }

    /** Anywhere in the hotbar or the backpack. Answers how many did not fit. */
    private int stow(Pile pile) {
        int count = pile.count;
        for (int s = 0; s < MAIN && count > 0; s++) {
            Pile there = pack[s];
            if (there != null && there.kind == pile.kind && there.count < there.most) {
                int moved = Math.min(there.most - there.count, count);
                pack[s] = there.with(there.count + moved);
                count -= moved;
            }
        }
        for (int i = 0; i < MAIN && count > 0; i++) {
            int s = (i + HOTBAR) % MAIN; // The backpack before the hotbar.
            if (pack[s] == null) {
                int moved = Math.min(Math.max(1, pile.most), count);
                pack[s] = pile.with(moved);
                count -= moved;
            }
        }
        return count;
    }

    /** How many of the kept things still have something in the tombstone. */
    public static int entriesLeft(int[] left) {
        int entries = 0;
        for (int l : left) {
            if (l > 0) {
                entries++;
            }
        }
        return entries;
    }
}
