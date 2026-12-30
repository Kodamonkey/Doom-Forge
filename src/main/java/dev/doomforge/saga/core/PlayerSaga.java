package dev.doomforge.saga.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Everything the saga saves of one player, in one record with {@link Section sections}. Three of them are understood
 * here; the others are pages for whoever owns them ({@link #page}). Immutable.
 */
public final class PlayerSaga {
    /** Of the shape of the record. Read whatever it says: nothing has ever been taken away from it. */
    static final int VERSION = 1;
    /** Of somebody whom the saga has not met. */
    public static final PlayerSaga NONE = new PlayerSaga(Page.EMPTY, false, Story.NEW, Skills.NONE, Lessons.NONE);

    /** As it was read, or written the last time, with all that is not understood here. */
    private final Page whole;
    private final boolean open;
    private final Story story;
    private final Skills skills;
    private final Lessons lessons;

    private PlayerSaga(Page whole, boolean open, Story story, Skills skills, Lessons lessons) {
        this.whole = whole;
        this.open = open;
        this.story = story;
        this.skills = skills;
        this.lessons = lessons;
    }

    /**
     * The first time that the saga meets a player.
     *
     * @param late see {@link Story#late}
     */
    public static PlayerSaga begin(boolean late) {
        return new PlayerSaga(Page.EMPTY, true, late ? Story.NEW.comingLate() : Story.NEW, Skills.NONE, Lessons.NONE);
    }

    /**
     * Never fails. Somebody whose gifts, or the story of how they came by them, cannot be read counts as having come
     * late: they get back what is theirs at the forges.
     */
    public static PlayerSaga read(Page whole) {
        Page gifts = whole.page(Section.GIFTS.id()).orElse(Page.EMPTY);
        Story story = whole.page(Section.STORY.id()).map(Story::read).orElse(Story.NEW.comingLate());
        return new PlayerSaga(whole, true, Skills.readable(gifts) ? story : story.comingLate(), Skills.read(gifts),
                Lessons.read(whole.page(Section.LESSONS.id()).orElse(Page.EMPTY)));
    }

    public Page write() {
        Page page = whole.with("version", Math.max(VERSION, whole.number("version", 0)));
        page = page.with(Section.STORY.id(), story.write(page(Section.STORY)));
        page = page.with(Section.GIFTS.id(), skills.write(page(Section.GIFTS)));
        return page.with(Section.LESSONS.id(), lessons.write(page(Section.LESSONS)));
    }

    /** The sections that are there but cannot be read, to say so in the log. */
    public static List<Section> damaged(Page whole) {
        List<Section> damaged = new ArrayList<>();
        for (Section section : Section.values()) {
            if (whole.values().containsKey(section.id()) && whole.page(section.id()).isEmpty()) {
                damaged.add(section);
            }
        }
        return damaged;
    }

    /** Whether the saga has met them. */
    public boolean open() { return open; }

    public Story story() { return story; }

    public Skills skills() { return skills; }

    public Lessons lessons() { return lessons; }

    /** A section as it is on the disk; empty if it is missing or damaged. For those that are not understood here. */
    public Page page(Section section) {
        return whole.page(section.id()).orElse(Page.EMPTY);
    }

    public PlayerSaga story(UnaryOperator<Story> change) {
        return new PlayerSaga(whole, open, change.apply(story), skills, lessons);
    }

    public PlayerSaga skills(UnaryOperator<Skills> change) {
        return new PlayerSaga(whole, open, story, change.apply(skills), lessons);
    }

    public PlayerSaga lessons(UnaryOperator<Lessons> change) {
        return new PlayerSaga(whole, open, story, skills, change.apply(lessons));
    }

    /** For the owner of a section that is not understood here. */
    public PlayerSaga page(Section section, UnaryOperator<Page> change) {
        if (section == Section.STORY || section == Section.GIFTS || section == Section.LESSONS) {
            throw new IllegalArgumentException(section + " has a type of its own");
        }
        return new PlayerSaga(whole.with(section.id(), change.apply(page(section))), open, story, skills, lessons);
    }

    /** Whether both say the same, however they came to. */
    @Override
    public boolean equals(Object other) {
        return other instanceof PlayerSaga saga && open == saga.open && write().equals(saga.write());
    }

    @Override
    public int hashCode() {
        return write().hashCode();
    }

    @Override
    public String toString() {
        return "PlayerSaga" + write().values();
    }
}
