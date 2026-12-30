package dev.doomforge.saga.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The section {@code story}: what a player has lived of it.
 *
 * @param chapter  the one they are in, from 1 to 7. That of the world opens places; this one says what they have seen
 * @param late     they were already playing when the saga began, or came to a world that was ahead: what they missed
 *                 reaches them at the forges, one thing at each rest ({@link ArrivalQueue})
 * @param scenes   those they have seen whole
 * @param missions how far each has gone, by its name. None is there until it begins
 * @param sealGiven they handed over the seal of Oren
 */
public record Story(int chapter, boolean late, Set<String> scenes, Map<String, Integer> missions, boolean sealGiven) {
    public static final int FIRST = 1;
    /** After the last day. */
    public static final int LAST = 7;
    public static final Story NEW = new Story(FIRST, false, Set.of(), Map.of(), false);

    public Story {
        chapter = Math.clamp(chapter, FIRST, LAST);
        scenes = Collections.unmodifiableSet(new LinkedHashSet<>(scenes));
        missions = Collections.unmodifiableMap(new LinkedHashMap<>(missions));
    }

    public boolean seen(String scene) {
        return scenes.contains(scene);
    }

    public Story seeing(String scene) {
        Set<String> more = new LinkedHashSet<>(scenes);
        more.add(scene);
        return new Story(chapter, late, more, missions, sealGiven);
    }

    /** How far it has gone, or -1 if it has not begun. */
    public int mission(String name) {
        return missions.getOrDefault(name, -1);
    }

    public Story mission(String name, int stage) {
        Map<String, Integer> more = new LinkedHashMap<>(missions);
        more.put(name, stage);
        return new Story(chapter, late, scenes, more, sealGiven);
    }

    /** Never back. */
    public Story reaching(int now) {
        return new Story(Math.max(chapter, now), late, scenes, missions, sealGiven);
    }

    public Story comingLate() {
        return new Story(chapter, true, scenes, missions, sealGiven);
    }

    public Story givingSeal() {
        return new Story(chapter, late, scenes, missions, true);
    }

    static Story read(Page page) {
        return new Story(page.number("chapter", FIRST), page.flag("late"), new LinkedHashSet<>(page.names("scenes_seen")),
                page.numbers("missions"), page.flag("oren_seal_given"));
    }

    Page write(Page before) {
        return before.with("chapter", chapter).with("late", late).with("scenes_seen", scenes).with("missions", missions)
                .with("oren_seal_given", sealGiven);
    }
}
