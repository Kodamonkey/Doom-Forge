package dev.doomforge.saga.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.ProgressState;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.saga.core.ArrivalQueue.Facts;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** What the saga finds in the worlds of the first version, from their files. The scenes open the same three in the game. */
class SampleWorldsTest {
    /** What the first version left written of its player. */
    private record Saved(ProgressState state, int forges, int rivals, int deep, boolean golden, Page attached) {
        static Saved of(String world) throws IOException {
            SavedWorld files = new SavedWorld(world);
            Page attached = files.player().page("neoforge:attachments").orElseThrow();
            Page progress = attached.page("doomforge:progress").orElseThrow();
            Map<EmberSource, Integer> times = new EnumMap<>(EmberSource.class);
            progress.numbers("embers").forEach((name, count) -> times.put(EmberSource.valueOf(name), count));
            // valueOf fails for a name that this version no longer knows.
            List<Ability> known = progress.names("abilities").stream().map(Ability::valueOf).toList();
            List<Seal> seals = progress.names("seals").stream().map(Seal::valueOf).toList();
            int rivals = attached.page("doomforge:rival_record").map(p -> p.numbers("victories")).orElse(Map.of())
                    .values().stream().mapToInt(Integer::intValue).sum();
            int deep = attached.page("doomforge:deep_deeds").map(p -> p.number("victories", 0)).orElse(0);
            boolean golden = files.file("data/doomforge_murk.dat").page("data").orElseThrow().flag("golden");
            return new Saved(new ProgressState(times, known, seals, progress.number("flask", 0)),
                    progress.names("forges").size(), rivals, deep, golden, attached);
        }

        boolean past() {
            return Past.of(state, forges, rivals, deep, 0); // They were packed without their statistics.
        }

        Facts facts(int delivery, PlayerSaga saga) {
            return new Facts(delivery, WorldSaga.NEW.chapter(golden), saga.story().late(), deep > 0, state.seals(),
                    saga.skills().gifts(), saga.lessons().caughtUp());
        }
    }

    /** One rest after another in this version, saving and reading the record between them. */
    private static List<Arrival> rests(Saved saved, int delivery) {
        PlayerSaga saga = PlayerSaga.begin(saved.past());
        List<Arrival> came = new ArrayList<>();
        for (int rest = 0; rest < 10; rest++) {
            saga = PlayerSaga.read(saga.write());
            Optional<Arrival> next = ArrivalQueue.next(saved.facts(delivery, saga));
            if (next.isPresent()) {
                Set<Gift> missing = next.get().missing(saga.skills().gifts(), delivery);
                saga = saga.skills(s -> s.with(missing));
                came.add(next.get());
            }
        }
        return came;
    }

    @Test
    void withNoGuardianBeaten() throws IOException {
        Saved saved = Saved.of("no-guardians");
        assertEquals(Set.of(), saved.state.seals());
        assertEquals(0, saved.deep);
        assertFalse(saved.golden);
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA), rests(saved, 1));
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA), rests(saved, 2));
    }

    @Test
    void withOnlyOrenBeaten() throws IOException {
        Saved saved = Saved.of("only-oren");
        assertEquals(Set.of(Seal.OREN), saved.state.seals());
        assertFalse(saved.golden);
        assertEquals(1, WorldSaga.NEW.chapter(saved.golden));
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA, Arrival.CALAMO), rests(saved, 1));
    }

    @Test
    void withVhalDead() throws IOException {
        Saved saved = Saved.of("vhal-dead");
        assertEquals(EnumSet.allOf(Seal.class), saved.state.seals());
        assertEquals(1, saved.deep);
        assertTrue(saved.golden);
        assertEquals(2, WorldSaga.NEW.chapter(saved.golden));
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA, Arrival.CALAMO), rests(saved, 1));
        assertEquals(List.of(Arrival.ZARZA, Arrival.YESCA, Arrival.CALAMO, Arrival.THREE_CHAIRS), rests(saved, 2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"no-guardians", "only-oren", "vhal-dead"})
    void theFirstVersionKnewNothingOfTheSaga(String world) throws IOException {
        Saved saved = Saved.of(world);
        assertFalse(saved.attached.values().containsKey("doomforge:saga"));
        assertEquals(Page.EMPTY, new SavedWorld(world).file("data/doomforge_saga.dat"));
        assertTrue(saved.past(), "they had played, though the packed world has no statistics to say so");
        assertTrue(saved.state.embers() >= 0);
    }

    /** Meeting them again from the same files gives the same, and a record that exists is not made again. */
    @ParameterizedTest
    @ValueSource(strings = {"no-guardians", "only-oren", "vhal-dead"})
    void meetingThemTwiceGivesTheSame(String world) throws IOException {
        PlayerSaga once = PlayerSaga.begin(Saved.of(world).past());
        assertEquals(once, PlayerSaga.begin(Saved.of(world).past()));
        assertEquals(once.write(), PlayerSaga.read(once.write()).write());
        assertEquals(rests(Saved.of(world), 1), rests(Saved.of(world), 1));
    }

    @Test
    void anyTraceOfAPastIsEnough() {
        ProgressState nothing = new ProgressState();
        assertFalse(Past.of(nothing, 0, 0, 0, 0));
        assertTrue(Past.of(nothing, 1, 0, 0, 0));
        assertTrue(Past.of(nothing, 0, 1, 0, 0));
        assertTrue(Past.of(nothing, 0, 0, 1, 0));
        assertTrue(Past.of(nothing, 0, 0, 0, 1));
        ProgressState learnt = new ProgressState();
        learnt.setKnown(List.of(Ability.BOLT));
        assertTrue(Past.of(learnt, 0, 0, 0, 0));
    }
}
