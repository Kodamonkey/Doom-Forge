package dev.doomforge.story;

import dev.doomforge.progress.WorldSaves;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.SagaWorld;
import dev.doomforge.story.core.Line;
import dev.doomforge.story.core.SceneScript;
import dev.doomforge.story.core.ScenePlay;
import dev.doomforge.story.core.Step;
import dev.doomforge.story.net.LinePayload;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A scene that is being played somewhere: who is in it, who hears each line and who gets what it leaves. */
public final class StoryScene {
    /** Blocks from whoever speaks at which a line is heard. */
    static final double HEARS = 16;
    /** Blocks at which the scene is seen, and counts. */
    static final double SEES = 48;

    /** What each scene is played for. */
    enum Purpose {
        /** Somebody has not seen it. */
        FIRST,
        /** All have: only its last line. */
        AGAIN,
        /** Said in passing: it is dropped rather than wait. */
        PASSING
    }

    private final SceneScript script;
    private final ServerLevel level;
    private final Vec3 at;
    private final Stage stage;
    private final Purpose purpose;
    private final ScenePlay play;
    /** Which of the times that somebody spoke each player has on their screen. */
    private final Map<UUID, Integer> shown = new HashMap<>();
    private List<ServerPlayer> here = List.of();
    /** Whose scene it is: only they may pass a line. */
    @Nullable
    private UUID lead;
    /** Those who died in it, and what had been said by then. */
    private final Map<UUID, Integer> dead = new HashMap<>();

    StoryScene(SceneScript script, ServerLevel level, Vec3 at, Stage stage, Purpose purpose, ScenePlay play) {
        this.script = script;
        this.level = level;
        this.at = at;
        this.stage = stage;
        this.purpose = purpose;
        this.play = play;
    }

    // ---- For whoever stages it

    public String name() { return script.name(); }

    public ServerLevel level() { return level; }

    /** Where it began. */
    public Vec3 at() { return at; }

    /** Those who are in it, alive; whose scene it is, the first. */
    public List<ServerPlayer> here() { return here; }

    /** Something that some row waits for has happened. */
    public void signal(String signal) {
        play.signal(signal);
    }

    /** See {@link ScenePlay#aside}. */
    public boolean aside(Line line) {
        return play.aside(line);
    }

    // ---- For the runner

    boolean isOf(String name) {
        return !name.isEmpty() && name.equals(script.name());
    }

    boolean attends(ServerPlayer player) {
        return here.contains(player);
    }

    /** Might be in it now, if no other had them. */
    boolean reaches(ServerPlayer player) {
        return near(player, script.within());
    }

    boolean shelters(ServerPlayer player) {
        return purpose == Purpose.FIRST && attends(player) && play.shelters();
    }

    void died(ServerPlayer player) {
        if (attends(player)) {
            dead.put(player.getUUID(), play.heard());
        }
    }

    Map<UUID, Integer> dead() { return dead; }

    /** Whether they are this near to its middle or to whoever speaks now, alive. */
    private boolean near(ServerPlayer player, double reach) {
        return player.level() == level && player.isAlive() && !player.isSpectator()
                && (player.position().closerThan(at, reach) || speaker().filter(e -> player.position().closerThan(e.position(), reach)).isPresent());
    }

    private Optional<Entity> speaker() {
        return play.saying().map(line -> stage.who(line.speaker())).filter(e -> !e.isRemoved() && e.level() == level);
    }

    /** @param free whether no scene that began earlier has this player now */
    ScenePlay.State tick(Predicate<ServerPlayer> free) {
        List<ServerPlayer> reached = level.players().stream().filter(this::reaches).toList();
        here = reached.stream().filter(free).sorted((a, b) -> Boolean.compare(b.getUUID().equals(lead), a.getUUID().equals(lead))).toList();
        if (here.isEmpty() && !reached.isEmpty()) {
            shown.clear(); // What another scene says takes the place of this on their screens.
            return ScenePlay.State.PLAYING; // Its turn has not come: two at once cannot be read.
        }
        lead = here.isEmpty() ? lead : here.getFirst().getUUID();
        ScenePlay.State state = play.tick(!here.isEmpty(), here.stream().anyMatch(Danger::near), this::act);
        if (purpose == Purpose.PASSING && play.held()) {
            state = ScenePlay.State.LEFT;
        }
        show(free);
        return state;
    }

    private void act(Step step) {
        if (purpose != Purpose.FIRST) {
            return;
        }
        if (step instanceof Step.Cue cue) {
            stage.cue(cue.name(), this);
        } else if (step instanceof Step.Reach reach) {
            seeing().forEach(player -> Missions.reach(player, reach.mission(), reach.stage()));
        }
    }

    /** Whoever began it, first. */
    private List<ServerPlayer> seeing() {
        return level.players().stream().filter(p -> attends(p) || near(p, SEES))
                .sorted((a, b) -> Boolean.compare(b.getUUID().equals(lead), a.getUUID().equals(lead))).toList();
    }

    void end(ScenePlay.State state) {
        silence();
        if (purpose != Purpose.FIRST) {
            return;
        }
        if (state == ScenePlay.State.LEFT) {
            stage.left(this);
            return;
        }
        List<ServerPlayer> fresh = seeing().stream().filter(p -> stage.isOverFor(p) && !SagaRecord.of(p).story().seen(script.name())).toList();
        fresh.forEach(player -> SagaRecord.change(player, saga -> saga.story(story -> story.seeing(script.name()))));
        SagaWorld.see(level.getServer(), script.name());
        stage.over(this, fresh);
        if (!fresh.isEmpty()) {
            WorldSaves.soon(level.getServer());
        }
    }

    /**
     * Somebody clicked on a person.
     *
     * @return whether the scene had a use for it
     */
    boolean touched(ServerPlayer player, Entity who) {
        if (!attends(player)) {
            return false;
        }
        if (speaker().filter(e -> e == who).isPresent()) {
            if (player.getUUID().equals(lead)) {
                play.pass();
            }
            return true;
        }
        for (String signal : play.awaited()) {
            if (SceneScript.touched(signal).filter(name -> stage.who(name) == who).isPresent()) {
                play.signal(signal);
                return true;
            }
        }
        return false;
    }

    // ---- What each sees

    /** From the mouth of whoever speaks. A voice without a body is heard by all who are here. */
    private boolean hears(ServerPlayer player, @Nullable Entity speaker) {
        return here.contains(player) && (speaker == null || player.position().closerThan(speaker.position(), HEARS));
    }

    /** Tells each player what has changed for them: they came near, went away, or somebody else speaks. */
    private void show(Predicate<ServerPlayer> free) {
        Line line = play.saying().orElse(null);
        Entity speaker = speaker().orElse(null);
        for (ServerPlayer player : level.players()) {
            Integer has = shown.get(player.getUUID());
            boolean hears = line != null && hears(player, speaker);
            if (hears && (has == null || has != play.spoken())) {
                shown.put(player.getUUID(), play.spoken());
                LinePayload.say(player, stage.name(line.speaker()), stage.words(line), play.left(), speaker);
            } else if (!hears && has != null) {
                shown.remove(player.getUUID());
                if (free.test(player)) {
                    LinePayload.hush(player); // Else another scene has already said something to them this very tick.
                }
            }
        }
        Set<UUID> inside = new HashSet<>();
        level.players().forEach(p -> inside.add(p.getUUID()));
        shown.keySet().removeIf(id -> {
            boolean gone = !inside.contains(id);
            ServerPlayer player = gone ? level.getServer().getPlayerList().getPlayer(id) : null;
            if (player != null) {
                LinePayload.hush(player);
            }
            return gone;
        });
    }

    private void silence() {
        for (UUID id : shown.keySet()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                LinePayload.hush(player);
            }
        }
        shown.clear();
    }
}
